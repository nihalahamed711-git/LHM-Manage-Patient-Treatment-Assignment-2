package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * One client's course of treatment, the central class of the use case Manage Patient Treatment.
 * <p>
 * <b>Object-orientation principles shown here</b>
 * <ul>
 *   <li>Encapsulation - every attribute is private; status, estimate and final cost change only through the methods below.</li>
 *   <li>Composition - the course owns its items, prescriptions, referrals and notifications.</li>
 *   <li>Polymorphism - {@link #calculateTotalCost()} asks each {@link TreatmentItem} for its own cost.</li>
 * </ul>
 * <p>
 * <b>Status values</b> (Strings, as in the class diagram): PENDING (waiting for the client's agreement),
 * ACTIVE, COMPLETED, CANCELLED.
 * <p>
 * <b>OCL rules for this class</b> are written above each operation (tags BR-xx) and checked by
 * {@link #checkInvariants()} and {@link Contract}. Invariants of the class:
 * <pre>
 * context TreatmentCourse
 * inv BR-01: practitioners->size() >= 1 and practitioners->includes(contactPractitioner)
 * inv BR-02: duration >= 0 and estimatedCost >= 0 and restartFee >= 0 and finalCost >= 0
 * inv BR-03: status = 'ACTIVE'    implies (estimateAgreed = true and estimatedCost > 0)
 * inv BR-04: status = 'PENDING'   implies estimateAgreed = false
 * inv BR-05: status = 'COMPLETED' implies completionDate &lt;&gt; null
 * inv BR-06: status &lt;&gt; 'COMPLETED' implies completionDate = null
 * </pre>
 */
public final class TreatmentCourse {

    public static final String PENDING = "PENDING";
    public static final String ACTIVE = "ACTIVE";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    /** The case study gives no amount, so the extra fee for restarting a course is assumed to be 50.00. */
    public static final double RESTART_FEE = 50.00;

    /** Money is held as double, so amounts are compared with a tolerance of half a penny. */
    private static final double EPSILON = 0.005;

    /** Changes requested during treatment: a new duration and/or extra items (cost only changes through items). */
    public record Changes(Integer duration, List<TreatmentItem> additionalItems) { }

    // ---- associations (composition: owned by the course) ----
    private final String courseId;
    private final Client client;
    private final Practitioner contactPractitioner;
    private final List<Practitioner> practitioners = new ArrayList<>();
    private final List<TreatmentItem> items = new ArrayList<>();
    private final List<Prescription> prescriptions = new ArrayList<>();
    private final List<Referral> referrals = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();

    // ---- attributes from the class diagram ----
    private int duration;
    private double estimatedCost;
    private boolean estimateAgreed;
    private double finalCost;
    private LocalDate completionDate;
    private double restartFee;
    private String status = PENDING;

    /**
     * Creates a pending course for a client with one contact practitioner.
     * <pre>
     * context TreatmentCourse::TreatmentCourse(courseId, client, contactPractitioner)
     * pre:  client &lt;&gt; null and contactPractitioner &lt;&gt; null and courseId.size() > 0
     * post: status = 'PENDING' and practitioners->size() = 1 and client.courses->includes(self)
     * </pre>
     */
    public TreatmentCourse(String courseId, Client client, Practitioner contactPractitioner) {
        this.courseId = Person.requireText(courseId, "course id");
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.contactPractitioner = Objects.requireNonNull(contactPractitioner, "contact practitioner must not be null");
        this.practitioners.add(contactPractitioner);
        client.addCourse(this);
        checkInvariants();
    }

    // =====================================================================================
    // Behaviour from the class diagram
    // =====================================================================================

    /**
     * Adds an item. Items are checked against the client's allergies; changing the items makes the
     * estimate out of date, so the client has to agree again.
     * <pre>
     * context TreatmentCourse::addItem(item)
     * pre BR-07: status = 'PENDING' or status = 'ACTIVE'
     * pre BR-08: item &lt;&gt; null and not item.conflictsWith(client.medicalHistory)   -- allergy rule
     * post:      items->includes(item) and estimateAgreed = false
     * </pre>
     */
    public void addItem(TreatmentItem item) {
        requireOpen();
        Objects.requireNonNull(item, "item must not be null");
        Contract.pre(!item.conflictsWith(client.getMedicalHistory()),
                "Client is allergic to: " + item.getDescription());
        items.add(item);
        reopenAgreement();
        Contract.post(items.contains(item) && !estimateAgreed, "item stored and agreement reopened");
        checkInvariants();
    }

    /**
     * Adds a further practitioner to a complex treatment.
     * <pre>
     * context TreatmentCourse::addPractitioner(p)
     * pre BR-07: status = 'PENDING' or status = 'ACTIVE'
     * pre BR-09: p &lt;&gt; null and not practitioners->includes(p)
     * post:      practitioners->includes(p) and practitioners->size() = practitioners@pre->size() + 1
     * </pre>
     */
    public void addPractitioner(Practitioner practitioner) {
        requireOpen();
        Objects.requireNonNull(practitioner, "practitioner must not be null");
        Contract.pre(!practitioners.contains(practitioner),
                practitioner.getName() + " is already involved in this course");
        int before = practitioners.size();
        practitioners.add(practitioner);
        Contract.post(practitioners.size() == before + 1, "one practitioner added");
        checkInvariants();
    }

    /**
     * Sets the expected duration in days.
     * <pre>
     * context TreatmentCourse::changeDuration(days)
     * pre BR-07: status = 'PENDING' or status = 'ACTIVE'
     * pre BR-10: days > 0
     * post:      duration = days
     * </pre>
     */
    public void changeDuration(int days) {
        requireOpen();
        if (days <= 0) {
            throw new IllegalArgumentException("duration must be at least one day");
        }
        duration = days;
        Contract.post(duration == days, "duration updated");
        checkInvariants();
    }

    /**
     * Stores the practitioner's estimate. The estimate must be agreed again by the client.
     * <pre>
     * context TreatmentCourse::setEstimate(amount)
     * pre BR-07: status = 'PENDING' or status = 'ACTIVE'
     * pre BR-11: items->notEmpty() and duration > 0 and amount > 0
     * post:      estimatedCost = amount and estimateAgreed = false
     * </pre>
     */
    public void setEstimate(double amount) {
        requireOpen();
        Contract.pre(!items.isEmpty(), "A course needs at least one treatment item before it can be estimated");
        Contract.pre(duration > 0, "The expected duration must be set before the course can be estimated");
        if (amount <= 0) {
            throw new IllegalArgumentException("estimate must be greater than zero");
        }
        estimatedCost = amount;
        reopenAgreement();
        Contract.post(estimatedCost == amount && !estimateAgreed, "estimate stored and not yet agreed");
        checkInvariants();
    }

    /**
     * The client's agreement makes a pending course active.
     * <pre>
     * context TreatmentCourse::agreeEstimate()
     * pre BR-12: status = 'PENDING' and estimatedCost > 0
     * pre BR-13: (estimatedCost - calculateTotalCost()).abs() &lt; 0.005     -- the estimate is up to date
     * post:      status = 'ACTIVE' and estimateAgreed = true
     * </pre>
     */
    public void agreeEstimate() {
        Contract.pre(PENDING.equals(status), "Only a pending course can be agreed (now " + status + ")");
        Contract.pre(estimatedCost > 0, "There is no estimate to agree yet");
        Contract.pre(Math.abs(estimatedCost - calculateTotalCost()) <= EPSILON,
                "The estimate is out of date; the practitioner must estimate again");
        estimateAgreed = true;
        status = ACTIVE;
        Contract.post(ACTIVE.equals(status) && estimateAgreed, "course active and estimate agreed");
        checkInvariants();
    }

    /**
     * Applies changes made during treatment (new duration and/or extra items).
     * <pre>
     * context TreatmentCourse::edit(changes)
     * pre BR-07: status = 'PENDING' or status = 'ACTIVE'
     * pre:       changes &lt;&gt; null
     * post:      changes.additionalItems->notEmpty() implies estimateAgreed = false
     * </pre>
     */
    public void edit(Changes changes) {
        requireOpen();
        Objects.requireNonNull(changes, "changes must not be null");
        if (changes.duration() != null) {
            changeDuration(changes.duration());
        }
        if (changes.additionalItems() != null) {
            changes.additionalItems().forEach(this::addItem);
        }
    }

    /**
     * Cancels the course.
     * <pre>
     * context TreatmentCourse::cancel()
     * pre BR-14: status = 'PENDING' or status = 'ACTIVE'      -- completed or cancelled courses are final
     * post:      status = 'CANCELLED'
     * </pre>
     */
    public void cancel() {
        Contract.pre(!COMPLETED.equals(status) && !CANCELLED.equals(status),
                "A " + status + " course cannot be cancelled");
        status = CANCELLED;
        Contract.post(CANCELLED.equals(status), "course cancelled");
        checkInvariants();
    }

    /**
     * Restarts a cancelled course. The restart fee is added and the client must agree the new total.
     * <pre>
     * context TreatmentCourse::restart()
     * pre BR-15: status = 'CANCELLED'
     * post:      status = 'PENDING' and restartFee = 50.00 and estimateAgreed = false
     * </pre>
     */
    public void restart() {
        Contract.pre(CANCELLED.equals(status), "Only a cancelled course can be restarted (now " + status + ")");
        restartFee = RESTART_FEE;
        estimatedCost = calculateTotalCost();
        estimateAgreed = false;
        status = PENDING;
        Contract.post(PENDING.equals(status) && restartFee == RESTART_FEE && !estimateAgreed,
                "course pending with restart fee");
        checkInvariants();
    }

    /**
     * Polymorphism: each item supplies its own cost. Also adds the restart fee and accepted referral charges.
     * <pre>
     * context TreatmentCourse::calculateTotalCost(): Real
     * post: result = restartFee + items->collect(getCost())->sum()
     *                + referrals->select(status = 'ACCEPTED')->collect(additionalCharge)->sum()
     * </pre>
     */
    public double calculateTotalCost() {
        double total = restartFee;
        for (TreatmentItem item : items) {
            total += item.getCost();
        }
        for (Referral referral : referrals) {
            if (Referral.ACCEPTED.equals(referral.getStatus())) {
                total += referral.getAdditionalCharge();
            }
        }
        return total;
    }

    /**
     * Completes the course with the final cost and completion date (recorded by the contact practitioner).
     * <pre>
     * context TreatmentCourse::complete(cost, date)
     * pre BR-16: status = 'ACTIVE'
     * pre BR-17: cost >= 0 and date &lt;&gt; null
     * post:      status = 'COMPLETED' and finalCost = cost and completionDate = date
     * </pre>
     */
    public void complete(double cost, LocalDate date) {
        Contract.pre(ACTIVE.equals(status), "Only an active course can be completed (now " + status + ")");
        if (cost < 0) {
            throw new IllegalArgumentException("final cost must not be negative");
        }
        Objects.requireNonNull(date, "completion date must not be null");
        this.finalCost = cost;
        this.completionDate = date;
        this.status = COMPLETED;
        Contract.post(COMPLETED.equals(status) && finalCost == cost && completionDate.equals(date),
                "course completed with final cost and date");
        checkInvariants();
    }

    // =====================================================================================
    // Association helpers (not drawn in the class diagram)
    // =====================================================================================

    /**
     * <pre>
     * context TreatmentCourse::addPrescription(p)
     * pre BR-18: status = 'ACTIVE' and p &lt;&gt; null
     * post:      prescriptions->includes(p)
     * </pre>
     */
    public void addPrescription(Prescription prescription) {
        Contract.pre(ACTIVE.equals(status), "Prescriptions can only be added to an active course (now " + status + ")");
        prescriptions.add(Objects.requireNonNull(prescription));
    }

    /**
     * <pre>
     * context TreatmentCourse::addReferral(r)
     * pre BR-19: status = 'ACTIVE' and r &lt;&gt; null
     * post:      referrals->includes(r)
     * </pre>
     */
    public void addReferral(Referral referral) {
        Contract.pre(ACTIVE.equals(status), "Referrals can only be made for an active course (now " + status + ")");
        referrals.add(Objects.requireNonNull(referral));
    }

    /** Stores a sent notification so the course keeps a record of what the client was told. */
    public void addNotification(Notification notification) {
        notifications.add(Objects.requireNonNull(notification));
    }

    // =====================================================================================
    // Accessors (read-only views protect the owned lists: encapsulation)
    // =====================================================================================

    public String getCourseId() { return courseId; }
    public Client getClient() { return client; }
    public Practitioner getContactPractitioner() { return contactPractitioner; }
    public List<Practitioner> getPractitioners() { return Collections.unmodifiableList(practitioners); }
    public List<TreatmentItem> getItems() { return Collections.unmodifiableList(items); }
    public List<Prescription> getPrescriptions() { return Collections.unmodifiableList(prescriptions); }
    public List<Referral> getReferrals() { return Collections.unmodifiableList(referrals); }
    public List<Notification> getNotifications() { return Collections.unmodifiableList(notifications); }
    public int getDuration() { return duration; }
    public double getEstimatedCost() { return estimatedCost; }
    public boolean isEstimateAgreed() { return estimateAgreed; }
    public double getFinalCost() { return finalCost; }
    public LocalDate getCompletionDate() { return completionDate; }
    public double getRestartFee() { return restartFee; }
    public String getStatus() { return status; }

    // =====================================================================================
    // Private rules
    // =====================================================================================

    /** BR-07: only a pending or active course can be changed. */
    private void requireOpen() {
        Contract.pre(PENDING.equals(status) || ACTIVE.equals(status),
                "Course " + courseId + " is " + status + " and cannot be changed");
    }

    /** A change in cost means the client has to agree again; an active course goes back to pending. */
    private void reopenAgreement() {
        estimateAgreed = false;
        if (ACTIVE.equals(status)) {
            status = PENDING;
        }
    }

    /** Checks the class invariants BR-01 to BR-06; called at the end of every operation that changes the course. */
    private void checkInvariants() {
        Contract.inv(practitioners.contains(contactPractitioner), "BR-01 the contact practitioner is on the course");
        Contract.inv(duration >= 0 && estimatedCost >= 0 && restartFee >= 0 && finalCost >= 0,
                "BR-02 duration and money amounts are never negative");
        Contract.inv(!ACTIVE.equals(status) || (estimateAgreed && estimatedCost > 0),
                "BR-03 an active course has an agreed estimate");
        Contract.inv(!PENDING.equals(status) || !estimateAgreed,
                "BR-04 a pending course is waiting for agreement");
        Contract.inv(!COMPLETED.equals(status) || completionDate != null,
                "BR-05 a completed course has a completion date");
        Contract.inv(COMPLETED.equals(status) || completionDate == null,
                "BR-06 only a completed course has a completion date");
    }
}
