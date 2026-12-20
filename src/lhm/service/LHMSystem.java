package lhm.service;

import lhm.model.Client;
import lhm.model.MedicalHistory;
import lhm.model.MessageSender;
import lhm.model.Medicine;
import lhm.model.Notification;
import lhm.model.Person;
import lhm.model.Practitioner;
import lhm.model.Prescription;
import lhm.model.Referral;
import lhm.model.StatusNotification;
import lhm.model.TreatmentCourse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The system class (facade) for the use case Manage Patient Treatment.
 * <p>
 * Receptionists, practitioners and clients all work through these public operations; each one finds the
 * objects involved and hands the work to them, so the business rules stay inside the domain classes.
 * It is also the Bridge "Client": it only knows {@link Notification}, never a concrete channel.
 */
public class LHMSystem {

    private final Map<String, Client> clients = new LinkedHashMap<>();
    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<>();
    private final Map<String, Practitioner> practitioners = new LinkedHashMap<>();
    private final MessageSender notificationSender;

    private int clientCount;
    private int courseCount;
    private int prescriptionCount;
    private int referralCount;

    /**
     * @param notificationSender the channel used for notifications (email, text message, ...)
     * @param staff              the practitioners known to the system
     */
    public LHMSystem(MessageSender notificationSender, Collection<? extends Practitioner> staff) {
        this.notificationSender = Objects.requireNonNull(notificationSender, "notification sender must not be null");
        for (Practitioner practitioner : Objects.requireNonNull(staff, "staff must not be null")) {
            practitioners.put(practitioner.getPractitionerId(), practitioner);
        }
    }

    // ---- start of the treatment ----

    /** Registers a new client. */
    public Client registerClient(String name, String contactDetails) {
        Client client = new Client(String.format("C%03d", ++clientCount), name, contactDetails);
        clients.put(client.getClientId(), client);
        return client;
    }

    /**
     * Starts a treatment course with the chosen contact practitioner, who must be available.
     * <pre>
     * context LHMSystem::startTreatment(clientId, practitionerId)
     * pre BR-31:  clients->exists(c | c.clientId = clientId) and practitioner.isAvailable()
     * post:       courses->exists(t | t.client.clientId = clientId and t.status = 'PENDING')
     * </pre>
     */
    public TreatmentCourse startTreatment(String clientId, String practitionerId) {
        Client client = requireClient(clientId);
        Practitioner practitioner = requirePractitioner(practitionerId);
        if (!practitioner.isAvailable()) {
            throw new IllegalStateException("No practitioner available: " + practitioner.getName() + " is busy");
        }
        TreatmentCourse course = new TreatmentCourse(String.format("T%03d", ++courseCount), client, practitioner);
        courses.put(course.getCourseId(), course);
        return course;
    }

    public MedicalHistory viewMedicalHistory(String clientId) {
        return requireClient(clientId).getMedicalHistory();
    }

    // ---- estimate and agreement ----

    /** The contact practitioner estimates the cost; 
     * 
     * the estimate is returned and stored on the course. */
    public double estimateCost(String courseId) {
        TreatmentCourse course = requireCourse(courseId);
        return course.getContactPractitioner().estimateCost(course);
    }

    /** The client agrees the estimate, which makes the course active. */
    public void agreeEstimate(String courseId) {
        TreatmentCourse course = requireCourse(courseId);
        course.getClient().agreeEstimate(course);
    }

    // ---- changes during treatment ----

    public void addPractitioner(String courseId, String practitionerId) {
        requireCourse(courseId).addPractitioner(requirePractitioner(practitionerId));
    }

    public void editTreatment(String courseId, TreatmentCourse.Changes changes) {
        requireCourse(courseId).edit(changes);
    }

    public void cancelTreatment(String courseId) {
        requireCourse(courseId).cancel();
    }

    public void restartTreatment(String courseId) {
        requireCourse(courseId).restart();
    }

    // ---- prescriptions ----

    public Prescription addPrescription(String courseId, boolean repeat, List<Medicine> medicines) {
        TreatmentCourse course = requireCourse(courseId);
        Prescription prescription = new Prescription(String.format("RX%03d", ++prescriptionCount), repeat, medicines);
        course.addPrescription(prescription);
        return prescription;
    }

    public void suspendPrescription(String prescriptionId) {
        findPrescription(prescriptionId).suspend();
    }

    public void cancelPrescription(String prescriptionId) {
        findPrescription(prescriptionId).cancel();
    }

    // ---- notification and referral ----

    /**
     * Sends a status notification to the client and every practitioner on the course.
     * <pre>
     * context LHMSystem::sendNotification(courseId, message)
     * pre:   message.size() > 0
     * post:  course.notifications->size() = course.notifications@pre->size() + 1
     * </pre>
     */
    public void sendNotification(String courseId, String message) {
        TreatmentCourse course = requireCourse(courseId);
        List<Person> recipients = new ArrayList<>();
        recipients.add(course.getClient());
        recipients.addAll(course.getPractitioners());
        Notification notification = new StatusNotification(message, course.getStatus(), recipients, notificationSender);
        notification.send();
        course.addNotification(notification);
    }

    /** Refers the client to another hospital; the hospital then accepts or rejects the referral. */
    public Referral referClient(String courseId, String hospital) {
        TreatmentCourse course = requireCourse(courseId);
        Referral referral = new Referral(String.format("REF%03d", ++referralCount), hospital);
        course.addReferral(referral);
        return referral;
    }

    // ---- completion ----

    /** The contact practitioner records the final cost and completion date, which completes the course. */
    public void recordFinalCost(String courseId, double cost, LocalDate date) {
        TreatmentCourse course = requireCourse(courseId);
        course.getContactPractitioner().recordFinalCost(course, cost, date);
    }

    // ---- read-only look-ups (helpers, not part of the use case) ----

    public Client getClient(String clientId) {
        return requireClient(clientId);
    }

    public TreatmentCourse getCourse(String courseId) {
        return requireCourse(courseId);
    }

    // ---- private helpers ----

    private Client requireClient(String id) {
        return lookup(clients, id, "client");
    }

    private TreatmentCourse requireCourse(String id) {
        return lookup(courses, id, "treatment course");
    }

    private Practitioner requirePractitioner(String id) {
        return lookup(practitioners, id, "practitioner");
    }

    private Prescription findPrescription(String prescriptionId) {
        for (TreatmentCourse course : courses.values()) {
            for (Prescription prescription : course.getPrescriptions()) {
                if (prescription.getPrescriptionId().equals(prescriptionId)) {
                    return prescription;
                }
            }
        }
        throw new IllegalArgumentException("Unknown prescription: " + prescriptionId);
    }

    private static <T> T lookup(Map<String, T> map, String id, String what) {
        T found = id == null ? null : map.get(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown " + what + ": " + id);
        }
        return found;
    }
}
