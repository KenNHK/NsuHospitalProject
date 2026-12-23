package management;

import exceptions.DuplicateIdException;
import exceptions.HospitalException;
import exceptions.LoginException;
import interfaces.ID;
import login.AccountRequest;
import login.AccountStore;
import management.billings.Bill;
import people.Administrator;
import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;
import people.Receptionist;
import people.Staff;
import services.AuthService;
import storage.RecordList;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Locale;

import static storage.Checks.text;

public class Hospital implements ID, Serializable {

    private static final long serialVersionUID = 1L;

    // Basic hospital details
    private final String id;
    private String name;

    // Main entity lists (generic RecordList)
    private final RecordList<Person> people = new RecordList<Person>();
    private final RecordList<Department> departments = new RecordList<Department>();
    private final RecordList<Bill> bills = new RecordList<Bill>();

    // Login store and custom room types
    private final AccountStore accounts = new AccountStore();
    private ArrayList<String[]> requests = new ArrayList<String[]>();
    private ArrayList<String> roomTypes = new ArrayList<String>();


    // Constructors

    public Hospital(String id) {
        this.id = text(id, "id");
        initDefaultRoomTypes();
    }


    public Hospital(String id, String name) {
        this(id);
        this.name = text(name, "name");
    }


    // Room types

    private void initDefaultRoomTypes() {
        roomTypes = new ArrayList<String>();
        roomTypes.add("GENERAL");
        roomTypes.add("CABIN");
        roomTypes.add("ICU");
        roomTypes.add("VIP");
    }


    private ArrayList<String> roomTypeList() {
        if (roomTypes == null || roomTypes.isEmpty()) {
            initDefaultRoomTypes();
        }

        return roomTypes;
    }


    public ArrayList<String> getRoomTypes() {
        return new ArrayList<String>(roomTypeList());
    }


    // Custom room type addition
    public String addRoomType(String value) {
        String normalized = text(value, "Room type").toUpperCase(Locale.ROOT);
        ArrayList<String> list = roomTypeList();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equalsIgnoreCase(normalized)) {
                throw new IllegalArgumentException("Room type already exists");
            }
        }

        list.add(normalized);
        return normalized;
    }


    // Hospital setup and info

    @Override
    public String getID() {
        return id;
    }


    public String getName() {
        if (needsHospital()) {
            return "Hospital";
        }

        return name;
    }


    public boolean needsHospital() {
        return name == null;
    }


    // Hospital name setup
    public void addHospital(AuthService auth, String hospitalName) {
        auth.requireHospital(this);
        auth.requireAdministrator();

        if (!needsHospital()) {
            throw new IllegalStateException("A hospital already exists");
        }

        name = text(hospitalName, "Hospital name");
    }


    /*
     * Automatic ID generators.
     * Patient/User IDs start at 50000 and count upward (50000, 50001, ...).
     * Staff IDs use a role prefix digit:
     * 1 = Doctor (10001+), 2 = Nurse (20001+),
     * 3 = Receptionist (30001+), 4 = Administrator (40001+).
     * Departments use D-01, D-02, ... and rooms use RM-01, RM-02, ...
     */
    public String nextID(Class<? extends Person> role) {
        // Patient/User ID sequence (50000+)
        if (role == Patient.class) {
            for (int i = 50000; i < 100000; i++) {
                String candidate = String.valueOf(i);
                if (!people.containsId(candidate)) {
                    return candidate;
                }
            }

            throw new IllegalStateException("Patient/User ID range exhausted");
        }

        // Role-based staff ID sequence
        int prefix;
        if (role == Doctor.class) {
            prefix = 1;
        } else if (role == Nurse.class) {
            prefix = 2;
        } else if (role == Receptionist.class) {
            prefix = 3;
        } else if (role == Administrator.class) {
            prefix = 4;
        } else {
            throw new IllegalArgumentException("Unknown role");
        }

        for (int i = 1; i < 10000; i++) {
            String candidate = String.valueOf(prefix * 10000 + i);
            if (!people.containsId(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("ID range exhausted");
    }


    // Department ID generator (D-01, D-02, ...)
    public String nextDepartmentID() {
        for (int i = 1; i < 10000; i++) {
            String candidate = i < 10 ? "D-0" + i : "D-" + i;
            if (!departments.containsIdIgnoreCase(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Department ID range exhausted");
    }


    // Room ID generator (RM-01, RM-02, ...)
    public String nextRoomID() {
        for (int i = 1; i < 10000; i++) {
            String candidate = i < 10 ? "RM-0" + i : "RM-" + i;
            boolean used = false;
            ArrayList<Department> allDepartments = departments.getAll();

            for (int j = 0; j < allDepartments.size(); j++) {
                if (allDepartments.get(j).findRoom(candidate) != null) {
                    used = true;
                    break;
                }
            }

            if (!used) {
                return candidate;
            }
        }

        throw new IllegalStateException("Room ID range exhausted");
    }


    // Duplicate email lookup across all registered accounts and pending requests
    public boolean isEmailTakenByOther(Person self, String email) {
        return isEmailTaken(self, null, email);
    }


    private boolean isEmailTaken(Person ignorePerson, String ignoreRequestId, String email) {
        if (email == null || email.isBlank()) {
            return false;
        }

        String trimmed = email.strip();
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            Person p = all.get(i);
            if (p != ignorePerson && p.getEmail().equalsIgnoreCase(trimmed)) {
                return true;
            }
        }

        ArrayList<String[]> rows = requestRows();
        for (int i = 0; i < rows.size(); i++) {
            AccountRequest req = new AccountRequest(rows.get(i));
            if (req.isPending()) {
                boolean sameReq = ignoreRequestId != null && req.getRequestID().equalsIgnoreCase(ignoreRequestId);
                if (!sameReq && req.getEmail().equalsIgnoreCase(trimmed)) {
                    return true;
                }
            }
        }

        return false;
    }


    // Duplicate phone lookup across staff members and pending staff requests
    public boolean isStaffPhoneTakenByOther(Person self, String phone) {
        if (phone == null || phone.isBlank()) {
            return false;
        }

        String trimmed = phone.strip();
        ArrayList<Staff> staff = getStaffMembers();

        for (int i = 0; i < staff.size(); i++) {
            Staff member = staff.get(i);
            if (member != self && member.getPhoneNumber().equals(trimmed)) {
                return true;
            }
        }

        ArrayList<String[]> rows = requestRows();
        for (int i = 0; i < rows.size(); i++) {
            AccountRequest req = new AccountRequest(rows.get(i));
            if (req.isPending() && req.getPhone().equals(trimmed)) {
                return true;
            }
        }

        return false;
    }


    // Registration and account creation

    // Initial owner administrator setup (ID 40001)
    public void initialize(Administrator first, char[] password) throws HospitalException {
        if (!people.isEmpty() || !first.getID().equals("40001")) {
            throw new IllegalStateException("Setup has already finished");
        }

        store(first, password);
    }


    // Patient/User and staff registration
    public void register(AuthService auth, Person person, char[] password) throws HospitalException {
        auth.requireHospital(this);

        if (people.isEmpty() || needsHospital()) {
            throw new IllegalStateException("Complete hospital setup first");
        }

        if (person instanceof Patient) {
            auth.requireRegistrationAccess();
            Patient candidate = (Patient) person;

            if (candidate.getDateOfBirth() == null || candidate.getPhoneNumber().isEmpty()
                    || candidate.getAddress().isEmpty() || candidate.getEmail().isEmpty()) {
                throw new IllegalArgumentException("Complete the patient details");
            }

            if (!candidate.getID().equals(nextID(Patient.class))) {
                throw new IllegalArgumentException("Invalid Patient/User ID");
            }

            // Duplicate patient identity check
            ArrayList<Patient> patients = getPatients();
            for (int i = 0; i < patients.size(); i++) {
                Patient p = patients.get(i);
                boolean sameName = p.getName().equalsIgnoreCase(candidate.getName());
                boolean samePhone = p.getPhoneNumber().equals(candidate.getPhoneNumber());
                boolean sameBirth = candidate.getDateOfBirth().equals(p.getDateOfBirth());
                boolean sameEmail = p.getEmail().equalsIgnoreCase(candidate.getEmail());

                if ((sameName && (samePhone || sameBirth || sameEmail)) || (sameEmail && sameBirth)) {
                    throw new IllegalArgumentException(
                            "Possible existing registration. Contact the administrator for verification.");
                }
            }

            if (isEmailTakenByOther(candidate, candidate.getEmail())) {
                throw new IllegalArgumentException("This email is already registered to another account.");
            }
        } else {
            auth.requireAdministrator();

            if (!(person instanceof Doctor || person instanceof Nurse || person instanceof Receptionist)) {
                throw new IllegalArgumentException("Additional administrators require an approved request");
            }

            // Duplicate staff ID and pending request check
            String expected = expectedStaffID((Staff) person);
            if (!expected.equals(person.getID())) {
                throw new IllegalArgumentException("Invalid staff ID");
            }

            String nurseReg = "";
            if (person instanceof Nurse) {
                nurseReg = ((Nurse) person).getRegistrationNumber();
            }

            checkStaffIdentity(person.getEmail(), person.getPhoneNumber(), nurseReg);
            checkPendingStaffRequests(person.getEmail(), person.getPhoneNumber(), nurseReg,
                    "A pending request already uses these staff details.");
        }

        store(person, password);
    }


    private void store(Person person, char[] password) throws HospitalException {
        String key = person.getID();
        if (people.containsId(key)) {
            throw new DuplicateIdException("ID already registered");
        }

        accounts.setPassword(key, password);
        people.add(person);
    }


    // Login and password management

    public Person login(String id, char[] password) throws LoginException {
        Person person = people.findByIdIgnoreCase(id);
        if (person == null) {
            throw new LoginException("Invalid ID or password");
        }

        accounts.verify(person.getID(), password);

        if (person instanceof Staff) {
            Staff staff = (Staff) person;
            if (!staff.isActive()) {
                throw new LoginException("Staff account inactive");
            }
        }

        return person;
    }


    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        Person person = people.findByIdIgnoreCase(id);
        if (person == null) {
            throw new LoginException("Invalid ID or password");
        }

        accounts.resetPassword(person.getID(), current, replacement);
    }


    // Administrator password reset for another user
    public void resetForgottenPassword(AuthService auth, String id, char[] proof, char[] replacement)
            throws LoginException {
        auth.requireHospital(this);
        auth.requireAdministrator();
        accounts.verify(auth.user().getID(), proof);

        Person target = people.findByIdIgnoreCase(id);
        if (target == null) {
            throw new LoginException("Account not found");
        }

        if (auth.user().getID().equals(target.getID())) {
            throw new LoginException("Use Change password for your own account");
        }

        accounts.replacePassword(target.getID(), replacement);
    }


    // People lookup by role

    public Person findPerson(String id) {
        return people.findByIdIgnoreCase(id);
    }


    public ArrayList<Doctor> getDoctors() {
        ArrayList<Doctor> result = new ArrayList<Doctor>();
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Doctor) {
                result.add((Doctor) all.get(i));
            }
        }

        return result;
    }


    public ArrayList<Nurse> getNurses() {
        ArrayList<Nurse> result = new ArrayList<Nurse>();
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Nurse) {
                result.add((Nurse) all.get(i));
            }
        }

        return result;
    }


    public ArrayList<Patient> getPatients() {
        ArrayList<Patient> result = new ArrayList<Patient>();
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Patient) {
                result.add((Patient) all.get(i));
            }
        }

        return result;
    }


    public ArrayList<Staff> getStaffMembers() {
        ArrayList<Staff> result = new ArrayList<Staff>();
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Staff) {
                result.add((Staff) all.get(i));
            }
        }

        return result;
    }


    public ArrayList<Staff> getStaffIn(Department department) {
        ArrayList<Staff> result = new ArrayList<Staff>();
        ArrayList<Staff> staff = getStaffMembers();

        for (int i = 0; i < staff.size(); i++) {
            if (staff.get(i).getDepartment() == department) {
                result.add(staff.get(i));
            }
        }

        return result;
    }


    // Departments

    public Department findDepartment(String id) {
        return departments.findByIdIgnoreCase(id);
    }


    public void addDepartment(Department department) throws DuplicateIdException {
        if (departments.containsIdIgnoreCase(department.getID())) {
            throw new DuplicateIdException("Duplicate department ID");
        }

        ArrayList<Department> existing = departments.getAll();
        for (int i = 0; i < existing.size(); i++) {
            if (existing.get(i).getName().equalsIgnoreCase(department.getName())) {
                throw new IllegalArgumentException("Department name already exists");
            }
        }

        departments.add(department);
    }


    public ArrayList<Department> getDepartments() {
        return departments.getAll();
    }


    // Bills

    public void addBill(Bill bill) throws DuplicateIdException {
        if (people.findById(bill.getPatient().getID()) != bill.getPatient()) {
            throw new IllegalArgumentException("Register patient first");
        }

        if (!bills.add(bill)) {
            throw new DuplicateIdException("Duplicate bill");
        }
    }


    public Bill findBill(String id) {
        return bills.findById(id);
    }


    public ArrayList<Bill> getBills() {
        return bills.getAll();
    }


    // Account requests (staff and extra administrators)

    private ArrayList<String[]> requestRows() {
        if (requests == null) {
            requests = new ArrayList<String[]>();
        }

        return requests;
    }


    /*
     * Shared staff registration helpers.
     * Reused by both direct staff registration and pending request review
     * so ID rules and duplicate checks stay identical in both paths.
     */
    private String expectedStaffID(Staff staff) {
        if (staff instanceof Doctor) {
            return nextID(Doctor.class);
        }

        if (staff instanceof Nurse) {
            return nextID(Nurse.class);
        }

        if (staff instanceof Receptionist) {
            return nextID(Receptionist.class);
        }

        return nextID(Administrator.class);
    }


    private void checkPendingStaffRequests(String email, String phone, String registration, String errorMessage) {
        ArrayList<String[]> rows = requestRows();

        for (int i = 0; i < rows.size(); i++) {
            AccountRequest other = new AccountRequest(rows.get(i));
            if (other.isPending()) {
                boolean dupEmail = other.getEmail().equalsIgnoreCase(email);
                boolean dupPhone = other.getPhone().equals(phone);
                boolean dupReg = registration != null && !registration.isEmpty()
                        && other.getRegistration().equalsIgnoreCase(registration);

                if (dupEmail || dupPhone || dupReg) {
                    throw new IllegalArgumentException(errorMessage);
                }
            }
        }
    }


    private void checkStaffIdentity(String email, String phone, String registration) {
        ArrayList<Person> allPeople = people.getAll();
        for (int i = 0; i < allPeople.size(); i++) {
            Person existing = allPeople.get(i);
            if (!email.isEmpty() && email.equalsIgnoreCase(existing.getEmail())) {
                throw new IllegalArgumentException(
                        "An account with this email, phone or registration number already exists.");
            }
        }

        ArrayList<Staff> staff = getStaffMembers();

        for (int i = 0; i < staff.size(); i++) {
            Staff member = staff.get(i);
            boolean dupEmail = !email.isEmpty() && email.equalsIgnoreCase(member.getEmail());
            boolean dupPhone = !phone.isEmpty() && phone.equals(member.getPhoneNumber());
            boolean dupReg = false;

            if (member instanceof Nurse && registration != null && !registration.isEmpty()) {
                dupReg = registration.equalsIgnoreCase(((Nurse) member).getRegistrationNumber());
            }

            if (dupEmail || dupPhone || dupReg) {
                throw new IllegalArgumentException(
                        "An account with this email, phone or registration number already exists.");
            }
        }
    }


    public String submitRequest(String role, String name, String phone, String email, String address,
                                String specialty, String registration, char[] password) throws LoginException {
        if (people.isEmpty() || needsHospital()) {
            throw new IllegalStateException("Complete setup first");
        }

        String id = "R-" + (requestRows().size() + 1);
        AccountRequest request = new AccountRequest(id, role, name, phone, email, address, specialty, registration);
        checkStaffIdentity(request.getEmail(), request.getPhone(), request.getRegistration());
        checkPendingStaffRequests(request.getEmail(), request.getPhone(), request.getRegistration(),
                "Contact the administrator to verify this registration");

        accounts.setPassword(id, password);
        requests.add(request.asRow());

        return id;
    }


    public ArrayList<AccountRequest> pendingRequests(AuthService auth) {
        auth.requireHospital(this);
        auth.requireAdministrator();

        ArrayList<AccountRequest> pending = new ArrayList<AccountRequest>();
        ArrayList<String[]> rows = requestRows();

        for (int i = 0; i < rows.size(); i++) {
            AccountRequest r = new AccountRequest(rows.get(i));
            if (r.isPending()) {
                pending.add(r);
            }
        }

        return pending;
    }


    public AccountRequest pendingRequest(AuthService auth, String id) {
        String targetId = id == null ? "" : id.strip();
        ArrayList<AccountRequest> pending = pendingRequests(auth);

        for (int i = 0; i < pending.size(); i++) {
            AccountRequest r = pending.get(i);
            if (r.getRequestID().equalsIgnoreCase(targetId)) {
                return r;
            }
        }

        throw new IllegalArgumentException("No pending request with that ID");
    }


    public void review(AuthService auth, String id, Staff staff, char[] proof) throws LoginException {
        AccountRequest request = pendingRequest(auth, id);
        String canonicalId = request.getRequestID();
        String reviewer = auth.user().getID();

        accounts.verify(reviewer, proof);

        String assigned = "";
        if (staff != null) {
            if (!staff.getRole().equals(request.getRole()) || !staff.getName().equals(request.getName())
                    || !staff.getEmail().equals(request.getEmail()) || !staff.getPhoneNumber().equals(request.getPhone())) {
                throw new IllegalArgumentException("Staff details do not match the request");
            }

            checkStaffIdentity(staff.getEmail(), staff.getPhoneNumber(), request.getRegistration());

            assigned = staff.getID();
            String expected = expectedStaffID(staff);

            if (people.containsId(assigned) || !assigned.equals(expected)) {
                throw new IllegalArgumentException("Invalid account ID");
            }

            accounts.activate(canonicalId, assigned);
            people.add(staff);
        }

        ArrayList<String[]> rows = requestRows();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equalsIgnoreCase(canonicalId)) {
                rows.set(i, request.reviewedRow(reviewer, assigned));
                return;
            }
        }
    }


    public String requestStatus(String id, char[] password) throws LoginException {
        String targetId = id == null ? "" : id.strip();
        ArrayList<String[]> rows = requestRows();

        for (int i = 0; i < rows.size(); i++) {
            AccountRequest r = new AccountRequest(rows.get(i));
            if (r.getRequestID().equalsIgnoreCase(targetId)) {
                if (!r.getAccountID().isEmpty()) {
                    accounts.verify(r.getAccountID(), password);
                    return "Approved. Sign in with ID " + r.getAccountID();
                }

                accounts.verify(r.getRequestID(), password);
                return r.getStatus();
            }
        }

        throw new LoginException("Invalid ID or password");
    }


    // User ID recovery by unique email and password
    public String recoverID(String email, char[] password) throws LoginException {
        String targetEmail = email == null ? "" : email.strip();
        Person match = null;
        ArrayList<Person> all = people.getAll();

        for (int i = 0; i < all.size(); i++) {
            Person person = all.get(i);
            if (!person.getEmail().isEmpty() && person.getEmail().equalsIgnoreCase(targetEmail)) {
                if (match != null) {
                    throw new LoginException("Cannot verify. Ask an administrator for help.");
                }

                match = person;
            }
        }

        if (match == null) {
            throw new LoginException("Cannot verify. Ask an administrator for help.");
        }

        try {
            login(match.getID(), password);
        } catch (LoginException e) {
            throw new LoginException("Cannot verify. Ask an administrator for help.");
        }

        return match.getID();
    }
}
