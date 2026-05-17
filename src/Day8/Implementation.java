package Day8;

import Day7.Employee;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class Implementation {
    public static void main(String[] args) {
        Employees e1 = new Employees("John" , 21 , "ash@yopmail.com" , "Engineering" , 201);
        e1.l.add(e1);
        e1.setEmployees("Jake" , 20 , "ash@yopmail.com" , "Engineering" ,  199);

        e1.setEmployees("Jane" , 22 , "jack@yopmail.com" , "Engineering" , 155);
        e1.setEmployees("Jamie" , 13 , "ash@yopmail.com" , "UI/UX Designer" , 160);
        e1.setEmployees("Jack" , 13 , "ash@yopmail.com" , "UI/UX Designer" , 170);


        System.out.println(e1.getAllEmployees());

        List<Employees> emp = e1.getAllEmployees();
        List<Employees> sortedEmp = emp.stream().sorted(Comparator.comparingDouble(Employees::getSalary)).toList();
        System.out.println(sortedEmp);

        System.out.println();
//        List<Employees> sortedDescEmp = emp.stream().sorted(Comparator.comparingDouble(Employees::getSalary).reversed()).toList();
          List<Employees> sortedDescEmp = emp.stream().sorted((a , b) -> Double.compare(b.getSalary() , a.getSalary())).toList();

        System.out.println(sortedDescEmp);

        System.out.println();


//        List<Employees> sortedTwoSteps = emp.stream().sorted(Comparator
//                .comparing(Employees::getDepartment)
//                .thenComparingDouble(Employees::getSalary).reversed()).toList();

        List<Employees> sortedTwoSteps = emp.stream().sorted(Comparator
                .comparing(Employees::getDepartment)
                .thenComparing(Comparator.comparingDouble(Employees::getSalary).reversed())).toList();

        System.out.println(sortedTwoSteps);

        System.out.println();

//        Distinct

        List<Integer> duplicates = List.of(2,2,1,1,5,4);
        List<Integer> duplicatedRemoved = duplicates.stream().distinct().toList();
        System.out.println(duplicatedRemoved);
        System.out.println();
        List<String> duplicatesString = Arrays.asList("Alice", "Bob", "Alice", "Charlie", "Bob");
        System.out.println(duplicatesString.stream().distinct().toList());

//        Limit
        List<Integer> lim =  List.of(2,2,1,1,5,4);
        System.out.println(lim.stream().sorted().distinct().limit(3).toList());

//        get top 3 salaries

        List<Employees> topThreeSalaries = emp.stream()
                .sorted(Comparator.comparing(Employees::getSalary).reversed()).distinct().limit(3).toList();




        System.out.println(topThreeSalaries);

        List<String> topThreeSalariesString = emp.stream()
                .sorted(Comparator.comparing(Employees::getSalary).reversed()).distinct()
                .limit(3).map(Employees::getDepartment).toList();

        System.out.println(topThreeSalariesString);

//        skip
        List<Integer> skip = Arrays.asList(1,2,3,4,5,6);
        System.out.println(skip.stream().skip(2).toList());
    }
}
