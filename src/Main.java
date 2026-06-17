//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {

        int[] arr = new int[5];
        try {
            System.out.println("Start");

            int a = 10 / 0;
            System.out.println(arr[6]);

        }
//        catch (ArrayIndexOutOfBoundsException | ArithmeticException e) {
//            System.out.println(e.getMessage());
//        } catch (RuntimeException e) {
//            System.out.println( );
//        }

            catch(Exception e) {
                System.out.println(e.getMessage());
            }

        System.out.println("End");
    }
}