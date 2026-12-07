package com.study.io;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

public class SerializeObject implements java.io.Serializable {

    static final String FILE = "target/probe-ser.dat";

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

    public static void main(String[] args) throws Exception {
        SerializeObject tom = new SerializeObject("tom", "123456");
        write(tom);
        SerializeObject back = (SerializeObject) read();
        System.out.println("back.name=" + back.name);
        System.out.println("back.password=" + back.password);
        System.out.println("ctorCount=" + ctorCount);
    }

    static void write(Object o) throws Exception {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(FILE))) {
            oos.writeObject(o);
        }
    }

    static Object read() throws Exception {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(FILE))) {
            return ois.readObject();
        }
    }

}
