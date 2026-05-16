package Day1;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;


public class File {
    public static void main(String[] args) {
        try (BufferedReader br = new BufferedReader(new FileReader("data.txt")) ) {
            System.out.println(br.readLine());
        } catch (IOException e) {
            System.out.println(e.getMessage());
        } catch (Exception e) {
            System.out.println(e.getMessage());
        } finally {
            System.out.println("Operation Completed");
        }
    }
}
