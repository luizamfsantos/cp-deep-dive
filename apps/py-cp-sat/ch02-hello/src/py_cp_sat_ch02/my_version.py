from ortools.sat.python import cp_model


class SolutionCollector(cp_model.CpSolverSolutionCallback):
    def __init__(self, variables):
        super().__init__()
        self._variables = variables
        self.solutions = []

    def on_solution_callback(self):
        self.solutions.append({v.name: self.value(v) for v in self._variables})


def define_model(lb: int, ubx: int, uby: int, sum_cap: int):
    model = cp_model.CpModel()

    # define the variables
    x = model.new_int_var(lb, ubx, "x")
    y = model.new_int_var(lb, uby, "y")

    # define the constraint
    model.add(3 * x + 2 * y == 12)
    model.add(x + y <= sum_cap)
    return model, x, y


def solve_csp(lb: int, ubx: int, uby: int, sum_cap: int):
    model, x, y = define_model(lb, ubx, uby, sum_cap)

    # create the solver and solve the model
    solver = cp_model.CpSolver()
    solver.parameters.max_time_in_seconds = 30.0
    solver.parameters.enumerate_all_solutions = True

    collector = SolutionCollector([x, y])
    status = solver.solve(model, collector)

    print(f"\nStatus: {solver.status_name(status)}")
    print(f"Total solutions found: {len(collector.solutions)}")
    print(f"Solutions: {collector.solutions}")


def solve_cop(
    lb: int, ubx: int, uby: int, sum_cap: int, infeasible: bool = False, z_var: bool = False
):

    model, x, y = define_model(lb, ubx, uby, sum_cap)
    if infeasible:
        model.add(x + y >= 10)

    # add objective
    model.maximize(x + y)

    if z_var:
        z = model.new_int_var(0, 20, "z")
        model.add_multiplication_equality(z, [x, y])

    print(model)

    # create the solver and solve the model
    solver = cp_model.CpSolver()
    solver.parameters.max_time_in_seconds = 30.0
    status = solver.solve(model)

    print(f"It took {solver.wall_time}s")
    if status == cp_model.OPTIMAL:
        print(f"Optimal objective: {solver.objective_value}")
        x_val = solver.value(x)
        y_val = solver.value(y)
        z_val = f"z:{solver.value(z)}" if z_var else ""
        print(f"Solution: x:{x_val} and y:{y_val} {z_val}")
    elif status == cp_model.INFEASIBLE:
        print("Model is infeasible")
        print(model.validate())
    else:
        print("Solver could not find optimal solution")


print("First problem: ")
solve_cop(0, 4, 5, 5)

print("Exercise 2.1: tighten the constraint ")
solve_cop(0, 4, 5, 4)

print("Exercise 2.2: make it infeasible ")
solve_cop(0, 4, 5, 5, infeasible=True)

print("Exercise 2.3: enumerate all feasible solutions")
solve_csp(0, 4, 5, 5)

print("Exercise 2.4: add integer multiplication")
solve_cop(0, 4, 5, 5, z_var=True)

print("Exercise 2.5: time the model")
solve_cop(0, 4, 5, 5)
solve_cop(0, 1000000, 1000000, 5)
