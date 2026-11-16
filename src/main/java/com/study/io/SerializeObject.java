package com.study.io;

public class SerializeObject implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    public static int B = 1;

    public static int ctorCount = 0;
    
    private String name;

    private transient String password;

    public SerializeObject(String name, String password) {
        this.name = name;
        this.password = password;
        ctorCount++;
    }


}
