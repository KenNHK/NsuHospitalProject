import javafx.application.Application;

abstract class Person extends Application {
    private int id;
    private String password;
    private String name;
    private String phoneNumber;
    private String address;
    private String email;

    public int getId(){
        return id;
    }
    public String getName(){
        return  name;
    }
    public void setName(String name){
        this.name = name;
    }
    public void setPhoneNumber(String phone){
        this.phoneNumber = phone;
    }
    public void setAddress(String address){
        this.address = address;
    }
    public void setEmail(String email){
        this.email = email;
    }
    public void setID(int id){
        this.id=id;
    }
    public void menu(){

    }
}