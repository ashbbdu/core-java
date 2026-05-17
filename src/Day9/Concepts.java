package Day9;

import java.util.List;

public class Concepts {
    public static void main(String[] args) {
        List<Integer> ls = List.of(1,2,3,4,5);

//        int ash = ls.stream().reduce(0 , (a , b) -> a + b);
//        using lambda function
        int ash = ls.stream().reduce(0 , (Integer::sum));
        System.out.println(ash);

        int product = ls.stream().reduce(1 , (a , b) -> a * b);
        System.out.println(product);

        int max = ls.stream().reduce(Integer.MIN_VALUE , Integer::max);
        System.out.println(max);
    }
}
