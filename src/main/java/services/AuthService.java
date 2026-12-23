package services;

import exceptions.HospitalException;
import exceptions.LoginException;
import login.AccountRequest;
import management.Department;
import management.Hospital;
import management.records.Appointment;
import people.Administrator;
import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;
import people.Receptionist;
import people.Staff;
import storage.Checks;

import java.util.ArrayList;

/*
 * Active user session tracker and role permission guard.
 * Keeps track of the currently signed-in Person and provides 3 main
 * permission checks used before sensitive actions:
 * - requireAdministrator(): active Administrator only
 * - requireDesk(): active Administrator or Receptionist
 * - requireDeskOrOwner(patient): desk staff or that exact Patient
 */
public final class AuthService {

    private final Hospital hospital;
    private Person currentUser;


    public AuthService(Hospital hospital) {
        this.hospital = hospital;
    }


    // Sign in and sign out

    public Person signIn(String id, char[] password) throws LoginException {
        signOut();
        currentUser = hospital.login(id, password);

        return currentUser;
    }


    public void signOut() {
        currentUser = null;
    }


    // Active signed-in user check
    public Person user() {
        if (currentUser == null || hospital.findPerson(currentUser.getID()) != currentUser) {
            throw new IllegalStateException("Sign in first");
        }

        if (currentUser instanceof Staff) {
            Staff staff = (Staff) currentUser;
            if (!staff.isActive()) {
                signOut();
                throw new IllegalStateException("Account inactive");
            }
        }

        return currentUser;
    }


    // Permission checks

    public void requireHospital(Hospital expected) {
        if (hospital != expected) {
            throw new IllegalStateException("Wrong hospital");
        }
    }


    public void requireAdministrator() {
        if (!(user() instanceof Administrator)) {
            throw new IllegalStateException("Administrator access required");
        }
    }


    public void requireDesk() {
        Person active = user();
        if (!(active instanceof Administrator) && !(active instanceof Receptionist)) {
            throw new IllegalStateException("Reception access required");
        }
    }


    public void requireRegistrationAccess() {
        if (currentUser != null) {
            requireDesk();
        }
    }


    public void requireDeskOrOwner(Patient patient) {
        if (user() != patient) {
            requireDesk();
        }
    }


    public void checkChange(Appointment visit) {
        requireDeskOrOwner(visit.getPatient());
        if (user() instanceof Patient && !visit.isUpcoming()) {
            throw new IllegalStateException("Only upcoming appointments may be changed");
        }
    }


    // Profile and account actions

    // Contact update with duplicate email check
    public void updateContact(Person target, String phone, String address, String email) {
        if (user() != target) {
            if (target instanceof Patient) {
                requireDesk();
            } else {
                requireAdministrator();
            }
        }

        String checkedPhone = Person.checkedPhone(phone);
        String checkedAddress = Checks.text(address, "Address");
        String checkedEmail = Person.checkedEmail(email);

        if (hospital.isEmailTakenByOther(target, checkedEmail)) {
            throw new IllegalArgumentException("This email is already registered to another account.");
        }

        if (target instanceof Staff && hospital.isStaffPhoneTakenByOther(target, checkedPhone)) {
            throw new IllegalArgumentException("This phone number is already registered to another staff account.");
        }

        target.setPhoneNumber(checkedPhone);
        target.setAddress(checkedAddress);
        target.setEmail(checkedEmail);
    }


    public void register(Person person, char[] password) throws HospitalException {
        hospital.register(this, person, password);
    }


    public void resetOther(String id, char[] proof, char[] replacement) throws LoginException {
        hospital.resetForgottenPassword(this, id, proof, replacement);
    }


    public ArrayList<AccountRequest> pending() {
        return hospital.pendingRequests(this);
    }


    public String request(String role, String name, String phone, String email, String address,
                          String specialty, String registration, char[] password) throws LoginException {
        if (currentUser != null) {
            throw new IllegalStateException("Sign out first");
        }

        return hospital.submitRequest(role, name, phone, email, address, specialty, registration, password);
    }


    public String requestStatus(String id, char[] password) throws LoginException {
        return hospital.requestStatus(id, password);
    }


    public String recoverID(String email, char[] password) throws LoginException {
        return hospital.recoverID(email, password);
    }


    public void reject(String requestID, char[] proof) throws LoginException {
        hospital.review(this, requestID, null, proof);
    }


    // Staff account request approval
    public String approve(String requestID, String departmentID, String shift, String salary,
                          String jobDetail, char[] proof) throws LoginException {
        requireAdministrator();
        AccountRequest request = hospital.pendingRequest(this, requestID);
        String role = request.getRole();
        String name = request.getName();
        Staff staff;

        if (role.equals("Administrator")) {
            staff = new Administrator(hospital.nextID(Administrator.class), name);
        } else {
            Department department = hospital.findDepartment(departmentID);
            if (department == null) {
                throw new IllegalArgumentException("Select an existing department");
            }

            if (role.equals("Doctor")) {
                staff = new Doctor(hospital.nextID(Doctor.class), name, request.getSpecialty(),
                        Checks.parseMoney(jobDetail));
            } else if (role.equals("Nurse")) {
                staff = new Nurse(hospital.nextID(Nurse.class), name, request.getSpecialty(),
                        request.getRegistration());
            } else {
                staff = new Receptionist(hospital.nextID(Receptionist.class), name, jobDetail);
            }

            staff.setDepartment(department);
            staff.setShift(shift);
            staff.updateSalary(Checks.parseMoney(salary));
        }

        staff.setPhoneNumber(request.getPhone());
        staff.setAddress(request.getAddress());
        staff.setEmail(request.getEmail());

        hospital.review(this, requestID, staff, proof);
        return staff.getID();
    }
}
