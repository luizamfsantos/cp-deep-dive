from ortools.sat.python import cp_model


def test_sample_sat():
    model = cp_model.CpModel()

    # define the variables
    lb, ub = 0, 10
    model.new_int_var(lb, ub, "x")
    model.new_int_var(lb, ub, "y")

    print(model)


test_sample_sat()
