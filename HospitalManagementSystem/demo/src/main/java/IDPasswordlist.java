import org.example.demo.*;


import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;

class IDPassswordlist implements Serializable {
    public static ArrayList<ArrayList<Integer>> ID;
    public static ArrayList<ArrayList<String>> Password;
    public void IDgenerator(Person n)throws problem
    {
        int firstnum=-1;
        if(n instanceof Doctor)
        {
            firstnum=1;
        }
        else if(n instanceof Nurse)
        {
            firstnum=2;
        }
        else if (n instanceof Patient)
        {
            int i=4;
            while (i<=9){
                if(ID.get(i).isEmpty()||ID.get(i).getLast()<((i*10000)+9999))
                {
                    break;
                }
                else
                    i++;
            }

            if(i>9)
            {
                throw new problem("max Patient reched");
            }
            firstnum=i;
        }
        else
            throw new problem("person not found");
        int id;
        if(ID.get(firstnum).isEmpty())
        {
            ID.get(firstnum).add(firstnum*10000);
            id= ID.get(firstnum).getLast();
        }
        else
            id=ID.get(firstnum).getLast()+1;

        if(firstnum!=(id/10000))
        {
            throw new problem("Max Id index reched");
        }

        n.setID(id);
        FileSave.SaveLogin(id,"pass");
    }
    public void idserch(int id)throws problem, IOException,ClassNotFoundException{
        int firstnum =id/10000;
        if (firstnum < 0||firstnum <9) {
            throw new problem("Invalid ID");
        }
        for(int i=0;i<ID.get(firstnum).size();i++)
        {
            if(id==ID.get(firstnum).get(i)){
                ClassLoder cl=new ClassLoder();
                Person p=cl.Objectload(id+".dat");
                p.menu();
            }
        }
        throw new problem("Id not found");
    }
    public static String logincheck(int id ,String pass) throws problem
    {
        int firstnum=id/10000;
        int x=-1;
        if (firstnum < 0||firstnum <9) {
            throw new problem("Invalid ID");
        }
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
            throw new problem("ID not found");
        }
        if(pass.equals(Password.get(firstnum).get(x))){
            return id+".dat";
        }
        else
            throw new problem("incorrect Password ");
    }
}