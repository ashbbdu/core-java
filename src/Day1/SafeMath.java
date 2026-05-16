package Day1;

public class SafeMath {
    public static int safeDivide (int a , int b) {
        try {
           return  a / b;
        } catch (ArithmeticException | NullPointerException e ) {
            System.out.println("Error: " + e.getMessage());
            return 0;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("Array of of index error");
            return 0;
        } catch (Exception e) {
            System.out.println("Main Exception");
            return 0;
        }

        finally {
            System.out.println("Operation Completed");
        }
    }

    public static void main(String[] args) {
        System.out.println( safeDivide(2 , 0));
        System.out.println(safeDivide(10,5));

    }
}
