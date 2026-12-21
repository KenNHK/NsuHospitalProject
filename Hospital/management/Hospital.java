package management;

import people.Patient;
import people.Staff;

import java.util.List;

public class Hospital {
    private final String id;
    private String name;
    private String address;
    private String phoneNumber;

    private List<Department> departments;
    private List<Patient> patients;
    private List<Staff> staffMembers;
    Hospital(String id){
        this.id = id;
    }

    public void addDepartment(Department department) {

    }

    public void removeDepartment(String id) {

    }

    public void addPatient(Patient patient) {

    }

    public Patient findPatient(String id) {
        return null;
    }

    public void addStaff(Staff staff) {

    }

    public Staff findStaff(String id) {
        return null;
    }

    public List<Patient> getPatients() {
        return null;
    }

    public List<Staff> getStaffMembers() {
        return null;
    }

    public List<Department> getDepartments() {
        return null;
    }

    public int getTotalPatients() {
        return 0;
    }

    public int getTotalStaff() {
        return 0;
    }
}
