package people;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import storage.Checks;
import management.Department;
import management.records.EmploymentStatus;

public abstract class Staff extends Person {

    protected Staff(String id, String name) {
        super(id, name);
    }

    private BigDecimal salary = BigDecimal.ZERO;
    private final LocalDate joiningDate = LocalDate.now();
    private Department department;
    private EmploymentStatus status = EmploymentStatus.ACTIVE;
    private String shift = "Unassigned";

    public BigDecimal getSalary() { return salary; }
    public void updateSalary(BigDecimal value) { salary = Checks.money(value); }
    public LocalDate getJoiningDate() { return joiningDate; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department value) { department = Checks.required(value); }
    public String getShift() { return shift; }
    public void setShift(String value) { shift = Checks.text(value, "shift"); }
    public EmploymentStatus getStatus() { return status; }
    public void setStatus(EmploymentStatus value) { status = Checks.required(value); }
    public boolean isActive() { return status == EmploymentStatus.ACTIVE; }
}
