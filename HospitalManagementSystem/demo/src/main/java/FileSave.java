import org.example.demo.*;

import java.io.*;

class FileSave {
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
            IDPassswordlist.ID.get(firstnum).add(id);
        }
        IDPassswordlist.Password.get(firstnum).set(y,pass);
    }
    public Person FileLoder(int id ,String pass)throws problem, FileNotFoundException, IOException,ClassNotFoundException{
        load();
        int x=id/10000;
        ClassLoder cl=new ClassLoder();
        switch (x)
        {
            case 1 :
                Doctor doctor=(Doctor) cl.Objectload(IDPassswordlist.logincheck(id,pass));
                return doctor;
            case 2:
                Nurse nurse=(Nurse) cl.Objectload(IDPassswordlist.logincheck(id,pass));
                return nurse;
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
                Patient pacient=(Patient) cl.Objectload(IDPassswordlist.logincheck(id, pass));
                return pacient;
            default:
                return null;
        }
    }

    public void set() throws FileNotFoundException,IOException
    {
        ObjectOutputStream out =new ObjectOutputStream(new FileOutputStream("idpass.bin"));
        out.writeObject(IDPassswordlist.ID);
        out.writeObject(IDPassswordlist.Password);
        out.close();
    }
    public void load()throws java.lang.Error,  FileNotFoundException,IOException,ClassNotFoundException
    {
        ObjectInputStream in = new ObjectInputStream(new FileInputStream("idpass.bin"));
        IDPassswordlist pass=(IDPassswordlist) in.readObject();
        in.close();

    }

}