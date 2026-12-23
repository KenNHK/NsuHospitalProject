package app;

import exceptions.HospitalException;
import login.AccountRequest;
import login.FileSave;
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
import management.records.PrescriptionItem;
import people.Administrator;
import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;
import people.Receptionist;
import people.Staff;
import services.AuthService;
import services.HospitalService;
import storage.Checks;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

/*
 * Text-based console menus for all user roles.
 * Shares the exact same AuthService, HospitalService, and FileSave backend
 * as the JavaFX desktop app so both interfaces read and write identical data.
 */
final class HospitalMenu {
    private final Hospital hospital;
    private final FileSave file;
    private final ConsoleInput input;
    private final HospitalService service;
    private final AuthService auth;

    HospitalMenu(Hospital hospital, FileSave file, ConsoleInput input) {
        this.hospital = hospital;
        this.file = file;
        this.input = input;
        auth = new AuthService(hospital);
        service = new HospitalService(hospital, auth);
    }


    // Pre-login account menu
    static int accountChoice(ConsoleInput input) {
        System.out.println("\n1. Login\n2. Patient/User sign up\n3. Request staff account\n4. Request administrator access"
                + "\n5. Request status\n6. Forgot user ID\n7. Forgot password\n0. Exit");

        return input.number("Choice: ", 0, 7);
    }


    void run() throws IOException {
        System.out.println("\n" + hospital.getName());
        while (true) {
            try {
                int option = accountChoice(input);
                if (option == 0) {
                    return;
                }

                if (option != 1) {
                    if (hospital.needsHospital() && option <= 5) {
                        System.out.println("The first administrator must sign in and add the hospital.");
                    } else {
                        accountMenu(option);
                    }

                    continue;
                }

                String id = input.text("ID: ");
                char[] password = input.password("Password: ");
                Person person;
                try {
                    person = auth.signIn(id, password);
                } finally {
                    Arrays.fill(password, '\0');
                }

                file.appendLog("Signed in: " + person.getID() + " (" + person.getRole() + ")");
                System.out.println("Welcome, " + person.getName());

                try {
                    if (hospital.needsHospital()) {
                        String name = input.line("Add hospital - hospital name (blank to sign out): ");
                        if (name.isEmpty()) {
                            continue;
                        }

                        hospital.addHospital(auth, name);
                        saved("Hospital added: " + hospital.getName());
                    }

                    session(person);
                } finally {
                    file.appendLog("Signed out: " + person.getID());
                    auth.signOut();
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }


    // Signed-in role menu loop
    private void session(Person person) throws IOException {
        while (true) {
            System.out.println("\n" + person.getRole() + " menu");
            if (person instanceof Administrator) {
                System.out.println("1. Hospital administration");
                System.out.println("2. Reception and billing");
            } else if (person instanceof Receptionist) {
                System.out.println("1. Reception and billing");
            } else if (person instanceof Doctor) {
                System.out.println("1. My appointments");
                System.out.println("2. Complete appointment");
                System.out.println("3. My patients and medical records");
                System.out.println("4. Record diagnosis, allergy or note");
                System.out.println("5. Record prescription");
            } else if (person instanceof Nurse) {
                System.out.println("1. Assigned patients");
                System.out.println("2. View assigned patient's record");
                System.out.println("3. Add nursing note");
            } else if (person instanceof Patient) {
                System.out.println("1. Browse doctors");
                System.out.println("2. Book appointment");
                System.out.println("3. My appointments");
                System.out.println("4. Reschedule appointment");
                System.out.println("5. Cancel appointment");
                System.out.println("6. My admissions");
                System.out.println("7. My medical record");
                System.out.println("8. My bills and payments");
                System.out.println("9. Order medicine");
            }

            System.out.println("90. My profile\n91. Update contact details\n92. Change password\n0. Logout");

            try {
                int choice = input.number("Choice: ", 0, 92);
                if (choice == 0) {
                    return;
                }

                if (choice == 90) {
                    showProfile(person);
                } else if (choice == 91) {
                    editContact(person);
                    saved("Profile updated");
                } else if (choice == 92) {
                    changePassword(person);
                } else if (person instanceof Administrator) {
                    if (choice == 1) {
                        adminMenu(person);
                    } else if (choice == 2) {
                        deskMenu(person);
                    } else {
                        invalidChoice();
                    }
                } else if (person instanceof Receptionist) {
                    if (choice == 1) {
                        deskMenu(person);
                    } else {
                        invalidChoice();
                    }
                } else if (person instanceof Doctor) {
                    doctorMenu((Doctor) person, choice);
                } else if (person instanceof Nurse) {
                    nurseMenu((Nurse) person, choice);
                } else if (person instanceof Patient) {
                    patientMenu((Patient) person, choice);
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }


    // Administrator menu (departments, rooms, staff, reports, requests)
    private void adminMenu(Person person) throws IOException {
        while (true) {
            System.out.println("\nHospital administration");
            System.out.println("1. Add department");
            System.out.println("2. Add room");
            System.out.println("3. Register staff");
            System.out.println("4. View staff");
            System.out.println("5. Update staff department, shift or salary");
            System.out.println("6. Change employment status");
            System.out.println("7. Assign department head");
            System.out.println("8. View departments and rooms");
            System.out.println("9. Update room charge, type or maintenance status");
            System.out.println("10. Change doctor's consultation fee");
            System.out.println("11. Reset a user's forgotten password");
            System.out.println("12. Hospital report");
            System.out.println("13. Change my administrator name");
            System.out.println("14. Export summary to text");
            System.out.println("15. Review account requests");
            System.out.println("16. Add custom room type");
            System.out.println("17. View activity log and stats");
            System.out.println("0. Back");
            try {
                int choice = input.number("Choice: ", 0, 17);
                switch (choice) {
                    case 0:
                        return;
                    case 1:
                        addDepartment();
                        break;

                    case 2:
                        addRoom();
                        break;

                    case 3:
                        registerStaff();
                        break;

                    case 4:
                        showStaff();
                        break;

                    case 5:
                        updateStaff();
                        break;

                    case 6:
                        changeStaffStatus();
                        break;

                    case 7:
                        assignHead();
                        break;

                    case 8:
                        showDepartments();
                        break;

                    case 9:
                        updateRoom();
                        break;

                    case 10:
                        changeFee();
                        break;

                    case 11:
                        resetForgottenPassword();
                        break;

                    case 12:
                        report();
                        break;

                    case 13:
                        person.setName(input.text("Administrator name: "));
                        saved("Name updated");
                        break;

                    case 14:
                        try {
                            System.out.println(file.writeReport(service.reportText(), false));
                        } catch (IOException e) {
                            System.out.println("Could not export summary: " + e.getMessage());
                        }

                        break;

                    case 15:
                        reviewRequest();
                        break;

                    case 16:
                        String added = service.addRoomType(input.text("New room type: "));
                        saved("Room type added: " + added);
                        break;

                    case 17:
                        showLogAndStats();
                        break;

                    default:
                        invalidChoice();
                        break;
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }


    private void showLogAndStats() {
        try {
            int[] stats = file.readStats();
            System.out.println("\nStored binary stats (stats.bin): Patients=" + stats[0]
                    + ", Staff=" + stats[1] + ", Departments=" + stats[2] + ", Bills=" + stats[3]);
            System.out.println("\nActivity log (activity.log):");
            System.out.println(file.readLog());
        } catch (IOException e) {
            System.out.println("Could not read log/stats: " + e.getMessage());
        }
    }


    // Front desk menu (patients, appointments, admissions, billing)
    private void deskMenu(Person person) throws IOException {
        while (true) {
            System.out.println("\nReception and billing");
            System.out.println("1. Register patient");
            System.out.println("2. Search or view patient");
            System.out.println("3. View doctors");
            System.out.println("4. Book appointment");
            System.out.println("5. View appointments");
            System.out.println("6. Reschedule appointment");
            System.out.println("7. Cancel appointment");
            System.out.println("8. View rooms");
            System.out.println("9. Admit patient");
            System.out.println("10. View active admissions");
            System.out.println("11. Discharge patient and create bill");
            System.out.println("12. Assign nurse to admitted patient");
            System.out.println("13. Remove nurse assignment");
            System.out.println("14. View patient bills");
            System.out.println("15. Record payment");
            System.out.println("16. Apply bill discount");
            System.out.println("17. Add/remove waiting patient (until exit)");
            System.out.println("18. Show waiting list");
            System.out.println("19. Search patients by blood group");
            System.out.println("0. Back");
            try {
                int choice = input.number("Choice: ", 0, 19);
                switch (choice) {
                    case 0:
                        return;
                    case 1:
                        registerPatient();
                        break;

                    case 2:
                        showProfile(selectPatient());
                        break;

                    case 3:
                        showDoctors();
                        break;

                    case 4:
                        bookAppointment(selectPatient());
                        break;

                    case 5:
                        showAppointments(selectPatient().getAppointments());
                        break;

                    case 6:
                        reschedule(selectPatient());
                        break;

                    case 7:
                        cancelAppointment(selectPatient());
                        break;

                    case 8:
                        showDepartments();
                        break;

                    case 9:
                        admitPatient();
                        break;

                    case 10:
                        showAdmissions(service.activeAdmissions());
                        break;

                    case 11:
                        dischargePatient();
                        break;

                    case 12:
                        assignNurse();
                        break;

                    case 13:
                        removeNurseAssignment();
                        break;

                    case 14:
                        showBills(selectPatient());
                        break;

                    case 15:
                        recordPayment();
                        break;

                    case 16:
                        applyDiscount();
                        break;

                    case 17:
                        service.toggleWaiting(selectPatient());
                        System.out.println(service.waitingList());
                        break;

                    case 18:
                        System.out.println(service.waitingList());
                        break;

                    case 19:
                        searchByBloodGroup();
                        break;

                    default:
                        invalidChoice();
                        break;
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }


    private void searchByBloodGroup() {
        String bg = input.text("Blood group (e.g., A+, O-, AB+): ");
        ArrayList<Patient> matches = service.searchPatients("", bg);
        if (matches.isEmpty()) {
            System.out.println("No patients found with blood group " + bg);
        } else {
            printList(matches, p -> patientLabel(p) + " | " + p.getBloodGroup() + " | " + p.getPhoneNumber());
        }
    }


    // Doctor menu (appointments, medical records, prescriptions)
    private void doctorMenu(Doctor doctor, int choice) throws HospitalException, IOException {
        switch (choice) {
            case 1:
                showAppointments(doctor.getAppointments());
                break;

            case 2:
                Appointment visit = choose("Open appointments", scheduled(doctor.getAppointments()),
                        a -> appointmentLabel(a));
                Bill bill = service.completeAppointment(visit);
                saved("Visit completed. Consultation bill created");
                showBill(bill);
                break;

            case 3:
                showRecord(selectDoctorPatient(doctor));
                break;

            case 4:
                Patient patient = selectDoctorPatient(doctor);
                int type = input.number("1. Diagnosis  2. Allergy  3. Clinical note: ", 1, 3);
                String entry = authorEntry(doctor, input.text("Record entry: "));
                String kind = "Clinical note";
                if (type == 1) {
                    kind = "Diagnosis";
                } else if (type == 2) {
                    kind = "Allergy";
                }

                service.addEntry(patient, kind, entry);
                saved("Medical record updated");
                break;

            case 5:
                recordPrescription(doctor);
                break;

            default:
                invalidChoice();
                break;
        }
    }


    // Nurse menu (assigned patients and nursing notes)
    private void nurseMenu(Nurse nurse, int choice) throws IOException {
        switch (choice) {
            case 1:
                printList(nurse.getAssignedPatients(), p -> patientLabel(p));
                break;

            case 2:
                showRecord(choose("Assigned patients", nurse.getAssignedPatients(), p -> patientLabel(p)));
                break;

            case 3:
                Patient patient = choose("Assigned patients", nurse.getAssignedPatients(), p -> patientLabel(p));
                service.addEntry(patient, "Clinical note", authorEntry(nurse, input.text("Nursing note: ")));
                saved("Nursing note recorded");
                break;

            default:
                invalidChoice();
                break;
        }
    }


    // Patient/User menu (doctors, appointments, records, bills, medicine orders)
    private void patientMenu(Patient patient, int choice) throws HospitalException, IOException {
        switch (choice) {
            case 1:
                showDoctors();
                break;

            case 2:
                bookAppointment(patient);
                break;

            case 3:
                showAppointments(patient.getAppointments());
                break;

            case 4:
                Appointment toMove = choose("Upcoming appointments", upcoming(patient.getAppointments()),
                        a -> appointmentLabel(a));
                service.reschedule(toMove, input.dateTime());
                saved("Appointment rescheduled");
                break;

            case 5:
                Appointment toCancel = choose("Upcoming appointments", upcoming(patient.getAppointments()),
                        a -> appointmentLabel(a));
                service.cancel(toCancel);
                saved("Appointment cancelled");
                break;

            case 6:
                showAdmissions(patient.getAdmissionHistory());
                break;

            case 7:
                showRecord(patient);
                break;

            case 8:
                showBills(patient);
                break;

            case 9:
                orderMedicine(patient);
                break;

            default:
                invalidChoice();
                break;
        }
    }


    // Patient medicine order flow
    private void orderMedicine(Patient patient) throws HospitalException, IOException {
        ArrayList<HospitalService.MedicineItem> catalog = service.availableMedicines();
        HospitalService.MedicineItem item = choose("Medicines", catalog,
                m -> m.getName() + " | BDT " + Checks.formatMoney(m.getPrice()));
        int qty = input.number("Quantity (1-100): ", 1, 100);
        Bill bill = service.orderMedicine(patient, item.getName(), qty, item.getPrice());
        saved("Ordered " + qty + " x " + item.getName());
        showBill(bill);
    }


    private ArrayList<Appointment> upcoming(ArrayList<Appointment> all) {
        ArrayList<Appointment> list = new ArrayList<Appointment>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isUpcoming()) {
                list.add(all.get(i));
            }
        }

        return list;
    }


    private void addDepartment() throws HospitalException, IOException {
        String id = hospital.nextDepartmentID();
        String name = input.text("Department name: ");
        Department department = new Department(id, name);
        hospital.addDepartment(department);
        saved("Department added with ID " + id);
    }


    private void addRoom() throws IOException {
        if (hospital.getDepartments().isEmpty()) {
            throw new IllegalStateException("Add a department first");
        }

        Department department = selectDepartment();
        String suggestedId = hospital.nextRoomID();
        String idInput = input.line("Room ID (blank for " + suggestedId + "): ");
        String id = idInput.isEmpty() ? suggestedId : idInput;
        ArrayList<Department> allDepartments = hospital.getDepartments();
        for (int i = 0; i < allDepartments.size(); i++) {
            if (allDepartments.get(i).findRoom(id) != null) {
                throw new IllegalArgumentException("Room ID already exists");
            }
        }

        String number = input.text("Room number: ");
        int beds = input.number("Number of beds: ", 1, 1000);
        double rate = input.money("Daily room rate (BDT): ");
        String type = choose("Room types", hospital.getRoomTypes(), t -> t);
        Room room = new Room(id, number, beds, rate);
        room.setType(type);
        department.addRoom(room);
        saved("Room added (" + id + ")");
    }


    private void registerStaff() throws HospitalException, IOException {
        if (hospital.getDepartments().isEmpty()) {
            throw new IllegalStateException("Add a department first");
        }

        int role = input.number("1. Doctor  2. Nurse  3. Receptionist: ", 1, 3);
        String name = input.text("Name: ");
        Staff staff;
        if (role == 1) {
            staff = new Doctor(hospital.nextID(Doctor.class), name, input.text("Specialization: "),
                    input.money("Consultation fee (BDT): "));
        } else if (role == 2) {
            staff = new Nurse(hospital.nextID(Nurse.class), name, input.text("Qualification: "),
                    input.text("Registration number: "));
        } else {
            staff = new Receptionist(hospital.nextID(Receptionist.class), name, input.text("Desk number: "));
        }

        staff.setDepartment(selectDepartment());
        staff.setShift(input.text("Shift: "));
        staff.updateSalary(input.money("Salary (BDT): "));
        staff.setPhoneNumber(Person.checkedPhone(input.text("Phone: ")));
        staff.setAddress(input.text("Address: "));
        staff.setEmail(Person.checkedEmail(input.text("Email: ")));
        register(staff);
    }


    private void registerPatient() throws HospitalException, IOException {
        Patient patient = new Patient(hospital.nextID(Patient.class), input.text("Name: "),
                input.text("Emergency contact: "));
        patient.setDateOfBirth(input.date("Date of birth (yyyy-MM-dd): "));
        patient.setBloodGroup(input.text("Blood group (A+, A-, B+, B-, AB+, AB-, O+, O-, Unknown): "));
        patient.setPhoneNumber(Person.checkedPhone(input.text("Phone: ")));
        patient.setAddress(input.text("Address: "));
        patient.setEmail(Person.checkedEmail(input.text("Email: ")));
        register(patient);
    }


    private void register(Person person) throws HospitalException, IOException {
        char[] password = input.newPassword();
        try {
            auth.register(person, password);
        } finally {
            Arrays.fill(password, '\0');
        }

        String idTitle = person instanceof Patient ? "Patient/User ID: " : "User ID: ";
        saved("Registered successfully. " + idTitle + person.getID());
    }


    private void changePassword(Person person) throws HospitalException, IOException {
        char[] current = input.password("Current password: ");
        try {
            char[] replacement = input.newPassword();
            try {
                hospital.resetPassword(person.getID(), current, replacement);
            } finally {
                Arrays.fill(replacement, '\0');
            }
        } finally {
            Arrays.fill(current, '\0');
        }

        saved("Password changed");
    }


    private void resetForgottenPassword() throws HospitalException, IOException {
        String id = input.text("Account ID: ");
        Person target = hospital.findPerson(id);
        if (target == auth.user()) {
            throw new IllegalArgumentException("Use Change password for your own account");
        }

        if (target == null) {
            throw new IllegalArgumentException("Account not found");
        }

        char[] replacement = input.newPassword();
        try {
            if (input.number("Verified identity in person? 1 Yes, 0 Cancel: ", 0, 1) == 0) {
                return;
            }

            char[] proof = input.password("Your administrator password: ");
            try {
                auth.resetOther(id, proof, replacement);
            } finally {
                Arrays.fill(proof, '\0');
            }
        } finally {
            Arrays.fill(replacement, '\0');
        }

        saved("Password reset for " + target.getID());
    }


    private void showStaff() {
        printList(hospital.getStaffMembers(), s -> s + " | " + s.getStatus()
                + " | " + departmentName(s) + " | BDT " + Checks.formatMoney(s.getSalary()) + " | " + s.getShift());
    }


    private void updateStaff() throws IOException {
        Staff staff = selectStaff();
        Department department = selectDepartment();
        String shift = input.text("Shift: ");
        double salary = input.money("Salary (BDT): ");
        staff.setDepartment(department);
        staff.setShift(shift);
        staff.updateSalary(salary);
        saved("Staff details updated");
    }


    private void changeStaffStatus() throws IOException {
        ArrayList<Staff> choices = new ArrayList<Staff>();
        ArrayList<Staff> all = hospital.getStaffMembers();
        for (int i = 0; i < all.size(); i++) {
            Staff member = all.get(i);
            if (member != auth.user() && !member.getID().equals("40001")) {
                choices.add(member);
            }
        }

        Staff staff = choose("Staff", choices, s -> s.toString());
        service.changeStaffStatus(staff, input.chooseEnum("Employment status", EmploymentStatus.values()));
        saved("Employment status changed");
    }


    private void assignHead() throws IOException {
        Department department = selectDepartment();
        ArrayList<Doctor> candidates = new ArrayList<Doctor>();
        ArrayList<Doctor> docs = hospital.getDoctors();
        for (int i = 0; i < docs.size(); i++) {
            Doctor d = docs.get(i);
            if (d.isActive() && d.getDepartment() == department) {
                candidates.add(d);
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("No active doctors in this department");
        }

        Doctor doctor = choose("Department doctors", candidates, d -> doctorLabel(d));
        department.assignHead(doctor);
        saved("Department head assigned");
    }


    private void updateRoom() throws IOException {
        Room room = selectRoom(false);
        int option = input.number("1. Daily charge  2. Maintenance status  3. Room type: ", 1, 3);
        if (option == 1) {
            room.setDailyCharge(input.money("New daily rate (BDT): "));
        } else if (option == 2) {
            room.setUnderMaintenance(input.number("1. Under maintenance  2. Available: ", 1, 2) == 1);
        } else {
            room.setType(choose("Room types", hospital.getRoomTypes(), t -> t));
        }

        saved("Room updated");
    }


    private void changeFee() throws IOException {
        Doctor doctor = choose("Doctors", hospital.getDoctors(), d -> doctorLabel(d));
        doctor.setConsultationFee(input.money("New consultation fee (BDT): "));
        saved("Fee updated");
    }


    private void showDepartments() {
        ArrayList<Department> departments = hospital.getDepartments();
        if (departments.isEmpty()) {
            System.out.println("No departments");
            return;
        }

        for (int i = 0; i < departments.size(); i++) {
            Department department = departments.get(i);
            Doctor head = department.getHead();
            String headName = head == null ? "Unassigned" : head.getName();
            System.out.println(department.getID() + " | " + department.getName() + " | Head: " + headName);
            printList(department.getRooms(), r -> roomLabel(r));
        }
    }


    private void showDoctors() {
        printList(service.activeDoctors(), d -> doctorLabel(d));
    }


    private void bookAppointment(Patient patient) throws HospitalException, IOException {
        Doctor doctor = choose("Available doctors", service.activeDoctors(), d -> doctorLabel(d));
        LocalDateTime time = input.dateTime();
        int minutes = input.number("Duration in minutes: ", 5, 240);
        Appointment appointment = service.bookAppointment(patient, doctor, time, minutes, input.text("Reason: "));
        saved("Appointment booked");
        System.out.println(appointmentLabel(appointment));
    }


    private ArrayList<Appointment> scheduled(ArrayList<Appointment> appointments) {
        ArrayList<Appointment> list = new ArrayList<Appointment>();
        for (int i = 0; i < appointments.size(); i++) {
            if (appointments.get(i).getStatus() == Appointment.Status.SCHEDULED) {
                list.add(appointments.get(i));
            }
        }

        return list;
    }


    private void reschedule(Patient patient) throws HospitalException, IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()),
                a -> appointmentLabel(a));
        service.reschedule(appointment, input.dateTime());
        saved("Appointment rescheduled");
    }


    private void cancelAppointment(Patient patient) throws IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()),
                a -> appointmentLabel(a));
        service.cancel(appointment);
        saved("Appointment cancelled");
    }


    private void showAppointments(ArrayList<Appointment> appointments) {
        printList(appointments, a -> appointmentLabel(a));
    }


    private void admitPatient() throws HospitalException, IOException {
        Patient patient = selectPatient();
        Doctor doctor = choose("Active doctors", service.activeDoctors(), d -> doctorLabel(d));
        Room room = selectRoom(true);
        Admission admission = service.admitPatient(patient, doctor, room);
        saved("Patient admitted");
        System.out.println(admissionLabel(admission));
    }


    private void showAdmissions(ArrayList<Admission> admissions) {
        printList(admissions, a -> admissionLabel(a));
    }


    private void dischargePatient() throws HospitalException, IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions(), a -> admissionLabel(a));
        Bill bill = service.dischargeAndBill(stay, input.money("Other charges (BDT): "));
        saved("Patient discharged and bill created");
        showBill(bill);
    }


    private void assignNurse() throws IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions(), a -> admissionLabel(a));
        Nurse nurse = choose("Available nurses", service.activeNurses(),
                n -> n + " | Assigned patients: " + n.getPatientCount());
        service.assignNurse(nurse, stay.getPatient());
        saved("Nurse assigned");
    }


    private void removeNurseAssignment() throws IOException {
        Nurse nurse = choose("Nurses", hospital.getNurses(), n -> n.toString());
        Patient patient = choose("Assigned patients", nurse.getAssignedPatients(), p -> patientLabel(p));
        service.removeAssignment(nurse, patient);
        saved("Assignment removed");
    }


    private ArrayList<Bill> billsFor(Patient patient) {
        return service.billsFor(patient);
    }


    private void showBills(Patient patient) {
        ArrayList<Bill> bills = billsFor(patient);
        if (bills.isEmpty()) {
            System.out.println("No bills");
        } else {
            for (int i = 0; i < bills.size(); i++) {
                showBill(bills.get(i));
            }
        }
    }


    private void showBill(Bill bill) {
        System.out.println("\n" + bill.getID() + " | " + bill.getPatient().getName() + " | " + bill.statusLabel());
        System.out.println("Consultation: BDT " + Checks.formatMoney(bill.getConsultationCharge()));
        System.out.println("Room: BDT " + Checks.formatMoney(bill.getRoomCharge()));
        System.out.println("Other charges: BDT " + Checks.formatMoney(bill.getOtherCharges()));
        System.out.println("Discount: BDT " + Checks.formatMoney(bill.getDiscount()));
        System.out.println("Total: BDT " + Checks.formatMoney(bill.calculateTotal())
                + " | Paid: BDT " + Checks.formatMoney(bill.calculatePaidAmount())
                + " | Due: BDT " + Checks.formatMoney(bill.calculateDueAmount()));
        ArrayList<Payment> payments = bill.getPayments();
        for (int i = 0; i < payments.size(); i++) {
            Payment payment = payments.get(i);
            System.out.println("Payment " + payment.getPaymentDate() + " | " + payment.getReceiptSummary());
        }
    }


    private Bill chooseBill() {
        return choose("Patient bills", billsFor(selectPatient()),
                b -> b.getID() + " | " + b.statusLabel() + " | Due BDT " + Checks.formatMoney(b.calculateDueAmount()));
    }


    private void recordPayment() throws HospitalException, IOException {
        Bill bill = chooseBill();
        if (bill.isFullyPaid()) {
            throw new IllegalStateException("This bill is already paid");
        }

        double amount = input.money("Received amount (BDT): ");
        Payment.Method method = input.chooseEnum("Payment methods", Payment.Method.values());
        Payment payment = new Payment(UUID.randomUUID().toString(), bill.getID(), amount, method);
        service.pay(bill, payment);
        saved("Payment recorded");
        System.out.print(bill.changeHistory());
        System.out.println(payment.getReceiptSummary());
        showBill(bill);
    }


    private void applyDiscount() throws HospitalException, IOException {
        Bill bill = chooseBill();
        if (bill.isFullyPaid() && !bill.getPayments().isEmpty()) {
            throw new IllegalStateException("Paid bills cannot be changed");
        }

        service.discount(bill, input.money("New total discount (BDT): "));
        saved("Discount updated");
        System.out.print(bill.changeHistory());
        showBill(bill);
    }


    private void showRecord(Patient patient) {
        MedicalRecord record = service.recordFor(patient);
        System.out.println("\nMedical record - " + patientLabel(patient));
        System.out.println("Last updated: " + record.getLastUpdated());
        System.out.println("Allergies");
        printList(record.getAllergies(), s -> s);
        System.out.println("Diagnoses");
        printList(record.getDiagnoses(), s -> s);
        System.out.println("Clinical notes");
        printList(record.getClinicalNotes(), s -> s);
        System.out.println("Prescriptions");
        ArrayList<Prescription> rxs = record.getPrescriptions();
        if (rxs.isEmpty()) {
            System.out.println("No prescriptions");
        }

        for (int i = 0; i < rxs.size(); i++) {
            Prescription rx = rxs.get(i);
            System.out.println(rx.getCreatedAt() + " | " + rx.getDoctor().getName() + " | " + rx.getInstructions());
            ArrayList<PrescriptionItem> items = rx.getItems();
            for (int j = 0; j < items.size(); j++) {
                PrescriptionItem item = items.get(j);
                System.out.println(item.getMedicineName() + " | " + item.getDosage()
                        + " | " + item.getFrequency() + " | " + item.getDurationDays() + " days | "
                        + item.getInstructions());
            }
        }
    }


    private void recordPrescription(Doctor doctor) throws IOException {
        Patient patient = selectDoctorPatient(doctor);
        System.out.println("Recorded allergies: " + service.recordFor(patient).getAllergies());
        Prescription rx = new Prescription(UUID.randomUUID().toString(), patient, doctor,
                input.text("Record instructions: "));
        int count = input.number("Number of items: ", 1, 50);
        for (int i = 1; i <= count; i++) {
            rx.addItem(new PrescriptionItem(String.valueOf(i), input.text("Item name: "),
                    input.text("Recorded dosage: "), input.text("Recorded frequency: "),
                    input.number("Recorded duration in days: ", 1, 3650), input.text("Item instructions: ")));
        }

        service.prescribe(patient, rx);
        saved("Prescription record saved");
    }


    private Patient selectDoctorPatient(Doctor doctor) {
        return choose("Patients linked to your visits", service.patientsFor(doctor), p -> patientLabel(p));
    }


    private void editContact(Person person) {
        String phone = input.text("Phone: ");
        String address = input.text("Address: ");
        String email = input.text("Email: ");
        String emergency = null;
        if (person instanceof Patient) {
            emergency = input.text("Emergency contact: ");
        }

        auth.updateContact(person, phone, address, email);
        if (person instanceof Patient) {
            ((Patient) person).updateEmergencyContact(emergency);
        }
    }


    private void showProfile(Person person) {
        String phoneText = person.getPhoneNumber().isBlank() ? "Not provided" : person.getPhoneNumber();
        String emailText = person.getEmail().isBlank() ? "Not provided" : person.getEmail();
        String addressText = person.getAddress().isBlank() ? "Not provided" : person.getAddress();

        System.out.println(person);
        System.out.println("Phone: " + phoneText + " | Email: " + emailText);
        System.out.println("Address: " + addressText);
        if (person instanceof Patient) {
            Patient patient = (Patient) person;
            System.out.println("Age: " + patient.getAge() + " | Blood group: " + patient.getBloodGroup()
                    + " | Emergency contact: " + patient.getEmergencyContact());
            System.out.println("Registered: " + patient.getRegistrationDate() + " | Admitted: " + patient.isAdmitted());
        }

        if (person instanceof Staff && !(person instanceof Administrator)) {
            Staff staff = (Staff) person;
            System.out.println("Department: " + departmentName(staff) + " | Shift: " + staff.getShift()
                    + " | Status: " + staff.getStatus() + " | Salary: BDT " + Checks.formatMoney(staff.getSalary()));
        }
    }


    private void report() {
        System.out.println("Patients: " + hospital.getPatients().size());
        System.out.println("Staff: " + hospital.getStaffMembers().size());
        System.out.println("Departments: " + hospital.getDepartments().size());
        System.out.println("Active admissions: " + service.activeAdmissions().size());
        double received = 0.0;
        double due = 0.0;
        ArrayList<Bill> bills = hospital.getBills();
        for (int i = 0; i < bills.size(); i++) {
            Bill bill = bills.get(i);
            received += bill.calculatePaidAmount();
            due += bill.calculateDueAmount();
        }

        System.out.println("Bills: " + bills.size());
        System.out.println("Payments recorded: BDT " + Checks.formatMoney(received)
                + " | Outstanding: BDT " + Checks.formatMoney(due));
    }


    private Patient selectPatient() {
        String query = input.line("Search by ID, name, phone or blood group (blank for all): ");
        ArrayList<Patient> matches = service.searchPatients(query, "All");

        return choose("Patients", matches, p -> patientLabel(p) + " | " + p.getBloodGroup());
    }


    private Staff selectStaff() {
        ArrayList<Staff> list = new ArrayList<Staff>();
        ArrayList<Staff> all = hospital.getStaffMembers();
        for (int i = 0; i < all.size(); i++) {
            if (!(all.get(i) instanceof Administrator)) {
                list.add(all.get(i));
            }
        }

        return choose("Staff", list, s -> s.toString());
    }


    private Department selectDepartment() {
        return choose("Departments", hospital.getDepartments(), d -> d.getID() + " | " + d.getName());
    }


    private Room selectRoom(boolean availableOnly) {
        Department department = selectDepartment();
        ArrayList<Room> rooms = availableOnly ? department.getAvailableRooms() : department.getRooms();

        return choose("Rooms", rooms, r -> roomLabel(r));
    }


    private String departmentName(Staff staff) {
        if (staff.getDepartment() == null) {
            return "Unassigned";
        }

        return staff.getDepartment().getName();
    }


    private String patientLabel(Patient patient) {
        String label = patient.getID() + " | " + patient.getName();
        if (patient.isAdmitted()) {
            label += " | Admitted";
        }

        return label;
    }


    private String doctorLabel(Doctor doctor) {
        return doctor.getID() + " | " + doctor.getName() + " | " + doctor.getSpecialization()
                + " | " + departmentName(doctor) + " | BDT " + Checks.formatMoney(doctor.getConsultationFee());
    }


    private String roomLabel(Room room) {
        String label = room.getID() + " | " + room.getRoomNumber() + " | " + room.getType() + " | "
                + room.getAvailableBeds() + "/" + room.getCapacity()
                + " beds | BDT " + Checks.formatMoney(room.getDailyCharge());
        if (room.isUnderMaintenance()) {
            label += " | Maintenance";
        }

        return label;
    }


    private String appointmentLabel(Appointment visit) {
        return visit.getStart() + " | " + visit.getPatient().getName() + " | " + visit.getDoctor().getName()
                + " | " + visit.getDurationMinutes() + " min | " + visit.getStatus() + " | " + visit.getReason();
    }


    private String admissionLabel(Admission admission) {
        String out = admission.isActive() ? "ADMITTED" : "Out: " + admission.getDischargeDate();

        return admission.getPatient().getName() + " | Room " + admission.getRoom().getRoomNumber() + " | "
                + admission.getDoctor().getName() + " | In: " + admission.getAdmissionDate() + " | " + out;
    }


    private String authorEntry(Person author, String entry) {
        return LocalDateTime.now().withNano(0) + " | " + author.getName() + " (" + author.getID() + ") | " + entry;
    }


    private <T> T choose(String title, List<T> items, Function<T, String> label) {
        return input.choose(title, items, label);
    }


    private <T> void printList(List<T> items, Function<T, String> label) {
        if (items.isEmpty()) {
            System.out.println("No entries");
        } else {
            for (int i = 0; i < items.size(); i++) {
                System.out.println(label.apply(items.get(i)));
            }
        }
    }


    private void saved(String message) throws IOException {
        file.save(hospital);
        file.appendLog(message);
        System.out.println(message);
    }


    private void error(Exception e) {
        if (e instanceof NumberFormatException) {
            System.out.println("Error: Enter a valid whole number.");
        } else if (e instanceof DateTimeException) {
            System.out.println("Error: Use a real date (yyyy-MM-dd) and, for visits, a time (HH:mm).");
        } else if (e.getMessage() == null) {
            System.out.println("Error: " + e.getClass().getSimpleName());
        } else {
            System.out.println("Error: " + e.getMessage());
        }
    }


    private void invalidChoice() {
        throw new IllegalArgumentException("Choose an option shown in the menu");
    }


    private void accountMenu(int option) throws HospitalException, IOException {
        if (option == 2) {
            registerPatient();
        } else if (option == 3 || option == 4) {
            String role = "Administrator";
            if (option == 3) {
                int choice = input.number("1 Doctor, 2 Nurse, 3 Receptionist, 0 Back: ", 0, 3);
                if (choice == 0) {
                    return;
                }

                if (choice == 1) {
                    role = "Doctor";
                } else if (choice == 2) {
                    role = "Nurse";
                } else {
                    role = "Receptionist";
                }
            }

            String name = input.text("Full name: ");
            String phone = input.text("Phone: ");
            String email = input.text("Email: ");
            String address = input.text("Address: ");
            String detail = "";
            String number = "";
            if (role.equals("Doctor")) {
                detail = input.text("Specialization: ");
            }

            if (role.equals("Nurse")) {
                detail = input.text("Qualification: ");
                number = input.text("Registration number: ");
            }

            char[] pass = input.newPassword();
            String request;
            try {
                request = auth.request(role, name, phone, email, address, detail, number, pass);
            } finally {
                Arrays.fill(pass, '\0');
            }

            saved("Pending review. Keep your request ID: " + request);
        } else if (option == 5) {
            char[] pass = input.password("Password: ");
            try {
                System.out.println(auth.requestStatus(input.text("Request ID: "), pass));
            } finally {
                Arrays.fill(pass, '\0');
            }
        } else if (option == 6) {
            char[] pass = input.password("Password: ");
            try {
                System.out.println("Your ID: " + auth.recoverID(input.text("Unique registered email: "), pass));
            } finally {
                Arrays.fill(pass, '\0');
            }
        } else {
            System.out.println("Ask another administrator to verify your identity in person and reset your password. "
                    + "A sole administrator without another authorized reviewer cannot reset it.");
        }
    }


    private void reviewRequest() throws HospitalException, IOException {
        ArrayList<AccountRequest> pending = auth.pending();
        for (int i = 0; i < pending.size(); i++) {
            System.out.println(pending.get(i).summary());
        }

        if (pending.isEmpty()) {
            System.out.println("No pending requests");
            return;
        }

        String id = input.text("Request ID: ");
        AccountRequest request = hospital.pendingRequest(auth, id);
        int choice = input.number("1 Approve after identity check, 2 Reject, 0 Back: ", 0, 2);
        if (choice == 0) {
            return;
        }

        if (choice == 2) {
            char[] proof = input.password("Your administrator password: ");
            try {
                auth.reject(id, proof);
            } finally {
                Arrays.fill(proof, '\0');
            }

            saved("Request rejected");
            return;
        }

        String department = "";
        String shift = "";
        String salary = "";
        String detail = "";
        if (!request.getRole().equals("Administrator")) {
            department = selectDepartment().getID();
            shift = input.text("Shift: ");
            salary = input.text("Salary: ");
            if (request.getRole().equals("Doctor")) {
                detail = input.text("Fee: ");
            }

            if (request.getRole().equals("Receptionist")) {
                detail = input.text("Desk: ");
            }
        }

        char[] proof = input.password("Your administrator password: ");
        String account;
        try {
            account = auth.approve(id, department, shift, salary, detail, proof);
        } finally {
            Arrays.fill(proof, '\0');
        }

        saved("Approved. Login ID: " + account);
    }
}
