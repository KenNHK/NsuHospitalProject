package people;

import management.Department;
import management.records.EmploymentStatus;
import java.time.LocalDate;
import java.util.Objects;
import static storage.Checks.money;
import static storage.Checks.text;

/*
 * Abstract base class for all hospital employees (Administrator, Doctor,
 * Nurse, and Receptionist). Adds salary, department, shift, joining date,
 * and employment status (only ACTIVE staff accounts can sign in).
 */
public abstract class Staff extends Person {
    private static final long serialVersionUID = 1L;

    private double salary = 0.0;
    private final LocalDate joiningDate = LocalDate.now();
    private Department department;
    private EmploymentStatus status = EmploymentStatus.ACTIVE;
    private String shift = "Unassigned";

    protected Staff(String id, String name) {
        super(id, name);
    }


    public double getSalary() {
        return salary;
    }


    public void updateSalary(double value) {
        salary = money(value);
    }


    public LocalDate getJoiningDate() {
        return joiningDate;
    }


    public Department getDepartment() {
        return department;
    }


    public void setDepartment(Department value) {
        department = Objects.requireNonNull(value);
    }


    public String getShift() {
        return shift;
    }


    public void setShift(String value) {
        shift = text(value, "Shift");
    }


    public EmploymentStatus getStatus() {
        return status;
    }


    public void setStatus(EmploymentStatus value) {
        status = Objects.requireNonNull(value);
    }


    // Active employment status check
    public boolean isActive() {
        return status == EmploymentStatus.ACTIVE;
    }
}
