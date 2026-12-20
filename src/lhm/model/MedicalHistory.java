package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A client's previous medical records and known allergies.
 * Composition: a {@link Client} creates and owns exactly one history, so it cannot exist without the client.
 */
public class MedicalHistory {

    private final List<String> records = new ArrayList<>();
    private final List<String> allergies = new ArrayList<>();

    /** Returns a read-only view, so other classes cannot change the list directly (encapsulation). */
    public List<String> getAllergies() {
        return Collections.unmodifiableList(allergies);
    }

    public List<String> getRecords() {
        return Collections.unmodifiableList(records);
    }

    /** True if the substance (for example a medicine name) matches a known allergy, ignoring case. */
    public boolean hasAllergyTo(String substance) {
        if (substance == null || substance.isBlank()) {
            return false;
        }
        String wanted = substance.trim();
        return allergies.stream().anyMatch(a -> a.equalsIgnoreCase(wanted));
    }

    public void addRecord(String record) {
        records.add(Person.requireText(record, "record"));
    }

    /** Helper used to populate the history; it is not shown in the class diagram. */
    public void addAllergy(String substance) {
        String clean = Person.requireText(substance, "allergy");
        if (!hasAllergyTo(clean)) {
            allergies.add(clean);
        }
    }
}
