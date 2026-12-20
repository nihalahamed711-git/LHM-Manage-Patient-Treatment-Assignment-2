# OCL business rules: rule, code location and tests

| ID | OCL (summary) | Code | Tests |
|---|---|---|---|
| BR-01 | `context TreatmentCourse inv: practitioners->includes(contactPractitioner)` (multiplicity 1..*) | `TreatmentCourse.checkInvariants` | TC_TC_01 |
| BR-02 | `inv: duration >= 0 and estimatedCost >= 0 and restartFee >= 0 and finalCost >= 0` | `checkInvariants` | TC_TC_06, 09, 24 |
| BR-03 | `inv: status='ACTIVE' implies estimateAgreed and estimatedCost>0` | `checkInvariants` | TC_TC_11 |
| BR-04 | `inv: status='PENDING' implies not estimateAgreed` | `checkInvariants` | TC_TC_13, 14 |
| BR-05 | `inv: status='COMPLETED' implies completionDate<>null` | `checkInvariants` | TC_TC_22 |
| BR-06 | `inv: status<>'COMPLETED' implies completionDate=null` | `checkInvariants` | TC_TC_22, 26 |
| BR-07 | `pre: status='PENDING' or status='ACTIVE'` (open course) for addItem, addPractitioner, changeDuration, setEstimate, edit | `TreatmentCourse.requireOpen` | TC_TC_21 |
| BR-08 | `pre addItem: not item.conflictsWith(client.medicalHistory)` (allergy) | `TreatmentCourse.addItem`, `Medicine.conflictsWith` | TC_TC_04, TC_PC_11 |
| BR-09 | `pre addPractitioner: not practitioners->includes(p)` | `addPractitioner` | TC_TC_16, 17 |
| BR-10 | `pre changeDuration: days > 0` | `changeDuration` | TC_TC_06 |
| BR-11 | `pre setEstimate: items->notEmpty() and duration>0 and amount>0` | `setEstimate` | TC_TC_07, 08, 09 |
| BR-12 | `pre agreeEstimate: status='PENDING' and estimatedCost>0` | `agreeEstimate` | TC_TC_10, 12 |
| BR-13 | `pre agreeEstimate: estimate equals calculateTotalCost()` | `agreeEstimate` | TC_TC_13 |
| BR-14 | `pre cancel: status is PENDING or ACTIVE` | `cancel` | TC_TC_20, 26 |
| BR-15 | `pre restart: status='CANCELLED'; post: status='PENDING', restartFee=50` | `restart` | TC_TC_18, 19 |
| BR-16 | `pre complete: status='ACTIVE'` | `complete` | TC_TC_23, TC_SYS_15 |
| BR-17 | `pre complete: cost>=0 and date<>null` | `complete` | TC_TC_24, 25 |
| BR-18 | `pre addPrescription: status='ACTIVE'` | `addPrescription` | TC_TC_30 |
| BR-19 | `pre addReferral: status='ACTIVE'` | `addReferral` | TC_TC_29 |
| BR-20 | `context Prescription inv: medicines->notEmpty()` | `Prescription` constructor | TC_PR_02 |
| BR-21 | `pre suspend: status='ACTIVE'` | `Prescription.suspend` | TC_PR_03, 04 |
| BR-22 | `pre cancel: status<>'CANCELLED'` | `Prescription.cancel` | TC_PR_05, 06 |
| BR-23 | `pre generateNext: isRepeat and status='ACTIVE'` | `Prescription.generateNext` | TC_PR_07, 08, 09 |
| BR-24 | `context Referral inv: additionalCharge >= 0` | `Referral.accept` | TC_PR_11 |
| BR-25 | `inv: status='PENDING' implies additionalCharge=0` | `Referral` | TC_PR_10 |
| BR-26 | `pre accept/reject: status='PENDING'` | `Referral.requirePending` | TC_PR_11, 12 |
| BR-27 | `context Notification inv: recipients->notEmpty() and message<>'' and sender<>null` | `Notification` constructor | TC_NB_05, 06, 07 |
| BR-28 | `pre estimateCost/recordFinalCost: course.contactPractitioner = self` | `Practitioner.requireContactPractitioner` | TC_PC_02, 03 |
| BR-29 | `pre Client::agreeEstimate: courses->includes(course)` | `Client.agreeEstimate` | TC_PC_09 |
| BR-30 | `post SmsSender::deliver: text length <= 160` | `SmsSender.deliver` | TC_NB_03, 04 |
| BR-31 | `pre LHMSystem::startTreatment: practitioner.isAvailable()` | `LHMSystem.startTreatment` | TC_SYS_03 |
