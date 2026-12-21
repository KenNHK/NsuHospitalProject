package people;

import management.records.Appointment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class Doctor extends Staff{
    private int id;
    private String specialization;
    private BigDecimal consultationFee;
    private List<Appointment> appointments;

    public void setSpecialization(String specialization){
        this.specialization = specialization;
    }
    public String getSpecialization(){
        return specialization;
    }
    public BigDecimal getConsultationFee(){
        return consultationFee;
    }
    public void setConsultationFee(BigDecimal fee){
        this.consultationFee = fee;
    }
    public boolean isAvailable(LocalDateTime time){
        return true;
    }
    public List<Appointment> getAppointments(){
        return appointments;
    }
    public void addAppointment(Appointment appointment){
        this.appointments = (List<Appointment>) appointment;
    }
    Doctor(){}
    @Override
    public String getRole(String role) {
        return "Doctor";
    }
    @Override
    public int getID() {
        return id;
    }
}
