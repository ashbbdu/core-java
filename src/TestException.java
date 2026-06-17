public class TestException {

    public  static int getNumberFromArray (int a[]) throws ArrayIndexOutOfBoundsException {
        return a[8];
    }
    public static void main(String[] args) {

        try {
            int [] arr = new int[2];
            System.out.println(getNumberFromArray(arr));
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
    }
}
