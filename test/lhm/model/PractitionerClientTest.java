package lhm.model;

import static org.junit.Assert.*;

import java.time.LocalDate;
import org.junit.Test;

/** Unit tests for Practitioner, Client, Surgeon, Consultant and MedicalHistory (TC_PC_xx). */
public class PractitionerClientTest {

    @Test
    public void contactPractitionerEstimatesAndStoresCost() { // TC_PC_01
        Surgeon s = TestFixture.surgeon();
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), s);
        assertEquals(2500.00, s.estimateCost(course), 0.001);
        assertEquals(2500.00, course.getEstimatedCost(), 0.001);
    }

    @Test(expected = IllegalStateException.class)
    public void otherPractitionerCannotEstimate() { // TC_PC_02  (BR-28)
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon());
        Consultant other = TestFixture.consultant();
        course.addPractitioner(other);
        other.estimateCost(course);
    }

    @Test(expected = IllegalStateException.class)
    public void otherPractitionerCannotRecordFinalCost() { // TC_PC_03  (BR-28)
        TreatmentCourse course = TestFixture.activeCourse();
        Consultant other = TestFixture.consultant();
        course.addPractitioner(other);
        other.recordFinalCost(course, 100, LocalDate.now());
    }

    @Test
    public void contactPractitionerRecordsFinalCost() { // TC_PC_04
        TreatmentCourse course = TestFixture.activeCourse();
        course.getContactPractitioner().recordFinalCost(course, 2550.00, LocalDate.of(2026, 12, 1));
        assertEquals(TreatmentCourse.COMPLETED, course.getStatus());
    }

    @Test
    public void surgeonCanOperateOnActiveCourse() { // TC_PC_05
        TreatmentCourse course = TestFixture.activeCourse();
        ((Surgeon) course.getContactPractitioner()).performOperation(course); // no exception
    }

    @Test(expected = IllegalStateException.class)
    public void surgeonCannotOperateOnPendingCourse() { // TC_PC_06
        Surgeon s = TestFixture.surgeon();
        s.performOperation(TestFixture.pendingCourse(TestFixture.client(), s));
    }

    @Test(expected = IllegalStateException.class)
    public void consultantNotOnCourseCannotConsult() { // TC_PC_07
        TestFixture.consultant().performConsultation(TestFixture.activeCourse());
    }

    @Test
    public void practitionerIsAvailableByDefaultAndCanBeSetBusy() { // TC_PC_08
        Consultant c = TestFixture.consultant();
        assertTrue(c.isAvailable());
        c.setAvailable(false);
        assertFalse(c.isAvailable());
    }

    @Test(expected = IllegalArgumentException.class)
    public void clientCannotAgreeSomeoneElsesCourse() { // TC_PC_09  (BR-29)
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon());
        new Client("C999", "Other Person", "other@example.com").agreeEstimate(course);
    }

    @Test(expected = IllegalArgumentException.class)
    public void blankNameIsRejected() { // TC_PC_10  (inheritance: Person validation)
        new Client("C002", "  ", "x@example.com");
    }

    @Test
    public void allergyLookupIgnoresCaseAndDuplicates() { // TC_PC_11
        MedicalHistory h = new MedicalHistory();
        h.addAllergy("Penicillin");
        h.addAllergy("penicillin");
        assertEquals(1, h.getAllergies().size());
        assertTrue(h.hasAllergyTo("PENICILLIN"));
        assertFalse(h.hasAllergyTo("Aspirin"));
        assertFalse(h.hasAllergyTo(null));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void medicalHistoryListsAreReadOnly() { // TC_PC_12
        TestFixture.client().getMedicalHistory().getAllergies().add("Aspirin");
    }

    @Test
    public void polymorphicItemsReportTheirOwnCost() { // TC_PC_13
        TreatmentItem op = new Operation("Scan", 100.00);
        TreatmentItem med = new Medicine("Ibuprofen", "tablet", 12.50);
        assertEquals(100.00, op.getCost(), 0.001);
        assertEquals(12.50, med.getCost(), 0.001);
        assertFalse(op.conflictsWith(TestFixture.client().getMedicalHistory()));
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeItemCostIsRejected() { // TC_PC_14
        new Operation("Scan", -1);
    }
}
