package people;

import management.records.Appointment;
import java.time.LocalDateTime;
import java.util.ArrayList;
import static storage.Checks.money;
import static storage.Checks.positive;
import static storage.Checks.text;

/*
 * Doctor staff role handling appointments, diagnoses, and prescriptions.
 * Keeps a list of visits and provides overloaded isAvailable() methods
 * (default 30 minutes, or any custom duration in minutes).
 */
public class Doctor extends Staff {
    private static final long serialVersionUID = 1L;

    private String specialization;
    private double consultationFee;
    private final ArrayList<Appointment> appointments = new ArrayList<Appointment>();

    public Doctor(String id, String name, String specialization, double consultationFee) {
        super(id, name);
        this.specialization = text(specialization, "Specialization");
        this.consultationFee = money(consultationFee);
    }


    public String getSpecialization() {
        return specialization;
    }


    public double getConsultationFee() {
        return consultationFee;
    }


    @Override
    public String getRole() {
        return "Doctor";
    }


    // Defensive copy of doctor appointments
    public ArrayList<Appointment> getAppointments() {
        return new ArrayList<Appointment>(appointments);
    }


    public void addAppointment(Appointment appointment) {
        if (appointment.getDoctor() != this || appointments.contains(appointment)) {
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        }

        appointments.add(appointment);
    }


    public void setSpecialization(String value) {
        specialization = text(value, "Specialization");
    }


    public void setConsultationFee(double fee) {
        consultationFee = money(fee);
    }


    // Default 30-minute availability check
    public boolean isAvailable(LocalDateTime time) {
        return isAvailable(time, 30);
    }


    // Doctor time slot availability check
    public boolean isAvailable(LocalDateTime time, int minutes) {
        LocalDateTime end = time.plusMinutes(positive(minutes));

        if (!isActive() || !time.isAfter(LocalDateTime.now())) {
            return false;
        }

        for (int i = 0; i < appointments.size(); i++) {
            if (appointments.get(i).overlaps(time, end)) {
                return false;
            }
        }

        return true;
    }
}
