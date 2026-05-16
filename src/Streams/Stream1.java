package Streams;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class Stream1 {
    public static void main(String[] args) {
        List<Integer> l = Arrays.asList(1,2,3,4,5);
        List<Integer> l1 = l.stream().filter
                        (s -> s%2 == 1)
                        .map(t -> t * 2).collect(Collectors.toList());
        System.out.println(l1);


        List<Integer> p = Arrays.asList(1,2,3,4,5);
        List<Integer> p1 = p.stream()
                .filter(n -> n % 2 == 0)
                .collect(Collectors.toList());
        System.out.println(p1);


        List<String> sl = List.of("Alice" , "Bob" , "Martin");
//        List<String> updatedSl = sl.stream().map(i -> i.toUpperCase()).toList();
//        or
        List<String> updatedSl = sl.stream().map(String::toUpperCase).toList();
        System.out.println(updatedSl);


        List<String> updatedSll = sl.stream().map(String::toLowerCase).toList();
        System.out.println(updatedSll);
    }

}
