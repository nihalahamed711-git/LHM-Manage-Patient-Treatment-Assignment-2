package lhm.model;

import java.util.logging.Logger;

/** A practitioner who carries out operations. */
public class Surgeon extends Practitioner {

    private static final Logger LOG = Logger.getLogger(Surgeon.class.getName());

    public Surgeon(String practitionerId, String name, String contactDetails) {
        super(practitionerId, name, contactDetails);
    }

    public void performOperation(TreatmentCourse course) {
        requireInvolvedInActiveCourse(course);
        LOG.info(getName() + " performed an operation in course " + course.getCourseId());
    }
}
