package lhm.app;

import lhm.model.Consultant;
import lhm.model.Client;
import lhm.model.EmailSender;
import lhm.model.Medicine;
import lhm.model.Notification;
import lhm.model.Operation;
import lhm.model.Prescription;
import lhm.model.Referral;
import lhm.model.SmsSender;
import lhm.model.Surgeon;
import lhm.model.TreatmentCourse;
import lhm.service.LHMSystem;

import java.time.LocalDate;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "   [log] %5$s%n");

        // Set-up: practitioners, notification channels and the system class
        Surgeon surgeon = new Surgeon("P001", "Dr Amira Khan", "amira.khan@lhm.example");
        Consultant consultant = new Consultant("P002", "Dr Leo Moore", "leo.moore@lhm.example");
        EmailSender email = new EmailSender();
        SmsSender sms = new SmsSender();
        LHMSystem system = new LHMSystem(email, List.of(surgeon, consultant));

        step("1. Register the client and start a treatment course");
        Client client = system.registerClient("Aisha Rahman", "aisha.rahman@example.com");
        client.getMedicalHistory().addAllergy("Penicillin");
        client.getMedicalHistory().addRecord("2024: appendectomy");
        TreatmentCourse course = system.startTreatment(client.getClientId(), "P001");
        System.out.println("Course " + course.getCourseId() + " started, status " + course.getStatus());

        step("2. Review the medical history (allergy check)");
        System.out.println("Allergies: " + system.viewMedicalHistory(client.getClientId()).getAllergies());

        step("3. Define items and duration (an allergic medicine is rejected)");
        course.addItem(new Operation("Knee arthroscopy", 2500.00));
        course.addItem(new Medicine("Ibuprofen", "tablet", 12.50));
        try {
            course.addItem(new Medicine("Penicillin", "tablet", 8.00));
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
        course.changeDuration(14);

        step("4. Estimate the cost and obtain the client's agreement");
        System.out.println("Estimate: " + system.estimateCost(course.getCourseId()));
        system.agreeEstimate(course.getCourseId());
        System.out.println("Status: " + course.getStatus() + ", agreed: " + course.isEstimateAgreed());

        step("5. Complex treatment: add a second practitioner");
        system.addPractitioner(course.getCourseId(), "P002");
        surgeon.performOperation(course);
        consultant.performConsultation(course);

        step("6. Prescriptions: create a repeat prescription, repeat it, suspend it");
        Prescription prescription = system.addPrescription(course.getCourseId(), true,
                List.of(new Medicine("Ibuprofen", "tablet", 12.50)));
        Prescription next = prescription.generateNext();
        system.suspendPrescription(prescription.getPrescriptionId());
        System.out.println(prescription.getPrescriptionId() + " is " + prescription.getStatus()
                + "; repeat " + next.getPrescriptionId() + " is " + next.getStatus());

        step("7. Refer the client to another hospital");
        Referral referral = system.referClient(course.getCourseId(), "St Mary's Hospital");
        referral.accept(120.00);
        System.out.println("Referral " + referral.getReferralId() + " " + referral.getStatus()
                + ", total now " + course.calculateTotalCost());

        step("8. Edit the treatment: longer duration and an extra item (estimate must be agreed again)");
        system.editTreatment(course.getCourseId(),
                new TreatmentCourse.Changes(21, List.of(new Medicine("Paracetamol", "tablet", 4.00))));
        System.out.println("Status: " + course.getStatus() + " (waiting for the client)");
        system.estimateCost(course.getCourseId());
        system.agreeEstimate(course.getCourseId());
        System.out.println("Status: " + course.getStatus() + ", estimate " + course.getEstimatedCost());

        step("9. Notifications: same message, two channels (Bridge pattern)");
        system.sendNotification(course.getCourseId(), "Your treatment plan has been updated.");
        Notification notification = course.getNotifications().get(0);
        notification.setSender(sms);
        notification.send();
        email.getOutbox().forEach(line -> System.out.println("   " + line));
        sms.getOutbox().forEach(line -> System.out.println("   " + line));

        step("10. Cancel, restart (extra fee) and complete the course");
        system.cancelTreatment(course.getCourseId());
        System.out.println("Status: " + course.getStatus());
        system.restartTreatment(course.getCourseId());
        System.out.println("Status: " + course.getStatus() + ", restart fee " + course.getRestartFee()
                + ", new estimate " + course.getEstimatedCost());
        system.estimateCost(course.getCourseId());
        system.agreeEstimate(course.getCourseId());
        system.recordFinalCost(course.getCourseId(), 2961.50, LocalDate.of(2026, 12, 10));
        System.out.println("Status: " + course.getStatus() + ", final cost " + course.getFinalCost()
                + ", completed " + course.getCompletionDate());

        step("11. A rule is broken: an unavailable practitioner cannot start a course");
        consultant.setAvailable(false);
        try {
            system.startTreatment(client.getClientId(), "P002");
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }

    private static void step(String title) {
        System.out.println();
        System.out.println(title);
    }
}
