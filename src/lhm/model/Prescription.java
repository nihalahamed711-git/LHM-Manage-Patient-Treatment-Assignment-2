package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A prescription issued within a treatment course. It lists one or more medicines.
 * A practitioner can suspend or cancel it at any time; a repeat prescription can produce the next one.
 * <pre>
 * context Prescription
 * inv BR-20: medicines->notEmpty()
 * </pre>
 */
public class Prescription {

    public static final String ACTIVE = "ACTIVE";
    public static final String SUSPENDED = "SUSPENDED";
    public static final String CANCELLED = "CANCELLED";

    private final String prescriptionId;
    private final boolean repeat;
    private final List<Medicine> medicines;
    private String status = ACTIVE;
    private int repeatsGenerated;

    public Prescription(String prescriptionId, boolean repeat, List<Medicine> medicines) {
        this.prescriptionId = Person.requireText(prescriptionId, "prescription id");
        if (medicines == null || medicines.isEmpty()) {
            throw new IllegalArgumentException("a prescription must list at least one medicine");
        }
        this.repeat = repeat;
        this.medicines = new ArrayList<>(medicines);
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    /** The class diagram calls this attribute isRepeat; Java convention gives a field {@code repeat} and this accessor. */
    public boolean isRepeat() {
        return repeat;
    }

    public String getStatus() {
        return status;
    }

    public List<Medicine> getMedicines() {
        return Collections.unmodifiableList(medicines);
    }

    /**
     * <pre>
     * context Prescription::suspend()
     * pre BR-21:  status = 'ACTIVE'
     * post:       status = 'SUSPENDED'
     * </pre>
     */
    public void suspend() {
        if (!ACTIVE.equals(status)) {
            throw new IllegalStateException("Only an active prescription can be suspended (now " + status + ")");
        }
        status = SUSPENDED;
    }

    /**
     * <pre>
     * context Prescription::cancel()
     * pre BR-22:  status &lt;&gt; 'CANCELLED'
     * post:       status = 'CANCELLED'
     * </pre>
     */
    public void cancel() {
        if (CANCELLED.equals(status)) {
            throw new IllegalStateException("Prescription " + prescriptionId + " is already cancelled");
        }
        status = CANCELLED;
    }

    /**
     * Produces the next prescription of a repeat prescription.
     * <pre>
     * context Prescription::generateNext(): Prescription
     * pre BR-23:  isRepeat = true and status = 'ACTIVE'
     * post:       result.medicines = self.medicines and result.status = 'ACTIVE'
     * </pre>
     */
    public Prescription generateNext() {
        if (!repeat) {
            throw new IllegalStateException("Prescription " + prescriptionId + " is not a repeat prescription");
        }
        if (!ACTIVE.equals(status)) {
            throw new IllegalStateException("Only an active repeat prescription can generate the next one (now " + status + ")");
        }
        repeatsGenerated++;
        return new Prescription(prescriptionId + "-R" + repeatsGenerated, true, medicines);
    }
}
