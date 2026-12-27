package io.vanja.cpsat

import com.google.ortools.sat.AutomatonConstraint as JAutomatonConstraint
import com.google.ortools.sat.CircuitConstraint as JCircuitConstraint
import com.google.ortools.sat.Constraint as JConstraint
import com.google.ortools.sat.CumulativeConstraint as JCumulativeConstraint
import com.google.ortools.sat.LinearArgument
import com.google.ortools.sat.ReservoirConstraint as JReservoirConstraint
import com.google.ortools.sat.TableConstraint as JTableConstraint

/**
 * Collects [Relation]s inside a `constraint { ... }` block and flushes them
 * to the underlying [CpModel] when the block completes. The collected
 * constraints share an optional list of enforcement literals so the builder
 * can be reused for [enforceIf] etc.
 *
 * Inside the block the comparison operators are members of this class, and
 * they stage the relation they create. `x eq 0`, `+(x eq 0)` and
 * `relation(x eq 0)` therefore all add the same constraint, once.
 *
 * A relation created outside the block is staged by `+rel` or `relation(rel)`.
 */
@CpSatDsl
public class ConstraintBuilder internal constructor(
    internal val model: CpModel,
    internal val enforcers: List<com.google.ortools.sat.Literal> = emptyList(),
) {
    // A set, so that `+(x eq y)` does not add the relation a second time.
    // Relation has no equals(), so two separate `x eq y` lines both count.
    internal val pending = linkedSetOf<Relation>()

    private fun stage(left: LinearExpr, op: RelOp, right: RelSide): Relation =
        Relation(RelSide.Expr(left), op, right).also { pending.add(it) }

    public infix fun LinearExpr.eq(other: LinearExpr): Relation = stage(this, RelOp.EQ, RelSide.Expr(other))
    public infix fun LinearExpr.neq(other: LinearExpr): Relation = stage(this, RelOp.NEQ, RelSide.Expr(other))
    public infix fun LinearExpr.le(other: LinearExpr): Relation = stage(this, RelOp.LE, RelSide.Expr(other))
    public infix fun LinearExpr.lt(other: LinearExpr): Relation = stage(this, RelOp.LT, RelSide.Expr(other))
    public infix fun LinearExpr.ge(other: LinearExpr): Relation = stage(this, RelOp.GE, RelSide.Expr(other))
    public infix fun LinearExpr.gt(other: LinearExpr): Relation = stage(this, RelOp.GT, RelSide.Expr(other))

    public infix fun LinearExpr.eq(other: Long): Relation = stage(this, RelOp.EQ, RelSide.Const(other))
    public infix fun LinearExpr.neq(other: Long): Relation = stage(this, RelOp.NEQ, RelSide.Const(other))
    public infix fun LinearExpr.le(other: Long): Relation = stage(this, RelOp.LE, RelSide.Const(other))
    public infix fun LinearExpr.lt(other: Long): Relation = stage(this, RelOp.LT, RelSide.Const(other))
    public infix fun LinearExpr.ge(other: Long): Relation = stage(this, RelOp.GE, RelSide.Const(other))
    public infix fun LinearExpr.gt(other: Long): Relation = stage(this, RelOp.GT, RelSide.Const(other))

    public infix fun LinearExpr.eq(other: Int): Relation = stage(this, RelOp.EQ, RelSide.Const(other.toLong()))
    public infix fun LinearExpr.neq(other: Int): Relation = stage(this, RelOp.NEQ, RelSide.Const(other.toLong()))
    public infix fun LinearExpr.le(other: Int): Relation = stage(this, RelOp.LE, RelSide.Const(other.toLong()))
    public infix fun LinearExpr.lt(other: Int): Relation = stage(this, RelOp.LT, RelSide.Const(other.toLong()))
    public infix fun LinearExpr.ge(other: Int): Relation = stage(this, RelOp.GE, RelSide.Const(other.toLong()))
    public infix fun LinearExpr.gt(other: Int): Relation = stage(this, RelOp.GT, RelSide.Const(other.toLong()))

    /** Stage [this] relation to be added when the block completes. */
    public operator fun Relation.unaryPlus() {
        pending.add(this)
    }

    /** Alternate syntax: `relation(x eq y)` — same as `+(x eq y)`. */
    public fun relation(r: Relation) {
        pending.add(r)
    }

    /**
     * After the user-supplied block returns, we materialize each pending
     * relation as an OR-Tools Java constraint and optionally apply the
     * enforcement literals.
     */
    internal fun flush() {
        for (rel in pending) {
            val c = emit(rel)
            if (enforcers.isNotEmpty()) {
                c.onlyEnforceIf(enforcers.toTypedArray())
            }
        }
    }

    private fun emit(rel: Relation): JConstraint {
        val jModel = model.toJava()
        return when (val r = rel.right) {
            is RelSide.Expr -> {
                val le: LinearArgument = rel.left.asJavaArg()
                val ri: LinearArgument = r.e.asLinearArgument()
                when (rel.op) {
                    RelOp.EQ -> jModel.addEquality(le, ri)
                    RelOp.NEQ -> jModel.addDifferent(le, ri)
                    RelOp.LE -> jModel.addLessOrEqual(le, ri)
                    RelOp.LT -> jModel.addLessThan(le, ri)
                    RelOp.GE -> jModel.addGreaterOrEqual(le, ri)
                    RelOp.GT -> jModel.addGreaterThan(le, ri)
                }
            }
            is RelSide.Const -> {
                val le: LinearArgument = rel.left.asJavaArg()
                when (rel.op) {
                    RelOp.EQ -> jModel.addEquality(le, r.v)
                    RelOp.NEQ -> jModel.addDifferent(le, r.v)
                    RelOp.LE -> jModel.addLessOrEqual(le, r.v)
                    RelOp.LT -> jModel.addLessThan(le, r.v)
                    RelOp.GE -> jModel.addGreaterOrEqual(le, r.v)
                    RelOp.GT -> jModel.addGreaterThan(le, r.v)
                }
            }
        }
    }

    private fun RelSide.asJavaArg(): LinearArgument = when (this) {
        is RelSide.Expr -> e.asLinearArgument()
        is RelSide.Const -> com.google.ortools.sat.LinearExpr.constant(v)
    }
}

/**
 * Add one or more relational constraints to this model. Inside the block,
 * write relations like `x eq y`, `sum(vars) le 3`, etc. Each one is added when
 * the block completes. The `+` prefix is optional:
 *
 * ```kotlin
 * constraint {
 *     x + y eq 10
 *     +(2 * x le 5)
 * }
 * ```
 */
public fun CpModel.constraint(block: ConstraintBuilder.() -> Unit) {
    val b = ConstraintBuilder(this)
    b.block()
    b.flush()
}

// -----------------------------------------------------------------------------
// Global constraints — these return the underlying Java handle so callers
// can attach enforcement literals or chain more options on it.
// -----------------------------------------------------------------------------

/** `AllDifferent(vars)` — every variable takes a distinct value. */
public fun CpModel.allDifferent(vars: Iterable<IntVar>): JConstraint {
    val args = vars.map { it.asLinearArgument() }
    return toJava().addAllDifferent(args)
}

/** AllDifferent on a raw list of [LinearExpr]s (e.g., `q + i` for diagonals). */
@JvmName("allDifferentExprs")
public fun CpModel.allDifferent(vars: Iterable<LinearExpr>): JConstraint {
    val args = vars.map { it.asLinearArgument() }
    return toJava().addAllDifferent(args)
}

/** Varargs version. */
public fun CpModel.allDifferent(vararg vars: IntVar): JConstraint =
    allDifferent(vars.asList())

/** Exactly one literal in [bools] must be true. */
public fun CpModel.exactlyOne(bools: Iterable<BoolVar>): JConstraint =
    toJava().addExactlyOne(bools.map { it.java as com.google.ortools.sat.Literal })

/** At most one of [bools] is true. */
public fun CpModel.atMostOne(bools: Iterable<BoolVar>): JConstraint =
    toJava().addAtMostOne(bools.map { it.java as com.google.ortools.sat.Literal })

/** At least one of [bools] is true. */
public fun CpModel.atLeastOne(bools: Iterable<BoolVar>): JConstraint =
    toJava().addAtLeastOne(bools.map { it.java as com.google.ortools.sat.Literal })

/** Boolean OR over literals. */
public fun CpModel.boolOr(bools: Iterable<BoolVar>): JConstraint =
    toJava().addBoolOr(bools.map { it.java as com.google.ortools.sat.Literal })

/** Boolean AND over literals. */
public fun CpModel.boolAnd(bools: Iterable<BoolVar>): JConstraint =
    toJava().addBoolAnd(bools.map { it.java as com.google.ortools.sat.Literal })

/** `a ⇒ b`. */
public fun CpModel.implies(a: BoolVar, b: BoolVar): JConstraint =
    toJava().addImplication(a.java, b.java)

/**
 * Element lookup: `values[index] = target` (in solver terms). Given a
 * constant array [values] and index variable [index], constrains [target]
 * to equal `values[index]`.
 */
public fun CpModel.element(index: IntVar, values: LongArray, target: IntVar): JConstraint =
    toJava().addElement(index.asLinearArgument(), values, target.asLinearArgument())

/** Element over a list of variables. */
@JvmName("elementVars")
public fun CpModel.element(index: IntVar, values: List<IntVar>, target: IntVar): JConstraint {
    val args = values.map { it.asLinearArgument() }
    return toJava().addElement(index.asLinearArgument(), args, target.asLinearArgument())
}

/**
 * Inverse constraint: `f[i] = j ⇔ g[j] = i`. Models a permutation plus its
 * inverse — useful for assignment-style problems where roles are mutually
 * constrained.
 */
public fun CpModel.inverse(f: List<IntVar>, g: List<IntVar>): JConstraint {
    val fa = Array(f.size) { f[it].java }
    val ga = Array(g.size) { g[it].java }
    return toJava().addInverse(fa, ga)
}

/**
 * Allowed-tuples [Table] over [vars]: every assignment of [vars] must equal
 * one row in [tuples]. Each tuple's length must equal [vars].size.
 */
public fun CpModel.table(vars: List<IntVar>, tuples: List<LongArray>): JTableConstraint {
    val args = vars.map { it.asLinearArgument() }
    val t = toJava().addAllowedAssignments(args)
    val m = Array(tuples.size) { tuples[it] }
    t.addTuples(m)
    return t
}

/** Shortcut for [table] with `Int` tuple rows. */
@JvmName("tableInt")
public fun CpModel.table(vars: List<IntVar>, tuples: List<IntArray>): JTableConstraint {
    val args = vars.map { it.asLinearArgument() }
    val t = toJava().addAllowedAssignments(args)
    val m = Array(tuples.size) { tuples[it] }
    t.addTuples(m)
    return t
}

/** Forbidden-tuples variant — [tuples] are assignments that *cannot* occur. */
public fun CpModel.forbidden(vars: List<IntVar>, tuples: List<LongArray>): JTableConstraint {
    val args = vars.map { it.asLinearArgument() }
    val t = toJava().addForbiddenAssignments(args)
    val m = Array(tuples.size) { tuples[it] }
    t.addTuples(m)
    return t
}

/**
 * [Circuit] over arcs: each arc is `(tail, head, literal)`. At most one arc
 * is selected at every node, and together they form a Hamiltonian circuit.
 */
public fun CpModel.circuit(arcs: Iterable<Triple<Int, Int, BoolVar>>): JCircuitConstraint {
    val c = toJava().addCircuit()
    for ((tail, head, lit) in arcs) c.addArc(tail, head, lit.java)
    return c
}

/**
 * [Automaton] over a sequence of variables. Each transition is
 * `(fromState, label, toState)` — the sequence of values in [vars] must
 * drive the automaton from [startState] to some state in [finalStates].
 *
 * Matches CP-SAT's [com.google.ortools.sat.CpModel.addAutomaton] signature
 * (which accepts a `long` label because variable domains are `long`).
 */
public fun CpModel.automaton(
    vars: List<IntVar>,
    startState: Long,
    transitions: List<Triple<Int, Long, Int>>,
    finalStates: Iterable<Int>,
): JAutomatonConstraint {
    val args = vars.map { it.asLinearArgument() }
    val finals = finalStates.toList().map { it.toLong() }.toLongArray()
    val c = toJava().addAutomaton(args, startState, finals)
    for ((from, label, to) in transitions) {
        c.addTransition(from, to, label)
    }
    return c
}

/** `NoOverlap` over intervals — they must not overlap in time. */
public fun CpModel.noOverlap(intervals: Iterable<IntervalVar>): JConstraint {
    val arr = intervals.map { it.toJava() }
    return toJava().addNoOverlap(arr)
}

/**
 * [Cumulative] constraint: each interval consumes its [demand] from a shared
 * resource of [capacity]; total consumption at every time point ≤ capacity.
 *
 * [intervals] and [demands] must have the same length.
 */
public fun CpModel.cumulative(
    intervals: List<IntervalVar>,
    demands: List<Long>,
    capacity: Long,
): JCumulativeConstraint {
    require(intervals.size == demands.size) {
        "cumulative: intervals.size=${intervals.size} != demands.size=${demands.size}"
    }
    val c = toJava().addCumulative(capacity)
    for (i in intervals.indices) {
        c.addDemand(intervals[i].toJava(), demands[i])
    }
    return c
}

/**
 * [Reservoir]: a continuous resource that changes over time. At each [time],
 * the resource level shifts by the matching [level] (negative = consume,
 * positive = produce). Level must stay in `[min, max]`.
 */
public fun CpModel.reservoir(
    times: List<IntVar>,
    levels: List<Long>,
    min: Long,
    max: Long,
): JReservoirConstraint {
    require(times.size == levels.size) {
        "reservoir: times.size=${times.size} != levels.size=${levels.size}"
    }
    val c = toJava().addReservoirConstraint(min, max)
    for (i in times.indices) {
        c.addEvent(times[i].asLinearArgument(), levels[i])
    }
    return c
}

/**
 * Lexicographic-less-or-equal: the sequence [vars1] is lexicographically
 * less than or equal to [vars2]. Implemented via pairwise encoding — CP-SAT
 * doesn't ship a native lexLeq constraint, so we build it from boolean
 * variables and implications.
 */
public fun CpModel.lexLeq(vars1: List<IntVar>, vars2: List<IntVar>) {
    require(vars1.size == vars2.size) {
        "lexLeq: vars1.size=${vars1.size} != vars2.size=${vars2.size}"
    }
    val n = vars1.size
    if (n == 0) return
    // eqPrefix[i] ⇔ "vars1[0 until i] == vars2[0 until i]".
    val eqPrefix = (0..n).map { boolVar("__lexEq$it") }
    constraint { +(eqPrefix[0] eq 1L) }
    for (i in 0 until n) {
        val here = eqPrefix[i]
        val next = eqPrefix[i + 1]
        // While the prefixes are equal, position i may not go up.
        toJava().addLessOrEqual(vars1[i].java, vars2[i].java).onlyEnforceIf(here.java)
        // next ⇒ here AND vars1[i] == vars2[i].
        toJava().addImplication(next.java, here.java)
        toJava().addEquality(vars1[i].java, vars2[i].java).onlyEnforceIf(next.java)
        // here AND NOT next ⇒ vars1[i] < vars2[i]. Without this the solver could
        // clear `next` on a tie and leave the remaining positions unconstrained.
        toJava().addLessThan(vars1[i].java, vars2[i].java)
            .onlyEnforceIf(arrayOf(here.java, next.notLiteral()))
    }
}

// -----------------------------------------------------------------------------
// Reification helpers (encoding "bool ⇔ linear condition")
// -----------------------------------------------------------------------------

/**
 * Encode `bool ⇔ (lhs == rhs)` in one step. Useful for counting, Element
 * lookups in patterns, etc.
 */
public fun CpModel.channelEq(bool: BoolVar, lhs: LinearExpr, rhs: Long) {
    val j = toJava()
    // bool → lhs == rhs
    j.addEquality(lhs.asLinearArgument(), rhs).onlyEnforceIf(bool.java)
    // !bool → lhs != rhs
    j.addDifferent(lhs.asLinearArgument(), rhs).onlyEnforceIf(bool.notLiteral())
}
