from ortools.sat.python import cp_model


def test_sample_sat():
    model = cp_model.CpModel()

    # define the variables
    lb, ub = 0, 5
    x = model.new_int_var(lb, ub, "x")
    y = model.new_int_var(lb, ub, "y")

    # define the constraint
    model.add(x + y <= 5)

    print(model)


test_sample_sat()
