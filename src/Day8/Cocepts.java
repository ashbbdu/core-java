package Day8;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class Cocepts {
    public static void main(String[] args) {
        List<Integer> l = List.of(5,6,1,2,3,7,8);
        List<Integer> sorted = l.stream().sorted().collect(Collectors.toList());
        System.out.println(sorted);

//        Descending
        List<Integer> desc = l.stream().sorted(Comparator.reverseOrder()).toList();
        System.out.println(desc);

//        Sorting an object




    }
}
