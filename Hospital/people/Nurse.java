package people;

import java.util.List;

public class Nurse extends Staff{
    private int id;
    private String qualification;
    private String registrationNumber;
    private List<Patient> assignedPatients;
    int count = 0;
    public void assignPatient(Patient patient){
        this.assignedPatients = (List<Patient>)patient;
        count++;
    }
    public List<Patient> getAssignedPatients(){
        return assignedPatients;
    }
    public void removePatient(Patient patient){
        this.assignedPatients = (List<Patient>)patient;
        count--;
    }
    public int getPatientCount() {
        return count;
    }
    Nurse(){}
    @Override
    public String getRole(String role) {
        return "Nurse";
    }
    @Override
    public int getID() {
        return id;
    }
}
