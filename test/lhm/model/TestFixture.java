package lhm.model;

/** Shared test data. Every test builds its own fresh objects, so tests never depend on each other. */
final class TestFixture {

    private TestFixture() { }

    static Surgeon surgeon() { return new Surgeon("P001", "Dr Amira Khan", "amira@lhm.example"); }

    static Consultant consultant() { return new Consultant("P002", "Dr Leo Moore", "leo@lhm.example"); }

    static Client client() {
        Client c = new Client("C001", "Aisha Rahman", "aisha@example.com");
        c.getMedicalHistory().addAllergy("Penicillin");
        return c;
    }

    /** A pending course with one operation (2500.00) and a duration of 14 days. */
    static TreatmentCourse pendingCourse(Client client, Practitioner contact) {
        TreatmentCourse course = new TreatmentCourse("T001", client, contact);
        course.addItem(new Operation("Knee arthroscopy", 2500.00));
        course.changeDuration(14);
        return course;
    }

    /** An active course: estimated by the contact practitioner and agreed by the client. */
    static TreatmentCourse activeCourse() {
        Surgeon s = surgeon();
        Client c = client();
        TreatmentCourse course = pendingCourse(c, s);
        s.estimateCost(course);
        c.agreeEstimate(course);
        return course;
    }
}
