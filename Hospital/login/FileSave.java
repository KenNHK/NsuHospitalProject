package login;

import java.io.*;
import people.*;
public class FileSave {
    public static void SaveLogin(int id,String pass){
        int firstnum=id/10000;
        int y=-1;
        for(int i=0;i<IDPassswordlist.ID.get(firstnum).size();i++)
        {
            if(id==IDPassswordlist.ID.get(firstnum).get(i))
            {
                y=i;
                break;
            }
        }
        if(y==-1)
        {
            y=IDPassswordlist.ID.get(firstnum).size();
            id=IDPassswordlist.ID.get(firstnum).get(y);
        }
        pass=IDPassswordlist.Password.get(firstnum).get(y);
    }
    public Person FileLoder(int id ,String pass)throws Error,FileNotFoundException,IOException,ClassNotFoundException{
        int x=id/10000;
        switch (x)
        {
            case 1 :
                ClassLoder<Doctor> d=new ClassLoder<>();
                Doctor doc=d.Objectload(IDPassswordlist.logincheck(id,pass));
                return doc;
            case 2:
                ClassLoder<Nurse> N=new ClassLoder<>();
                Nurse nurse=N.Objectload(IDPassswordlist.logincheck(id,pass));
                return nurse;
            case 5:
                ClassLoder<Patient> p=new ClassLoder<>();
                Patient patient=p.Objectload(IDPassswordlist.logincheck(id, pass));
                return patient;
            default:
                return null;
        }
    }

    public void set() throws FileNotFoundException,IOException
    {
        ObjectOutputStream out =new ObjectOutputStream(new FileOutputStream("idpass.bin"));
        IDPassswordlist pass =new IDPassswordlist();
        out.writeObject(pass);
        out.close();
    }
    public void load()throws Error,  FileNotFoundException,IOException,ClassNotFoundException
    {
        ObjectInputStream in = new ObjectInputStream(new FileInputStream("idpass.bin"));
        IDPassswordlist pass=(IDPassswordlist) in.readObject();
        in.close();

    }

}
