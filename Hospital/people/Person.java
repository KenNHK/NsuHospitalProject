package people;

import interfaces.ID;

public abstract class Person implements ID {
    private int id;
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
    Person(){}
    public abstract String getRole(String role);
}
