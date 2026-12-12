from ortools.sat.python import cp_model


def test_sample_sat():
    model = cp_model.CpModel()

    # define the variables
    lb, uby, ubx = 0, 4, 4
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


test_sample_sat()
