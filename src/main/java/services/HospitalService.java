package services;

import exceptions.AppointmentConflictException;
import exceptions.DuplicateIdException;
import exceptions.InvalidPaymentException;
import exceptions.RoomUnavailableException;
import management.Admission;
import management.Department;
import management.Hospital;
import management.Room;
import management.billings.Bill;
import management.billings.Payment;
import management.records.Appointment;
import management.records.EmploymentStatus;
import management.records.MedicalRecord;
import management.records.Prescription;
import people.Administrator;
import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;
import people.Staff;
import storage.Checks;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/*
 * Middle service layer shared by both the JavaFX desktop UI and the console UI.
 * Every hospital action (medicine orders, appointments, admissions, billing,
 * searches, and medical records) passes through here so permission checks
 * and business rules live in one place.
 */
public final class HospitalService {

    // Medicine catalog item
    public static class MedicineItem {
        private final String name;
        private final double price;

        public MedicineItem(String name, double price) {
            this.name = Checks.text(name, "Medicine name");
            this.price = Checks.money(price);
        }

        public String getName() {
            return name;
        }

        public double getPrice() {
            return price;
        }
    }


    private final Hospital hospital;
    private final AuthService auth;
    private final ArrayList<String> waiting = new ArrayList<String>();


    // Constructor

    public HospitalService(Hospital hospital, AuthService auth) {
        auth.requireHospital(hospital);
        this.auth = auth;
        this.hospital = Objects.requireNonNull(hospital);
    }


    private void requireRegistered(Person person) {
        if (hospital.findPerson(person.getID()) != person) {
            throw new IllegalArgumentException("Register " + person.getID() + " first");
        }
    }


    // Room types

    public String addRoomType(String type) {
        auth.requireAdministrator();

        return hospital.addRoomType(type);
    }


    // Medicine ordering

    // Available medicines catalog
    public ArrayList<MedicineItem> availableMedicines() {
        ArrayList<MedicineItem> items = new ArrayList<MedicineItem>();
        items.add(new MedicineItem("Paracetamol 500mg", 20.0));
        items.add(new MedicineItem("Amoxicillin 500mg", 80.0));
        items.add(new MedicineItem("Omeprazole 20mg", 60.0));
        items.add(new MedicineItem("Cetirizine 10mg", 40.0));
        items.add(new MedicineItem("Oral Rehydration Saline", 30.0));
        items.add(new MedicineItem("Vitamin C 500mg", 50.0));

        return items;
    }


    /*
     * Medicine order and bill creation.
     * Only desk staff or the owning patient can place an order.
     * The total is placed in otherCharges of a new B-MED-... bill
     * so it shows up automatically on the patient's Bills tab.
     */
    public Bill orderMedicine(Patient patient, String medicineName, int quantity, double unitPrice)
            throws DuplicateIdException {
        auth.requireDeskOrOwner(patient);
        requireRegistered(patient);

        String checkedName = Checks.text(medicineName, "Medicine");
        int checkedQty = Checks.positive(quantity);
        double checkedPrice = Checks.money(unitPrice);
        double total = Checks.money(checkedPrice * checkedQty);

        if (total <= 0.0) {
            throw new IllegalArgumentException("Order total must be greater than zero");
        }

        String billId = "B-MED-" + UUID.randomUUID().toString().substring(0, 8);
        Bill bill = new Bill(billId, patient, 0.0, 0.0, total);
        bill.setDescription("Medicine order: " + checkedQty + " x " + checkedName
                + " @ BDT " + Checks.formatMoney(checkedPrice));
        hospital.addBill(bill);

        return bill;
    }


    // Appointments

    public Appointment bookAppointment(Patient patient, Doctor doctor, LocalDateTime start,
                                       int minutes, String reason) throws AppointmentConflictException {
        auth.requireDeskOrOwner(patient);
        requireRegistered(patient);
        requireRegistered(doctor);

        if (minutes < 5 || minutes > 240) {
            throw new IllegalArgumentException("Duration must be between 5 and 240 minutes");
        }

        Appointment visit = new Appointment(UUID.randomUUID().toString(), patient, doctor, start, minutes, reason);
        waiting.remove(patient.getID());

        return visit;
    }


    public Bill completeAppointment(Appointment visit) throws DuplicateIdException {
        if (auth.user() != visit.getDoctor()) {
            throw new IllegalStateException("Only the assigned doctor can complete a visit");
        }

        requireRegistered(visit.getDoctor());
        requireRegistered(visit.getPatient());

        if (!visit.getDoctor().isActive()) {
            throw new IllegalStateException("Doctor unavailable");
        }

        String id = "B-" + visit.getID();
        if (hospital.findBill(id) != null) {
            throw new DuplicateIdException("Visit already billed");
        }

        Bill bill = new Bill(id, visit.getPatient(), visit.getConsultationRate(), 0.0, 0.0);
        visit.complete();
        hospital.addBill(bill);

        return bill;
    }


    public void cancel(Appointment appointment) {
        requireRegistered(appointment.getPatient());
        requireRegistered(appointment.getDoctor());
        auth.checkChange(appointment);
        appointment.cancel();
    }


    public void reschedule(Appointment appointment, LocalDateTime time) throws AppointmentConflictException {
        requireRegistered(appointment.getPatient());
        requireRegistered(appointment.getDoctor());
        auth.checkChange(appointment);
        appointment.reschedule(time);
    }


    // Admissions and rooms

    public Admission admitPatient(Patient patient, Doctor doctor, Room room) throws RoomUnavailableException {
        auth.requireDesk();
        requireRegistered(patient);
        requireRegistered(doctor);

        boolean belongs = false;
        ArrayList<Department> departments = hospital.getDepartments();
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).findRoom(room.getID()) == room) {
                belongs = true;
                break;
            }
        }

        if (!belongs) {
            throw new IllegalArgumentException("Room does not belong to this hospital");
        }

        return new Admission(UUID.randomUUID().toString(), patient, doctor, room, LocalDateTime.now());
    }


    public Bill dischargeAndBill(Admission stay, double extras) throws DuplicateIdException {
        auth.requireDesk();
        requireRegistered(stay.getPatient());
        requireRegistered(stay.getDoctor());

        String id = "B-" + stay.getID();
        if (hospital.findBill(id) != null) {
            throw new DuplicateIdException("Stay already billed");
        }

        double checked = Checks.money(extras);
        stay.discharge(LocalDateTime.now());

        Bill bill = new Bill(id, stay.getPatient(), stay.getConsultationRate(),
                stay.calculateRoomCharge(), checked);
        hospital.addBill(bill);

        // Nurse assignment cleanup on discharge
        ArrayList<Nurse> nurses = hospital.getNurses();
        for (int i = 0; i < nurses.size(); i++) {
            nurses.get(i).removePatient(stay.getPatient());
        }

        return bill;
    }


    public ArrayList<Admission> activeAdmissions() {
        auth.requireDesk();
        ArrayList<Admission> active = new ArrayList<Admission>();
        ArrayList<Patient> patients = hospital.getPatients();

        for (int i = 0; i < patients.size(); i++) {
            ArrayList<Admission> history = patients.get(i).getAdmissionHistory();
            for (int j = 0; j < history.size(); j++) {
                Admission stay = history.get(j);
                if (stay.isActive()) {
                    active.add(stay);
                }
            }
        }

        return active;
    }


    public int freeBeds() {
        auth.requireDesk();
        int total = 0;
        ArrayList<Department> departments = hospital.getDepartments();

        for (int i = 0; i < departments.size(); i++) {
            ArrayList<Room> rooms = departments.get(i).getRooms();
            for (int j = 0; j < rooms.size(); j++) {
                total += rooms.get(j).getAvailableBeds();
            }
        }

        return total;
    }


    // Shared active staff lists (reused by JavaFX and console menus)

    public ArrayList<Doctor> activeDoctors() {
        ArrayList<Doctor> active = new ArrayList<Doctor>();
        ArrayList<Doctor> all = hospital.getDoctors();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isActive()) {
                active.add(all.get(i));
            }
        }

        return active;
    }


    public ArrayList<Nurse> activeNurses() {
        ArrayList<Nurse> active = new ArrayList<Nurse>();
        ArrayList<Nurse> all = hospital.getNurses();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isActive()) {
                active.add(all.get(i));
            }
        }

        return active;
    }


    // Staff and nurse assignments

    public void changeStaffStatus(Staff staff, EmploymentStatus status) {
        auth.requireAdministrator();
        requireRegistered(staff);

        if (status != EmploymentStatus.ACTIVE) {
            if (staff == auth.user() || staff.getID().equals("40001")) {
                throw new IllegalArgumentException("Your account and the founding administrator must stay active");
            }

            if (staff instanceof Doctor) {
                Doctor doctor = (Doctor) staff;
                ArrayList<Appointment> visits = doctor.getAppointments();
                for (int i = 0; i < visits.size(); i++) {
                    if (visits.get(i).getStatus() == Appointment.Status.SCHEDULED) {
                        throw new IllegalStateException(
                                "Close or cancel open visits and discharge assigned patients first");
                    }
                }

                ArrayList<Admission> stays = activeAdmissions();
                for (int i = 0; i < stays.size(); i++) {
                    if (stays.get(i).getDoctor() == doctor) {
                        throw new IllegalStateException(
                                "Close or cancel open visits and discharge assigned patients first");
                    }
                }
            }

            if (staff instanceof Nurse) {
                Nurse nurse = (Nurse) staff;
                if (nurse.getPatientCount() > 0) {
                    throw new IllegalStateException("Remove patient assignments first");
                }
            }
        }

        staff.setStatus(status);
    }


    public void assignNurse(Nurse nurse, Patient patient) {
        auth.requireDesk();
        requireRegistered(nurse);
        requireRegistered(patient);

        if (!patient.isAdmitted()) {
            throw new IllegalStateException("Patient is not admitted");
        }

        nurse.assignPatient(patient);
    }


    public void removeAssignment(Nurse nurse, Patient patient) {
        auth.requireDesk();
        requireRegistered(nurse);
        requireRegistered(patient);
        nurse.removePatient(patient);
    }


    // Waiting list and patient search

    public void toggleWaiting(Patient patient) {
        auth.requireDesk();
        requireRegistered(patient);

        String id = patient.getID();
        if (!waiting.remove(id)) {
            waiting.add(id);
        }
    }


    public String waitingList() {
        auth.requireDesk();
        if (waiting.isEmpty()) {
            return "No patients waiting";
        }

        String result = "";
        for (int i = 0; i < waiting.size(); i++) {
            String id = waiting.get(i);
            Person person = hospital.findPerson(id);
            String name = person == null ? "Unknown" : person.getName();
            result += (i + 1) + ". " + id + "  " + name + "\n";
        }

        return result;
    }


    // Patient text and blood group search
    public ArrayList<Patient> searchPatients(String query, String bloodGroup) {
        auth.requireDesk();
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        String bg = bloodGroup == null ? "" : bloodGroup.strip();
        boolean filterBlood = !bg.isEmpty() && !bg.equalsIgnoreCase("All")
                && !bg.equalsIgnoreCase("All blood groups");

        ArrayList<Patient> matches = new ArrayList<Patient>();
        ArrayList<Patient> all = hospital.getPatients();

        for (int i = 0; i < all.size(); i++) {
            Patient p = all.get(i);
            if (filterBlood && !p.getBloodGroup().equalsIgnoreCase(bg)) {
                continue;
            }

            if (q.isEmpty()
                    || p.getID().toLowerCase(Locale.ROOT).contains(q)
                    || p.getName().toLowerCase(Locale.ROOT).contains(q)
                    || p.getPhoneNumber().toLowerCase(Locale.ROOT).contains(q)
                    || p.getBloodGroup().toLowerCase(Locale.ROOT).contains(q)) {
                matches.add(p);
            }
        }

        return matches;
    }


    // Billing and reports

    public ArrayList<Bill> billsFor(Patient patient) {
        auth.requireDeskOrOwner(patient);
        ArrayList<Bill> result = new ArrayList<Bill>();
        ArrayList<Bill> all = hospital.getBills();

        for (int i = 0; i < all.size(); i++) {
            Bill bill = all.get(i);
            if (bill.getPatient() == patient) {
                result.add(bill);
            }
        }

        return result;
    }


    public void pay(Bill bill, Payment payment) throws InvalidPaymentException {
        auth.requireDesk();
        if (hospital.findBill(bill.getID()) != bill) {
            throw new IllegalArgumentException("Unknown bill");
        }

        bill.addPayment(payment, auth.user().getID());
    }


    public void discount(Bill bill, double amount) throws InvalidPaymentException {
        auth.requireDesk();
        if (hospital.findBill(bill.getID()) != bill) {
            throw new IllegalArgumentException("Unknown bill");
        }

        bill.applyDiscount(amount, auth.user().getID(), auth.user() instanceof Administrator);
    }


    public String reportText() {
        auth.requireAdministrator();

        return hospital.getName()
                + "\nPatients: " + hospital.getPatients().size()
                + "\nStaff: " + hospital.getStaffMembers().size()
                + "\nDepartments: " + hospital.getDepartments().size()
                + "\nActive admissions: " + activeAdmissions().size()
                + "\nAvailable beds: " + freeBeds()
                + "\nBills: " + hospital.getBills().size() + "\n";
    }


    /*
     * Medical records and prescriptions.
     * Privacy rule: doctors can only view or edit records for patients linked
     * to their non-cancelled visits or admissions; nurses can only access
     * patients currently assigned to them.
     */

    // Doctor's linked patients lookup
    public ArrayList<Patient> patientsFor(Doctor doctor) {
        if (auth.user() != doctor) {
            throw new IllegalStateException("Only your own patients are available");
        }

        ArrayList<Patient> result = new ArrayList<Patient>();
        ArrayList<Appointment> visits = doctor.getAppointments();
        for (int i = 0; i < visits.size(); i++) {
            Appointment visit = visits.get(i);
            if (visit.getStatus() != Appointment.Status.CANCELLED && !result.contains(visit.getPatient())) {
                result.add(visit.getPatient());
            }
        }

        ArrayList<Patient> patients = hospital.getPatients();
        for (int i = 0; i < patients.size(); i++) {
            Patient patient = patients.get(i);
            ArrayList<Admission> stays = patient.getAdmissionHistory();
            for (int j = 0; j < stays.size(); j++) {
                if (stays.get(j).getDoctor() == doctor && !result.contains(patient)) {
                    result.add(patient);
                }
            }
        }

        return result;
    }


    public MedicalRecord recordFor(Patient patient) {
        requireRegistered(patient);
        Person user = auth.user();

        if (user == patient) {
            return patient.getMedicalRecord();
        }

        if (user instanceof Nurse) {
            Nurse nurse = (Nurse) user;
            if (nurse.getAssignedPatients().contains(patient)) {
                return patient.getMedicalRecord();
            }
        }

        if (user instanceof Doctor) {
            Doctor doctor = (Doctor) user;
            if (patientsFor(doctor).contains(patient)) {
                return patient.getMedicalRecord();
            }
        }

        throw new IllegalStateException("You cannot access that patient record");
    }


    public void addEntry(Patient patient, String kind, String value) {
        MedicalRecord record = recordFor(patient);

        if (auth.user() instanceof Nurse && kind.equals("Clinical note")) {
            record.addClinicalNote("[Nursing] " + value);
            return;
        }

        if (!(auth.user() instanceof Doctor)) {
            throw new IllegalStateException("Doctor access required");
        }

        if (kind.equals("Diagnosis")) {
            record.addDiagnosis(value);
        } else if (kind.equals("Allergy")) {
            record.addAllergy(value);
        } else if (kind.equals("Clinical note")) {
            record.addClinicalNote(value);
        } else {
            throw new IllegalArgumentException("Choose an entry type");
        }
    }


    public void prescribe(Patient patient, Prescription prescription) {
        if (auth.user() != prescription.getDoctor() || patient != prescription.getPatient()) {
            throw new IllegalStateException("Prescription does not match this doctor and patient");
        }

        recordFor(patient).addPrescription(prescription);
    }
}
