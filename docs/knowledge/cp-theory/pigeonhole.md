If $n$ items are places into $m$ containers and $n > m$, then at least one container must hold more than one item. 


When a set of variables must take distinct values, the solver checks whether the combined size of their domains is large enough to accommodate all of them.

- Failure detection: if a subset $k$ variables collectively has fewer than $k$ distinct values available in the union of their domains, then no valid assignment exists. So the solver backtracks immediately.
- Domain pruning (Hall sets): if a subset of $k$ variables collectively has exactly $k$ values available, those $k$ variables must consume all $k$ values among themselves. Consequently, the solver removes those $k$ values from the domains of all other variables outside that subset.