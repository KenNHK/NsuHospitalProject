package people;

import management.Admission;
import management.records.Appointment;
import management.records.MedicalRecord;

import java.time.LocalDate;
import java.util.List;

public class Patient extends Person{
    private String emergencyContact;
    private LocalDate registrationDate;
    private MedicalRecord medicalRecord;
    private List<Appointment> appointments;
    private List<Admission> admissions;

    public MedicalRecord getMedicalRecord(){
        return medicalRecord;
    }
    public void addAppointment(Appointment appointment){
        this.appointments = (List<Appointment>) appointment;
    }
    public void addAdmission(Admission admission){
        this.admissions = (List<Admission>) admission;
    }
    public boolean isAdmitted(){
        return true;
    }
    public List<Appointment> getAppointments(){
        return appointments;
    }
    public List<Admission> getAdmissionHistory(){
        return admissions;
    }
    public void updateEmergencyContact(String contact){
        this.emergencyContact = contact;
    }
    Patient(){}
    @Override
    public String getRole(String role) {
        return "Patient";
    }
    @Override
    public int getID() {
        return 1;
    }
}
