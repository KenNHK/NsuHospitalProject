package people;

import java.io.Serializable;
import interfaces.ID;
import static storage.Checks.*;

public abstract class Person implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String name;

    protected Person(String id, String name) {
        this.id = text(id, "id");
        this.name = text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return name; }

    private String phoneNumber = "";
    private String address = "";
    private String email = "";

    public String getId() { return id; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getAddress() { return address; }
    public String getEmail() { return email; }
    public void setName(String name) { this.name = text(name, "name"); }
    public void setPhoneNumber(String phone) { phoneNumber = text(phone, "phone"); }
    public void setAddress(String address) { this.address = text(address, "address"); }
    public void setEmail(String email) { this.email = text(email, "email"); }

    public abstract String getRole();

    @Override
    public String toString() { return getRole() + " " + id + " - " + name; }
}
