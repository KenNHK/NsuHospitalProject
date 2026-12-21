package management;

import java.io.Serializable;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.*;
import exceptions.*;
import login.AccountStore;
import management.billings.Bill;

public class Hospital implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String name;

    public Hospital(String id, String name) {
        this.id = text(id, "id");
        this.name = text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return name; }

    private final LinkedHashMap<String, Person> people = new LinkedHashMap<>();
    private final LinkedHashMap<String, Department> departments = new LinkedHashMap<>();
    private final LinkedHashMap<String, Bill> bills = new LinkedHashMap<>();
    private final AccountStore accounts = new AccountStore();

    public String nextID(Class<? extends Person> role) {
        int prefix;
        if (role == Doctor.class) prefix = 1;
        else if (role == Nurse.class) prefix = 2;
        else if (role == Receptionist.class) prefix = 3;
        else if (role == Patient.class) prefix = 5;
        else throw new IllegalArgumentException("Unknown role");
        for (int i = 1; i < 10000; i++) {
            String candidate = String.valueOf(prefix * 10000 + i);
            if (!people.containsKey(candidate)) return candidate;
        }
        throw new IllegalStateException("ID range exhausted");
    }

    public void register(Person person, char[] password) throws HospitalException {
        String key = person.getID();
        if (people.containsKey(key)) throw new DuplicateIdException("ID already registered");
        accounts.setPassword(key, password);
        people.put(key, person);
    }

    public Person login(String id, char[] password) throws LoginException {
        accounts.verify(id, password);
        Person person = people.get(id);
        if (person instanceof Staff staff && !staff.isActive())
            throw new LoginException("Staff account inactive");
        return person;
    }

    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        accounts.resetPassword(id, current, replacement);
    }

    public Person findPerson(String id) { return people.get(id); }
    public List<Patient> getPatients() {
        return people.values().stream().filter(Patient.class::isInstance).map(Patient.class::cast).toList();
    }

    public List<Staff> getStaffMembers() {
        return people.values().stream().filter(Staff.class::isInstance).map(Staff.class::cast).toList();
    }

    public List<Staff> getStaffIn(Department department) {
        return getStaffMembers().stream().filter(s -> s.getDepartment() == department).toList();
    }

    public void addDepartment(Department department) throws DuplicateIdException {
        if (departments.putIfAbsent(department.getID(), department) != null)
            throw new DuplicateIdException("Duplicate department");
    }

    public List<Department> getDepartments() { return List.copyOf(departments.values()); }

    public void addBill(Bill bill) throws DuplicateIdException {
        if (people.get(bill.getPatient().getID()) != bill.getPatient())
            throw new IllegalArgumentException("Register patient first");
        if (bills.putIfAbsent(bill.getID(), bill) != null)
            throw new DuplicateIdException("Duplicate bill");
    }

    public Bill findBill(String id) { return bills.get(id); }
    public List<Bill> getBills() { return List.copyOf(bills.values()); }
}
