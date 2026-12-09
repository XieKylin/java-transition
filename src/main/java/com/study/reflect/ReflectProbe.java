package com.study.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.stream.Collectors;

public class ReflectProbe {

    public static void main(String[] args) throws Exception {

        System.out.println("=== A ===");

        Class<?> c1 = InitTarget.class;
        System.out.println("after .class");

        Class<?> c2 = Class.forName("com.study.reflect.InitTarget");
        System.out.println("after forName");

        Class<?> c3 = Class.forName("com.study.reflect.InitTarget2", true, ClassLoader.getSystemClassLoader());
        System.out.println("after forName(false)");

        Class<?> c4 = ClassLoader.getSystemClassLoader().loadClass("com.study.reflect.InitTarget2");
        System.out.println("after loadClass");

        System.out.println("c1==c2 : " + (c1 == c2));
        System.out.println("c3==c4 : " + (c3 == c4));

        System.out.println("=== B ===");

        Method[] ms = Child.class.getMethods();
        System.out.println("getMethods.length=" + ms.length);
        System.out.println(Arrays.stream(ms).map(Method::getName).sorted().collect(Collectors.joining(", ")));

        Method[] ds = Child.class.getDeclaredMethods();
        System.out.println("getDeclaredMethods.length=" + ds.length);
        System.out.println(Arrays.stream(ds).map(Method::getName).sorted().collect(Collectors.joining(", ")));

        try {
            Method m = Child.class.getDeclaredMethod("pPriv");
            System.out.println("unexpected: got it -> " + m);
        } catch (NoSuchMethodException e) {
            System.out.println("NoSuchMethodException: " + e.getMessage());
        }

        Method sup = Child.class.getSuperclass().getDeclaredMethod("pPriv");
        System.out.println("super ok: " + sup.getName());

        System.out.println("=== C ===");

        Field f = ArrayList.class.getDeclaredField("size");
        System.out.println("got Field: " + f);

        try {
            f.setAccessible(true);
            System.out.println("opened?!");
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getName() + ": " + e.getMessage());
        }
    }
}