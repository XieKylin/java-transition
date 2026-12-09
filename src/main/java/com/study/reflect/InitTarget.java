package com.study.reflect;

public class InitTarget {

    static {
        System.out.println("[clinit] InitTarget");  
    }

    public static int VALUE = 1;

    public static void hi() {

    }
    
}
