package login;

import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.NavigableMap;

public class IDPassswordlist implements Serializable {
    public static ArrayList<ArrayList<Integer>> ID;
    public static ArrayList<ArrayList<String>> Password;
    public void IDgenerator(Person n)throws Error
    {
        int firstnum = switch (n) {
            case Doctor doctor -> 1;
            case Nurse nurse -> 2;
            case Patient patient -> 5;
            case null, default -> throw new Error("person not found");
        };
        int id=ID.get(firstnum).get(ID.get(firstnum).size()-1)+1;
        if(firstnum!=(id/10000))
        {
            throw new Error("Max Id index reched");
        }
        else
            n.setID(id);
        FileSave.SaveLogin(id,"pass");
    }
    public int idserch(int id)throws Error{
        for(int i=0;i<ID.get(id/10000).size();i++)
        {
            if(id==ID.get(id/10000).get(i)){
                return i;
            }
        }
        throw new Error("Id not found");
    }
    public static String logincheck(int id ,String pass) throws Error
    {
        int firstnum;
        int x=-1;
        firstnum=id/10000;
        for(int i=0;i<ID.get(firstnum).size();i++)
        {
            if(id==ID.get(firstnum).get(i))
            {
                x=i;
                break;
            }
        }
        if (x==-1)
        {
            throw new Error("ID not found");
        }
        if(pass.equals(Password.get(firstnum).get(x))){
            return id+".Txt";
        }
        else
            throw new Error("incorrect Password ");
    }
}
