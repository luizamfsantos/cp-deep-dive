package io.vanja.cpsat

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

/** Which lines of a `constraint { }` block reach the model. */
class ConstraintBlockSpec : StringSpec({

    fun CpModel.constraintCount(): Int = toJava().model().constraintsCount

    "a bare relation is added, for every operator and right-hand side" {
        val model = cpModel {
            val x = intVar("x", 0..10)
            val y = intVar("y", 0..10)
            constraint {
                x eq y; x neq y; x le y; x lt y; x ge y; x gt y
                x eq 1L; x neq 1L; x le 1L; x lt 1L; x ge 1L; x gt 1L
                x eq 1; x neq 1; x le 1; x lt 1; x ge 1; x gt 1
            }
        }
        model.constraintCount() shouldBe 18
    }

    "a bare relation binds the solution" {
        lateinit var x: IntVar
        val model = cpModel {
            x = intVar("x", 0..10)
            constraint { x ge 3 }
            minimize { x }
        }
        val res = model.solveBlocking { randomSeed = 42 }
        res.shouldBeInstanceOf<SolveResult.Optimal>()
        res.values[x] shouldBe 3L
    }

    "a prefixed relation is added once" {
        val model = cpModel {
            val x = intVar("x", 0..10)
            constraint {
                +(x ge 3)
                relation(x le 7)
            }
        }
        model.constraintCount() shouldBe 2
    }

    "a relation built outside the block is added by the prefix" {
        val model = cpModel {
            val x = intVar("x", 0..10)
            val atLeastThree = x ge 3
            constraint { +atLeastThree }
        }
        model.constraintCount() shouldBe 1
    }

    "a bare relation inside enforceIf holds only when the bool is true" {
        for (on in listOf(true, false)) {
            lateinit var x: IntVar
            val model = cpModel {
                val b = boolVar("b")
                x = intVar("x", 0..10)
                enforceIf(b) { x ge 3 }
                constraint { b eq if (on) 1 else 0 }
                minimize { x }
            }
            val res = model.solveBlocking { randomSeed = 42 }
            res.shouldBeInstanceOf<SolveResult.Optimal>()
            res.values[x] shouldBe if (on) 3L else 0L
        }
    }
})
