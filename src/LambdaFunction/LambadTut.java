package LambdaFunction;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public class LambadTut {
    public static int add(int a, int b) {
        return a + b;
    }


    public static void main(String[] args) {

        List<Integer> nums = List.of(1,2,3,4,5);
        for(Integer num : nums) {
            if(num % 2 == 0) {
                System.out.println(num);
            }
        }

//        nums.stream().map(res -> res % 2 == 0).forEach(System.out::println);

        Runnable task = new Runnable() {
            @Override
            public void run() {
                System.out.println("Running...");
            }
        };

        task.run();

        Runnable task1 = () -> System.out.println("Task1 is running");
        task1.run();

        Calculator cal = new Calculator() {
            @Override
            public int calculate(int a, int b) {
                return a + b;
            }
        };
        System.out.println(cal.calculate(1,2));



        Calculator c1 = (a , b) -> a + b;
        System.out.println(c1.calculate(2,2));


//        Predicate => Represents True or False


        Predicate<Integer> isEven  = n -> n % 2 == 0;

        System.out.println(isEven.test(2));

        List<Integer> ages =
                Arrays.asList(18,22,16,35);

        Predicate<Integer> allowedAge = n -> n >= 18;

//        List<Integer> allowedAges =
//                ages.stream().filter(r -> allowedAge.test(r)).toList();


        List<Integer> allowedAges =
                ages.stream().filter(allowedAge).toList(); // filter accepts a predicate so we are directly passing predicate here



        ages.stream().filter(allowedAge).forEach(System.out::println);

        System.out.println(allowedAges);


    }
}
