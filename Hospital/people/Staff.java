package people;

import java.math.BigDecimal;
import java.time.LocalDate;
import management.Department;
import management.records.EmploymentStatus;

public abstract class Staff extends Person{
    private BigDecimal salary;
    private LocalDate joiningDate;
    private Department department;
    private EmploymentStatus status;
    private String shift;
    public BigDecimal getSalary(){
        return salary;
    }
    public void updateSalary(BigDecimal salary){
        this.salary = salary;
    }
    public Department getDepartment(){
        return department;
    }
    public void setDepartment(Department department){
        this.department = department;
    }
    public String getShift(){
        return shift;
    }
    public void setShift(String shift){
        this.shift = shift;
    }
    public boolean isActive(){
        return true;
    }
}
