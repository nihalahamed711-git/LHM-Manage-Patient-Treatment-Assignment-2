package lhm.model;

/** An operation included in a treatment course. */
public class Operation extends TreatmentItem {

    public Operation(String description, double cost) {
        super(description, cost);
    }

    @Override
    public double getCost() {
        return getBaseCost();
    }
}
