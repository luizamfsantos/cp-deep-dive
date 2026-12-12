from ortools.sat.python import cp_model


def test_sample_sat(lb: int, uby: int, ubx: int):
    model = cp_model.CpModel()

    # define the variables
    x = model.new_int_var(lb, ubx, "x")
    y = model.new_int_var(lb, uby, "y")

    # define the constraint
    model.add(3 * x + 2 * y == 12)
    model.add(x + y <= 4)

    # add objective
    model.maximize(x + y)

    print(model)

    # create the solver and solve the model
    solver = cp_model.CpSolver()
    solver.parameters.max_time_in_seconds = 30.0
    status = solver.solve(model)

    if status == cp_model.OPTIMAL:
        print(f"Optimal objective: {solver.objective_value}")
        x_val = solver.value(x)
        y_val = solver.value(y)
        print(f"Solution: x:{x_val} and y:{y_val}")
    else:
        print("Solver could not find optimal solution")


print("First problem: ")
test_sample_sat(0, 5, 4)

print("Exercise 2.1: tighten the constraint ")
test_sample_sat(0, 4, 4)
