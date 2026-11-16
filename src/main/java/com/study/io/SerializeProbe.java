package com.study.io;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

/**
 * Day-24（2026-11-16）序列化探针 · 完整版
 *
 * 跑法：
 *   mvn -q compile
 *   java -cp target/classes com.study.io.SerializeProbe
 *
 * check1 / check2 验证"哪些字段进了流"
 * check3          验证"反序列化不走构造器"
 * check4 / check5 这条的后果：单例被破坏，以及 readResolve 怎么修
 */
public class SerializeProbe {

    static final String FILE = "target/probe-ser.dat";

    /**
     * 载体类。刻意**不声明** serialVersionUID，
     * 好让最后的 info() 打印出 JDK 按结构算出的那个数。
     * 生产代码里必须显式声明，理由见 info() 的注释。
     */
    static class Person implements Serializable {

        String name;

        String password;

        static String school;

        /** 构造器计数器：check3 靠它判断构造器跑没跑 */
        static int ctorCount;

        Person(String name, String password) {
            this.name = name;
            this.password = password;
            ctorCount++;
            System.out.println("[ctor] Person(" + name + ") 第 " + ctorCount + " 次执行");
        }
    }

    public static void main(String[] args) throws Exception {
        check1();
        check2();
        check3();
        check4();
        check5();
        info();
    }

    /**
     * 1. transient 与普通字段
     * 期望：name=tom（还原了），password=null（没进流）
     */
    static void check1() throws Exception {
        Person p = new Person("tom", "123456");

        write(p);

        Person back = (Person) read();
        System.out.println("[check1] name=" + back.name + "  password=" + back.password);

        check("check1 name 被还原", "tom".equals(back.name), true);
        check("check1 password 为 null", back.password == null, true);

        // 证据补一步：文件里根本不存在 password 的字面量
        // grep -a 123456 target/probe-ser.dat   → 搜不到才算完整
    }

    /**
     * 2. static 到底进没进流
     * 期望：打印 B —— 因为 static 从来没有被写进流，
     *       读回时读的是"类变量此刻的值"，也就是读之前刚改的 B。
     */
    static void check2() throws Exception {
        Person.school = "A";
        Person p = new Person("tom", "x");
        write(p);

        
        Person back = (Person) read();
        Person.school = "B";          // 关键顺序：改完再读
        System.out.println("[check2] school=" + back.school + "（写时是 A，读前改成 B）");

        check("check2 读到 B 说明 static 没进流", "B".equals(back.school), true);
    }

    /**
     * 3. 反序列化走不走构造器
     * 期望：new 之后是 1，反序列化之后**还是 1**。
     */
    static void check3() throws Exception {
        Person.ctorCount = 0;                     // 前面两个 check 已经加过数，必须清零

        Person p = new Person("tom", "x");
        System.out.println("[check3] new 之后 ctorCount=" + Person.ctorCount);

        write(p);
        Person back = (Person) read();

        System.out.println("[check3] 反序列化之后 ctorCount=" + Person.ctorCount
                + "（若是 2，说明构造器被调用了）");

        check("check3 构造器只执行了一次", Person.ctorCount == 1, true);
    }

    /**
     * 4. 单例被破坏：私有构造器拦不住 readObject
     * 期望：这条会 FAIL —— FAIL 就是今天的结论。
     */
    static void check4() throws Exception {
        write(SingletonBroken.INSTANCE);
        SingletonBroken back = (SingletonBroken) read();

        System.out.println("[check4] INSTANCE=" + System.identityHashCode(SingletonBroken.INSTANCE)
                + "  back=" + System.identityHashCode(back)
                + "  same=" + (back == SingletonBroken.INSTANCE));

        check("check4 反序列化后与 INSTANCE 是同一对象（预期 FAIL）",
                back == SingletonBroken.INSTANCE, true);

        // 注意：SingletonBroken 的构造器是 private 的，但它还是被造出来了。
        // 因为序列化走的是"串行化构造器"，不认 private。
    }

    /**
     * 5. readResolve 修复
     * 期望：这条 PASS —— 唯一的区别是 SingletonFixed 多了 readResolve()。
     */
    static void check5() throws Exception {
        write(SingletonFixed.INSTANCE);
        SingletonFixed back = (SingletonFixed) read();

        System.out.println("[check5] INSTANCE=" + System.identityHashCode(SingletonFixed.INSTANCE)
                + "  back=" + System.identityHashCode(back)
                + "  same=" + (back == SingletonFixed.INSTANCE));

        check("check5 readResolve 之后仍是同一对象",
                back == SingletonFixed.INSTANCE, true);
    }

    /**
     * 附：不声明 serialVersionUID 时，JDK 按类结构算出来的那个数。
     * 改一个字段这个数就变，昨天存的 .dat 今天就抛 InvalidClassException。
     */
    static void info() {
        long uid = ObjectStreamClass.lookup(Person.class).getSerialVersionUID();
        System.out.println("[info] Person 未声明 UID，JDK 按结构算得 = " + uid);
        System.out.println("[info] 加上 private static final long serialVersionUID = 1L; 之后，");
        System.out.println("[info] 加字段/删字段都不会再变，兼容性由你自己负责。");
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

    static void check(String label, boolean actual, boolean expected) {
        System.out.println((actual == expected ? "[PASS] " : "[FAIL] ") + label
                + "   (actual=" + actual + ", expected=" + expected + ")");
    }

    /** 没修的单例：私有构造器 + 静态 INSTANCE，没有 readResolve */
    static class SingletonBroken implements Serializable {

        private static final long serialVersionUID = 1L;

        static final SingletonBroken INSTANCE = new SingletonBroken("唯一");

        private final String tag;

        private SingletonBroken(String tag) {
            this.tag = tag;
            System.out.println("[ctor] SingletonBroken(" + tag + ") 被 new 了");
        }

        @Override
        public String toString() {
            return "SingletonBroken[" + tag + "]";
        }
    }

    /** 修好的单例：多一个 readResolve，其余一模一样 */
    static class SingletonFixed implements Serializable {

        private static final long serialVersionUID = 1L;

        static final SingletonFixed INSTANCE = new SingletonFixed("唯一");

        private final String tag;

        private SingletonFixed(String tag) {
            this.tag = tag;
            System.out.println("[ctor] SingletonFixed(" + tag + ") 被 new 了");
        }

        /**
         * 序列化机制认的第三个钩子：readObject 造完对象后，
         * JDK 会回头调它，用返回值替换掉刚造出来的那个。
         */
        private Object readResolve() {
            System.out.println("[readResolve] 丢弃刚造出来的对象，返回 INSTANCE");
            return INSTANCE;
        }

        @Override
        public String toString() {
            return "SingletonFixed[" + tag + "]";
        }
    }
}
