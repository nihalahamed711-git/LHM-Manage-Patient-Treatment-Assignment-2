package lhm.model;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

/** Unit tests for Prescription and Referral (TC_PR_xx). */
public class PrescriptionReferralTest {

    private static Prescription prescription(boolean repeat) {
        return new Prescription("RX001", repeat, List.of(new Medicine("Ibuprofen", "tablet", 12.50)));
    }

    @Test
    public void newPrescriptionIsActive() { // TC_PR_01
        Prescription p = prescription(false);
        assertEquals(Prescription.ACTIVE, p.getStatus());
        assertEquals(1, p.getMedicines().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void prescriptionNeedsAtLeastOneMedicine() { // TC_PR_02  (BR-20)
        new Prescription("RX001", false, List.of());
    }

    @Test
    public void activePrescriptionCanBeSuspended() { // TC_PR_03
        Prescription p = prescription(false);
        p.suspend();
        assertEquals(Prescription.SUSPENDED, p.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void suspendedPrescriptionCannotBeSuspendedAgain() { // TC_PR_04  (BR-21)
        Prescription p = prescription(false);
        p.suspend();
        p.suspend();
    }

    @Test
    public void suspendedPrescriptionCanBeCancelled() { // TC_PR_05
        Prescription p = prescription(false);
        p.suspend();
        p.cancel();
        assertEquals(Prescription.CANCELLED, p.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void cancelledPrescriptionCannotBeCancelledAgain() { // TC_PR_06  (BR-22)
        Prescription p = prescription(false);
        p.cancel();
        p.cancel();
    }

    @Test
    public void repeatPrescriptionGeneratesNext() { // TC_PR_07
        Prescription next = prescription(true).generateNext();
        assertEquals("RX001-R1", next.getPrescriptionId());
        assertEquals(Prescription.ACTIVE, next.getStatus());
        assertTrue(next.isRepeat());
    }

    @Test(expected = IllegalStateException.class)
    public void nonRepeatPrescriptionCannotGenerateNext() { // TC_PR_08  (BR-23)
        prescription(false).generateNext();
    }

    @Test(expected = IllegalStateException.class)
    public void suspendedRepeatCannotGenerateNext() { // TC_PR_09  (BR-23)
        Prescription p = prescription(true);
        p.suspend();
        p.generateNext();
    }

    @Test
    public void referralAcceptRecordsCharge() { // TC_PR_10
        Referral r = new Referral("REF001", "St Mary's Hospital");
        assertEquals(Referral.PENDING, r.getStatus());
        r.accept(120.00);
        assertEquals(Referral.ACCEPTED, r.getStatus());
        assertEquals(120.00, r.getAdditionalCharge(), 0.001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void referralNegativeChargeIsRejected() { // TC_PR_11  (BR-26)
        new Referral("REF001", "St Mary's Hospital").accept(-5);
    }

    @Test(expected = IllegalStateException.class)
    public void referralCannotBeAnsweredTwice() { // TC_PR_12  (BR-26)
        Referral r = new Referral("REF001", "St Mary's Hospital");
        r.reject();
        r.accept(10);
    }
}
