A constraint is *domain consistent* (also called **Generalized Arc Consistent**) if every single values in every variable's domain can participate in at least one valid solution to that constraint. 

e.g. 
Constraint $x+y = 5$
$x \in \{1,2,10\}$
$x \in \{3,4\}$
this domain is not domain consistent with this constraint because $x=10$ cannot participate in any valid solution to $x+y=5$ 


### Two Crucial Nuances

- **It guarantees no dead ends _for that one constraint_, not the whole problem:** You can have two constraints that are each individually domain consistent, yet the overall problem still has no solution when you combine them (for example, $x + y = 5$ and $x + y = 6$ can each be domain consistent on their own, even though together they are impossible).
    
- **How it catches "no solution":** If enforcing domain consistency deletes _every_ value from a variable's domain (leaving an empty domain $\emptyset$), that proves no solution exists for that constraint, and the solver immediately backtracks.