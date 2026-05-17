package Day8;

import java.util.ArrayList;
import java.util.List;

public class Employees {
    private String name;
    private int age;
    private String email;
    private String department;
    private double salary;

    Employees (String name , int age , String email, String department, double salaary) {
        this.name = name;
        this.age = age;
        this.email = email;
        this.department = department;
        this.salary = salaary;
    }

    List<Employees> l = new ArrayList<>();



    public void setEmployees (String name , int age , String email , String department , double salary) {
        l.add(new Employees(name , age , email , department , salary));
    }

    public List<Employees> getAllEmployees () {
        return l;
    }

    public String getName () {
        return this.name;
    }

    public int getAge () {
        return this.age;
    }

    public String getEmail () {
        return this.email;
    }

    public String getDepartment () {
        return this.department;
    }

    public double getSalary () {
        return this.salary;
    }

    @Override
    public String toString() {
        return "Employee{" +
                "name='" + name + '\'' +
                ", age=" + age +
                ", email='" + email + '\'' +
                ", department ='" + department + '\'' +
                ", salary='" + salary + '\'' +
                '}';
    }

}
