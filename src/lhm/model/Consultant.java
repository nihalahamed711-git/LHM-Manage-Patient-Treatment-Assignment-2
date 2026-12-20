package lhm.model;

import java.util.logging.Logger;

/** A practitioner who gives consultations and check-ups. */
public class Consultant extends Practitioner {

    private static final Logger LOG = Logger.getLogger(Consultant.class.getName());

    public Consultant(String practitionerId, String name, String contactDetails) {
        super(practitionerId, name, contactDetails);
    }

    public void performConsultation(TreatmentCourse course) {
        requireInvolvedInActiveCourse(course);
        LOG.info(getName() + " gave a consultation in course " + course.getCourseId());
    }
}
