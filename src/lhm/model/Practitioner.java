package lhm.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A medical professional who treats clients.
 * <p>
 * Abstract because every practitioner is either a {@link Surgeon} or a {@link Consultant};
 * the shared behaviour (availability, estimating and recording the final cost) lives here once.
 */
public abstract class Practitioner extends Person {

    private final String practitionerId;
    private boolean available = true;

    protected Practitioner(String practitionerId, String name, String contactDetails) {
        super(name, contactDetails);
        this.practitionerId = requireText(practitionerId, "practitioner id");
    }

    public String getPractitionerId() {
        return practitionerId;
    }

    public boolean isAvailable() {
        return available;
    }

    /** Lets the system (or a test) mark a practitioner as busy or free. */
    public void setAvailable(boolean available) {
        this.available = available;
    }

    /**
     * The contact practitioner estimates the cost of the course and stores it on the course.
     * <pre>
     * context Practitioner::estimateCost(course): Real
     * pre BR-28:  course.contactPractitioner = self
     * post:       result = course.calculateTotalCost() and course.estimatedCost = result
     * </pre>
     */
    public double estimateCost(TreatmentCourse course) {
        requireContactPractitioner(course);
        double total = course.calculateTotalCost();
        course.setEstimate(total);
        return total;
    }

    /**
     * The contact practitioner records the final cost and completion date at the end of the treatment.
     * <pre>
     * context Practitioner::recordFinalCost(course, cost, date)
     * pre BR-28:  course.contactPractitioner = self
     * post:       course.status = 'COMPLETED'
     * </pre>
     */
    public void recordFinalCost(TreatmentCourse course, double cost, LocalDate date) {
        requireContactPractitioner(course);
        course.complete(cost, date);
    }

    private void requireContactPractitioner(TreatmentCourse course) {
        Objects.requireNonNull(course, "course must not be null");
        if (course.getContactPractitioner() != this) {
            throw new IllegalStateException(getName() + " is not the contact practitioner of course " + course.getCourseId());
        }
    }

    /** Shared rule for clinical work: the practitioner must be on the course and the course must be active. */
    protected void requireInvolvedInActiveCourse(TreatmentCourse course) {
        Objects.requireNonNull(course, "course must not be null");
        if (!course.getPractitioners().contains(this)) {
            throw new IllegalStateException(getName() + " is not involved in course " + course.getCourseId());
        }
        if (!TreatmentCourse.ACTIVE.equals(course.getStatus())) {
            throw new IllegalStateException("Course " + course.getCourseId() + " is not active");
        }
    }
}
