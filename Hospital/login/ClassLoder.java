package login;

import java.io.*;
import people.*;
public class ClassLoder<T extends Person>{

    public T Objectload(String filename)throws IOException,FileNotFoundException,ClassNotFoundException{
        ObjectInputStream in=new ObjectInputStream(new FileInputStream(filename));
        T obj= (T) in.readObject();
        in.close();
        return obj;
    }
    public void ObjectSaver(T x,String fileName)throws IOException, FileNotFoundException {
        ObjectOutputStream out=new ObjectOutputStream(new FileOutputStream(fileName));
        out.writeObject(x);
        out.close();
    }
}
