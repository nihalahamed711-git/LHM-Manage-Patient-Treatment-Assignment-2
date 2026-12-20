package lhm.model;

/**
 * One chargeable part of a treatment course.
 * <p>
 * Abstraction and polymorphism: the course totals its cost by calling {@link #getCost()} on each item
 * without knowing whether it is an {@link Operation} or a {@link Medicine}.
 */
public abstract class TreatmentItem {

    private final String description;
    private final double cost;

    protected TreatmentItem(String description, double cost) {
        this.description = Person.requireText(description, "description");
        if (cost < 0) {
            throw new IllegalArgumentException("cost must not be negative");
        }
        this.cost = cost;
    }

    public String getDescription() {
        return description;
    }

    /** Subclasses read the stored price through this accessor; the field itself stays private. */
    protected double getBaseCost() {
        return cost;
    }

    /** Each item type supplies its own cost. */
    public abstract double getCost();

    /**
     * True if this item clashes with the client's allergies.
     * Items are safe by default; {@link Medicine} overrides this. (Helper added for the allergy rule.)
     */
    public boolean conflictsWith(MedicalHistory history) {
        return false;
    }
}
