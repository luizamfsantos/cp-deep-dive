from ortools.sat.python import cp_model


def test_sample_sat():
    model = cp_model.CpModel()

    # define the variables
    lb, uby, ubx = 0, 5, 4
    x = model.new_int_var(lb, ubx, "x")
    y = model.new_int_var(lb, uby, "y")

    # define the constraint
    model.add(3 * x + 2 * y == 12)
    model.add(x + y <= 5)

    # add objective
    model.maximize(x + y)

    print(model)


test_sample_sat()
