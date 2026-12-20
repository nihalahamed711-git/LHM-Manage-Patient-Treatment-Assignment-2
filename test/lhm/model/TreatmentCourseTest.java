package lhm.model;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.Test;

/** Unit tests for TreatmentCourse: business rules, state changes and the OCL invariants (TC_TC_xx). */
public class TreatmentCourseTest {

    private static final double DELTA = 0.001;

    // ---------- creation (BR-01) ----------
    @Test
    public void newCourseIsPendingWithContactPractitioner() { // TC_TC_01
        Surgeon s = TestFixture.surgeon();
        Client c = TestFixture.client();
        TreatmentCourse course = new TreatmentCourse("T001", c, s);
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
        assertEquals(1, course.getPractitioners().size());
        assertTrue(course.getPractitioners().contains(s));
        assertTrue(c.getCourses().contains(course));
    }

    @Test(expected = NullPointerException.class)
    public void courseWithoutClientIsRejected() { // TC_TC_02
        new TreatmentCourse("T001", null, TestFixture.surgeon());
    }

    // ---------- items, allergy rule (BR-08) and cost ----------
    @Test
    public void totalCostIsSumOfItems() { // TC_TC_03  (polymorphism: Operation and Medicine)
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon());
        course.addItem(new Medicine("Ibuprofen", "tablet", 12.50));
        assertEquals(2512.50, course.calculateTotalCost(), DELTA);
    }

    @Test
    public void allergicMedicineIsRejectedAndNotStored() { // TC_TC_04
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon());
        try {
            course.addItem(new Medicine("penicillin", "tablet", 8.00)); // case-insensitive match
            fail("expected the allergy rule to reject the item");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("allergic"));
        }
        assertEquals(1, course.getItems().size());
    }

    @Test(expected = NullPointerException.class)
    public void nullItemIsRejected() { // TC_TC_05
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon()).addItem(null);
    }

    // ---------- duration (BR-10) ----------
    @Test(expected = IllegalArgumentException.class)
    public void zeroDurationIsRejected() { // TC_TC_06
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon()).changeDuration(0);
    }

    // ---------- estimate and agreement (BR-11, BR-12, BR-13) ----------
    @Test
    public void estimateWithoutItemsIsRejected() { // TC_TC_07
        TreatmentCourse course = new TreatmentCourse("T001", TestFixture.client(), TestFixture.surgeon());
        course.changeDuration(5);
        try {
            course.setEstimate(100);
            fail("a course with no items cannot be estimated");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("item"));
        }
    }

    @Test(expected = IllegalStateException.class)
    public void estimateWithoutDurationIsRejected() { // TC_TC_08
        TreatmentCourse course = new TreatmentCourse("T001", TestFixture.client(), TestFixture.surgeon());
        course.addItem(new Operation("Scan", 100));
        course.setEstimate(100);
    }

    @Test(expected = IllegalArgumentException.class)
    public void estimateOfZeroIsRejected() { // TC_TC_09
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon()).setEstimate(0);
    }

    @Test(expected = IllegalStateException.class)
    public void agreeingWithoutEstimateIsRejected() { // TC_TC_10
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon()).agreeEstimate();
    }

    @Test
    public void agreeingEstimateActivatesCourse() { // TC_TC_11
        TreatmentCourse course = TestFixture.activeCourse();
        assertEquals(TreatmentCourse.ACTIVE, course.getStatus());
        assertTrue(course.isEstimateAgreed());
        assertEquals(2500.00, course.getEstimatedCost(), DELTA);
    }

    @Test(expected = IllegalStateException.class)
    public void agreeingTwiceIsRejected() { // TC_TC_12
        TestFixture.activeCourse().agreeEstimate();
    }

    @Test
    public void staleEstimateCannotBeAgreed() { // TC_TC_13
        TreatmentCourse course = TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon());
        course.setEstimate(2500.00);
        course.addItem(new Medicine("Ibuprofen", "tablet", 12.50)); // estimate now out of date
        try {
            course.agreeEstimate();
            fail("a stale estimate must not be agreed");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("out of date"));
        }
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
    }

    // ---------- editing during treatment ----------
    @Test
    public void editingActiveCourseReopensAgreement() { // TC_TC_14
        TreatmentCourse course = TestFixture.activeCourse();
        course.edit(new TreatmentCourse.Changes(21, List.of(new Medicine("Paracetamol", "tablet", 4.00))));
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
        assertFalse(course.isEstimateAgreed());
        assertEquals(21, course.getDuration());
        assertEquals(2504.00, course.calculateTotalCost(), DELTA);
    }

    @Test
    public void editingDurationOnlyKeepsCourseActive() { // TC_TC_15
        TreatmentCourse course = TestFixture.activeCourse();
        course.edit(new TreatmentCourse.Changes(30, null));
        assertEquals(TreatmentCourse.ACTIVE, course.getStatus());
        assertEquals(30, course.getDuration());
    }

    // ---------- practitioners (BR-09) ----------
    @Test
    public void secondPractitionerCanBeAdded() { // TC_TC_16
        TreatmentCourse course = TestFixture.activeCourse();
        Consultant extra = TestFixture.consultant();
        course.addPractitioner(extra);
        assertEquals(2, course.getPractitioners().size());
        assertSame(extra, course.getPractitioners().get(1));
    }

    @Test(expected = IllegalStateException.class)
    public void samePractitionerCannotBeAddedTwice() { // TC_TC_17
        TreatmentCourse course = TestFixture.activeCourse();
        course.addPractitioner(course.getContactPractitioner());
    }

    // ---------- cancel and restart (BR-14, BR-15) ----------
    @Test
    public void cancelledCourseCanBeRestartedWithFee() { // TC_TC_18
        TreatmentCourse course = TestFixture.activeCourse();
        course.cancel();
        assertEquals(TreatmentCourse.CANCELLED, course.getStatus());
        course.restart();
        assertEquals(TreatmentCourse.PENDING, course.getStatus());
        assertEquals(TreatmentCourse.RESTART_FEE, course.getRestartFee(), DELTA);
        assertEquals(2550.00, course.calculateTotalCost(), DELTA);
        assertFalse(course.isEstimateAgreed());
    }

    @Test(expected = IllegalStateException.class)
    public void activeCourseCannotBeRestarted() { // TC_TC_19
        TestFixture.activeCourse().restart();
    }

    @Test(expected = IllegalStateException.class)
    public void cancelledCourseCannotBeCancelledAgain() { // TC_TC_20
        TreatmentCourse course = TestFixture.activeCourse();
        course.cancel();
        course.cancel();
    }

    @Test(expected = IllegalStateException.class)
    public void cancelledCourseCannotBeEdited() { // TC_TC_21
        TreatmentCourse course = TestFixture.activeCourse();
        course.cancel();
        course.addItem(new Operation("Scan", 100));
    }

    // ---------- completion (BR-16, BR-17, BR-05, BR-06) ----------
    @Test
    public void activeCourseCanBeCompleted() { // TC_TC_22
        TreatmentCourse course = TestFixture.activeCourse();
        course.complete(2600.00, LocalDate.of(2026, 12, 10));
        assertEquals(TreatmentCourse.COMPLETED, course.getStatus());
        assertEquals(2600.00, course.getFinalCost(), DELTA);
        assertEquals(LocalDate.of(2026, 12, 10), course.getCompletionDate());
    }

    @Test(expected = IllegalStateException.class)
    public void pendingCourseCannotBeCompleted() { // TC_TC_23
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon()).complete(100, LocalDate.now());
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeFinalCostIsRejected() { // TC_TC_24
        TestFixture.activeCourse().complete(-1, LocalDate.now());
    }

    @Test(expected = NullPointerException.class)
    public void completionNeedsADate() { // TC_TC_25
        TestFixture.activeCourse().complete(100, null);
    }

    @Test(expected = IllegalStateException.class)
    public void completedCourseCannotBeCancelled() { // TC_TC_26
        TreatmentCourse course = TestFixture.activeCourse();
        course.complete(100, LocalDate.now());
        course.cancel();
    }

    // ---------- referrals and prescriptions on the course (BR-18, BR-19) ----------
    @Test
    public void acceptedReferralChargeIsAddedToTotal() { // TC_TC_27
        TreatmentCourse course = TestFixture.activeCourse();
        Referral referral = new Referral("REF001", "St Mary's Hospital");
        course.addReferral(referral);
        assertEquals(2500.00, course.calculateTotalCost(), DELTA); // pending referral adds nothing
        referral.accept(120.00);
        assertEquals(2620.00, course.calculateTotalCost(), DELTA);
    }

    @Test
    public void rejectedReferralAddsNothing() { // TC_TC_28
        TreatmentCourse course = TestFixture.activeCourse();
        Referral referral = new Referral("REF001", "St Mary's Hospital");
        course.addReferral(referral);
        referral.reject();
        assertEquals(2500.00, course.calculateTotalCost(), DELTA);
    }

    @Test(expected = IllegalStateException.class)
    public void referralNeedsActiveCourse() { // TC_TC_29
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon())
                .addReferral(new Referral("REF001", "St Mary's Hospital"));
    }

    @Test(expected = IllegalStateException.class)
    public void prescriptionNeedsActiveCourse() { // TC_TC_30
        TestFixture.pendingCourse(TestFixture.client(), TestFixture.surgeon())
                .addPrescription(new Prescription("RX001", false, List.of(new Medicine("Ibuprofen", "tablet", 1))));
    }

    // ---------- encapsulation ----------
    @Test(expected = UnsupportedOperationException.class)
    public void itemListCannotBeChangedFromOutside() { // TC_TC_31
        TestFixture.activeCourse().getItems().clear();
    }
}
