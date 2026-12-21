package management;

import interfaces.ID;

public class Admission implements ID {
    Admission(){}
    private String id;
    @Override
    public int getID() {
        return 1;
    }
}
