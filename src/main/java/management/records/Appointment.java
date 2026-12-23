package management.records;

import exceptions.AppointmentConflictException;
import people.Doctor;
import people.Patient;
import storage.StoreItem;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import static storage.Checks.positive;
import static storage.Checks.text;

/*
 * Doctor-patient appointment record extending StoreItem.
 * Saves the doctor's consultation fee at booking time so future fee
 * changes do not alter past visits. Checks both doctor and patient
 * schedules to prevent overlapping bookings.
 */
public final class Appointment extends StoreItem {
    private static final long serialVersionUID = 1L;

    public enum Status {
        SCHEDULED, COMPLETED, CANCELLED
    }


    private final Patient patient;
    private final Doctor doctor;
    private LocalDateTime start;
    private final int durationMinutes;
    private final String reason;
    private final double consultationRate;
    private Status status = Status.SCHEDULED;

    public Appointment(String id, Patient patient, Doctor doctor, LocalDateTime start, int durationMinutes, String reason)
            throws AppointmentConflictException {
        super(id);
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.start = Objects.requireNonNull(start);
        this.durationMinutes = positive(durationMinutes);
        this.reason = text(reason, "reason");
        consultationRate = doctor.getConsultationFee();

        validateSlot(start);

        // Duplicate appointment ID check
        String trimmedId = id.strip();
        ArrayList<Appointment> docVisits = doctor.getAppointments();
        for (int i = 0; i < docVisits.size(); i++) {
            if (docVisits.get(i).getID().equals(trimmedId)) {
                throw new AppointmentConflictException("Duplicate appointment ID");
            }
        }

        ArrayList<Appointment> patVisits = patient.getAppointments();
        for (int i = 0; i < patVisits.size(); i++) {
            if (patVisits.get(i).getID().equals(trimmedId)) {
                throw new AppointmentConflictException("Duplicate appointment ID");
            }
        }

        doctor.addAppointment(this);
        patient.addAppointment(this);
    }


    public Patient getPatient() {
        return patient;
    }


    public Doctor getDoctor() {
        return doctor;
    }


    public LocalDateTime getStart() {
        return start;
    }


    public int getDurationMinutes() {
        return durationMinutes;
    }


    public double getConsultationRate() {
        return consultationRate;
    }


    public String getReason() {
        return reason;
    }


    public Status getStatus() {
        return status;
    }


    public LocalDateTime getEndTime() {
        return start.plusMinutes(durationMinutes);
    }


    public boolean isUpcoming() {
        return status == Status.SCHEDULED && start.isAfter(LocalDateTime.now());
    }


    /*
     * Time slot overlap check.
     * Cancelled visits never block time. Two visits overlap when
     * one starts before the other ends AND vice versa.
     */
    public boolean overlaps(LocalDateTime from, LocalDateTime to) {
        return status != Status.CANCELLED && start.isBefore(to) && from.isBefore(getEndTime());
    }


    // Future time and conflict validation
    private void validateSlot(LocalDateTime time) throws AppointmentConflictException {
        if (!time.isAfter(LocalDateTime.now()) || !doctor.isActive()) {
            throw new AppointmentConflictException("Choose a future time and an active doctor");
        }

        LocalDateTime end = time.plusMinutes(durationMinutes);

        ArrayList<Appointment> docVisits = doctor.getAppointments();
        for (int i = 0; i < docVisits.size(); i++) {
            Appointment other = docVisits.get(i);
            if (other != this && other.overlaps(time, end)) {
                throw new AppointmentConflictException("Doctor already booked");
            }
        }

        ArrayList<Appointment> patVisits = patient.getAppointments();
        for (int i = 0; i < patVisits.size(); i++) {
            Appointment other = patVisits.get(i);
            if (other != this && other.overlaps(time, end)) {
                throw new AppointmentConflictException("Patient already booked");
            }
        }
    }


    private void requireScheduled() {
        if (status != Status.SCHEDULED) {
            throw new IllegalStateException("Appointment already closed");
        }
    }


    public void reschedule(LocalDateTime time) throws AppointmentConflictException {
        requireScheduled();
        validateSlot(time);
        start = time;
    }


    public void cancel() {
        requireScheduled();
        status = Status.CANCELLED;
    }


    public void complete() {
        requireScheduled();
        status = Status.COMPLETED;
    }


    @Override
    public String getSummary() {
        return getID() + " " + start + " " + doctor.getName() + " " + status;
    }
}
