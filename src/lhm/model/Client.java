package lhm.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A patient of the hospital. A client owns one(composition)
 * and can have any number of treatment courses (association).
 */
public class Client extends Person {

    private final String clientId;
    private final MedicalHistory medicalHistory = new MedicalHistory();
    private final List<TreatmentCourse> courses = new ArrayList<>();

    public Client(String clientId, String name, String contactDetails) {
        super(name, contactDetails);
        this.clientId = requireText(clientId, "client id");
    }

    public String getClientId() {
        return clientId;
    }

    public MedicalHistory getMedicalHistory() {
        return medicalHistory;
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    /**
     * The client agrees the cost estimate of one of their own courses.
     * <pre>
     * context Client::agreeEstimate(course)
     * pre BR-29:  courses->includes(course)
     * post:       course.estimateAgreed = true
     * </pre>
     */
    public void agreeEstimate(TreatmentCourse course) {
        if (course == null || course.getClient() != this) {
            throw new IllegalArgumentException("A client can only agree the estimate of their own course");
        }
        course.agreeEstimate();
    }

    /** Called by the course when it is created, so the two sides of the association stay in step. */
    void addCourse(TreatmentCourse course) {
        courses.add(course);
    }
}
