import java.io.*;

class ClassLoder{
    public Person Objectload(String filename)throws IOException,ClassNotFoundException{
        try(ObjectInputStream in=new ObjectInputStream(new FileInputStream(filename));) {
            Person obj = (Person) in.readObject();
            in.close();
            return obj;
        }
    }
    public void ObjectSaver(Person x,String fileName)throws IOException, FileNotFoundException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName)))
        {
            out.writeObject(x);
        }
    }
}