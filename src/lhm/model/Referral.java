package lhm.model;

/**
 * The referral of a treatment course to another hospital. The other hospital accepts or rejects it,
 * and sets the additional charge for its services.
 * <pre>
 * context Referral
 * inv BR-24: additionalCharge >= 0
 * inv BR-25: status = 'PENDING' implies additionalCharge = 0
 * </pre>
 */
public class Referral {

    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";

    private final String referralId;
    private final String hospitalName;
    private double additionalCharge;
    private String status = PENDING;

    public Referral(String referralId, String hospitalName) {
        this.referralId = Person.requireText(referralId, "referral id");
        this.hospitalName = Person.requireText(hospitalName, "hospital name");
    }

    public String getReferralId() {
        return referralId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public double getAdditionalCharge() {
        return additionalCharge;
    }

    public String getStatus() {
        return status;
    }

    /**
     * The class diagram shows accept(); the charge set by the hospital is passed in so it can be recorded.
     * <pre>
     * context Referral::accept(charge)
     * pre BR-26:  status = 'PENDING' and charge >= 0
     * post:       status = 'ACCEPTED' and additionalCharge = charge
     * </pre>
     */
    public void accept(double charge) {
        requirePending();
        if (charge < 0) {
            throw new IllegalArgumentException("charge must not be negative");
        }
        additionalCharge = charge;
        status = ACCEPTED;
    }

    /**
     * <pre>
     * context Referral::reject()
     * pre BR-26:  status = 'PENDING'
     * post:       status = 'REJECTED'
     * </pre>
     */
    public void reject() {
        requirePending();
        status = REJECTED;
    }

    private void requirePending() {
        if (!PENDING.equals(status)) {
            throw new IllegalStateException("Referral " + referralId + " has already been answered (" + status + ")");
        }
    }
}
