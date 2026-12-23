package people;

import static storage.Checks.*;

// Front desk receptionist role
public class Receptionist extends Staff {
    private static final long serialVersionUID = 1L;

    private String deskNumber;

    public Receptionist(String id, String name, String deskNumber) {
        super(id, name);
        this.deskNumber = text(deskNumber, "Desk number");
    }


    public String getDeskNumber() {
        return deskNumber;
    }


    @Override
    public String getRole() {
        return "Receptionist";
    }


    public void setDeskNumber(String desk) {
        deskNumber = text(desk, "Desk number");
    }
}
