package people;
public class Receptionist extends Staff{
    private int deskNumber;
    public void setDeskNumber(int deskNumber){
        this.deskNumber = deskNumber;
    }
    Receptionist(){}

    @Override
    public String getRole(String role) {
        return "Receptionist";
    }
    @Override
    public int getID() {
        return deskNumber;
    }
}
