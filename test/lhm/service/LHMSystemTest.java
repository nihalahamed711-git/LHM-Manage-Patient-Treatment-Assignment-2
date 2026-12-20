package lhm.service;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import lhm.model.*;
import org.junit.Before;
import org.junit.Test;

/** Integration-style tests of the use case through the system class (facade) (TC_SYS_xx). */
public class LHMSystemTest {

    private Surgeon surgeon;
    private Consultant consultant;
    private EmailSender email;
    private LHMSystem system;
    private Client client;

    @Before
    public void setUp() {
        surgeon = new Surgeon("P001", "Dr Amira Khan", "amira@lhm.example");
        consultant = new Consultant("P002", "Dr Leo Moore", "leo@lhm.example");
        email = new EmailSender();
        system = new LHMSystem(email, List.of(surgeon, consultant));
        client = system.registerClient("Aisha Rahman", "aisha@example.com");
        client.getMedicalHistory().addAllergy("Penicillin");
    }

    private TreatmentCourse activeCourse() {
        TreatmentCourse course = system.startTreatment(client.getClientId(), "P001");
        course.addItem(new Operation("Knee arthroscopy", 2500.00));
        course.changeDuration(14);
        system.estimateCost(course.getCourseId());
        system.agreeEstimate(course.getCourseId());
        return course;
    }

    @Test
    public void registerClientGivesSequentialIds() { // TC_SYS_01
        Client second = system.registerClient("Sam Lee", "sam@example.com");
        assertEquals("C001", client.getClientId());
        assertEquals("C002", second.getClientId());
    }

    @Test
    public void startTreatmentCreatesPendingCourse() { // TC_SYS_02
        TreatmentCourse course = system.startTreatment("C001", "P001");
        assertEquals("T001", course.getCourseId());
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
        assertSame(course, system.getCourse("T001"));
    }

    @Test
    public void startTreatmentFailsWhenPractitionerBusy() { // TC_SYS_03  (BR-31, alternative flow)
        consultant.setAvailable(false);
        try {
            system.startTreatment("C001", "P002");
            fail("a busy practitioner cannot be chosen");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("No practitioner available"));
        }
        assertTrue(client.getCourses().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownClientIsRejected() { // TC_SYS_04
        system.startTreatment("C404", "P001");
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownPractitionerIsRejected() { // TC_SYS_05
        system.startTreatment("C001", "P404");
    }

    @Test
    public void viewMedicalHistoryReturnsClientsHistory() { // TC_SYS_06
        assertTrue(system.viewMedicalHistory("C001").hasAllergyTo("Penicillin"));
    }

    @Test
    public void fullHappyPathEstimateAgreeCompleteWorks() { // TC_SYS_07
        TreatmentCourse course = activeCourse();
        assertEquals(TreatmentCourse.ACTIVE, course.getStatus());
        system.recordFinalCost(course.getCourseId(), 2550.00, LocalDate.of(2026, 12, 10));
        assertEquals(TreatmentCourse.COMPLETED, course.getStatus());
        assertEquals(2550.00, course.getFinalCost(), 0.001);
    }

    @Test
    public void addPractitionerThroughSystem() { // TC_SYS_08
        TreatmentCourse course = activeCourse();
        system.addPractitioner(course.getCourseId(), "P002");
        assertEquals(2, course.getPractitioners().size());
    }

    @Test
    public void editTreatmentThroughSystemReopensAgreement() { // TC_SYS_09
        TreatmentCourse course = activeCourse();
        system.editTreatment(course.getCourseId(),
                new TreatmentCourse.Changes(21, List.of(new Medicine("Ibuprofen", "tablet", 12.50))));
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
    }

    @Test
    public void cancelAndRestartThroughSystem() { // TC_SYS_10
        TreatmentCourse course = activeCourse();
        system.cancelTreatment(course.getCourseId());
        assertEquals(TreatmentCourse.CANCELLED, course.getStatus());
        system.restartTreatment(course.getCourseId());
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
        assertEquals(2550.00, course.getEstimatedCost(), 0.001);
    }

    @Test
    public void prescriptionLifecycleThroughSystem() { // TC_SYS_11
        TreatmentCourse course = activeCourse();
        Prescription p = system.addPrescription(course.getCourseId(), true,
                List.of(new Medicine("Ibuprofen", "tablet", 12.50)));
        assertEquals("RX001", p.getPrescriptionId());
        system.suspendPrescription("RX001");
        assertEquals(Prescription.SUSPENDED, p.getStatus());
        system.cancelPrescription("RX001");
        assertEquals(Prescription.CANCELLED, p.getStatus());
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownPrescriptionIsRejected() { // TC_SYS_12
        system.suspendPrescription("RX404");
    }

    @Test
    public void referralThroughSystemAddsChargeWhenAccepted() { // TC_SYS_13
        TreatmentCourse course = activeCourse();
        Referral r = system.referClient(course.getCourseId(), "St Mary's Hospital");
        r.accept(120.00);
        assertEquals(2620.00, course.calculateTotalCost(), 0.001);
    }

    @Test
    public void notificationGoesToClientAndAllPractitioners() { // TC_SYS_14
        TreatmentCourse course = activeCourse();
        system.addPractitioner(course.getCourseId(), "P002");
        system.sendNotification(course.getCourseId(), "Your plan was updated");
        assertEquals(3, email.getOutbox().size());
        assertEquals(1, course.getNotifications().size());
        assertTrue(email.getOutbox().get(0).contains("[ACTIVE]"));
    }

    @Test(expected = IllegalStateException.class)
    public void completingWithoutAgreementIsRejected() { // TC_SYS_15  (BR-16)
        TreatmentCourse course = system.startTreatment("C001", "P001");
        system.recordFinalCost(course.getCourseId(), 100, LocalDate.now());
    }

    @Test(expected = NullPointerException.class)
    public void systemNeedsASender() { // TC_SYS_16
        new LHMSystem(null, List.of());
    }
}
