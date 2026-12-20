package lhm.model;

/** A medicine or tablet. It is both a treatment item and the thing a prescription lists. */
public class Medicine extends TreatmentItem {

    private final String name;
    private final String type;

    public Medicine(String name, String type, double cost) {
        super(Person.requireText(name, "name") + " (" + Person.requireText(type, "type") + ")", cost);
        this.name = name.trim();
        this.type = type.trim();
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    @Override
    public double getCost() {
        return getBaseCost();
    }

    /** A medicine clashes with the history when the client is allergic to it. */
    @Override
    public boolean conflictsWith(MedicalHistory history) {
        return history.hasAllergyTo(name);
    }
}
