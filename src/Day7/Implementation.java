package Day7;

import java.util.List;
import java.util.stream.Collectors;

public class Implementation {
    public static void main(String[] args) {
        Employee e1 = new Employee("John" , 21 , "ash@yopmail.com" , "Engineering" , 201);
        e1.l.add(e1);
        e1.setEmployees("Jake" , 20 , "ash@yopmail.com" , "Engineering" ,  199);

        e1.setEmployees("Jane" , 22 , "jack@yopmail.com" , "Engineering" , 155);
        e1.setEmployees("Jamie" , 13 , "ash@yopmail.com" , "UI/UX Designer" , 160);
        e1.setEmployees("Jack" , 13 , "ash@yopmail.com" , "UI/UX Designer" , 170);

        List<Employee> employees = e1.getAllEmployees();
        List<Employee> e2 = employees.stream()
                .filter(r -> r.getName().equals("Jamie"))
                .collect(Collectors.toList());
        System.out.println(e2);

        List<String> e3 = employees.stream()
                .filter(r -> r.getDepartment()
                        .equals("Engineering")).
                filter(r -> r.getSalary() > 200)
                .map(Employee::getName).toList(); // Employee::getName after this Stream because list of String
        System.out.println(e3);

    }
}
