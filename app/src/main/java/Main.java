package app.src.main.java;
import java.io.*;

public static void main(String[] args) {
    boolean go1 = true;

    try(BufferedReader br = new BufferedReader(new FileReader("storage.txt"))){
        String temp = "";
        int count = 0;
        while((temp = br.readLine()) != null && count < 3){
            if(!temp.equals("")){
            go1 = false;
            count++;
            }
        }
        
    } catch (IOException e) {
        go1 = true;
    } catch (Exception e) {
        go1 = true;
    }
    
    
    while (go1){
        
        String key = IO.readln("Enter API key: ");
        String name = IO.readln("Enter your name: ");
        
        String emailAddress = IO.readln("Enter your email address: ");
        try(BufferedWriter bw = new BufferedWriter(new FileWriter("storage.txt"))){
            googleDriveAccount.isEmailValid(emailAddress);
            googleDriveAccount.isKeyValid(key);
            bw.write(key);
            bw.newLine();
            bw.write(name);
            bw.newLine();
            bw.write(emailAddress);
            go1 = false;
        } catch (KeyNotCorrect e) {
            System.out.println("The key or email address is not correct. Please try again.");
            continue;
        } catch (IOException e) {
            System.out.println("An error occurred while writing to the file. Please try again.");
            continue;
        } catch (Exception e) {
            System.out.println("An unexpected error occurred. Please try again.");
            continue;
        }
        //generic exception handling for the file writing process, if the file cannot be written to, we will prompt the user to enter their information again

    }
    googleDriveAccount account = null;
    try(BufferedReader br = new BufferedReader(new FileReader("storage.txt"))){
        String key = br.readLine();
        String name = br.readLine();
        String emailAddress = br.readLine();
        account = new googleDriveAccount(key, name, emailAddress);
        System.out.println("Account created successfully!");
        System.out.println("Name: " + account.getName());
        System.out.println("Email Address: " + account.getEmailAddress());
    } catch (IOException e) {
        System.out.println("An error occurred while reading from the file.");
    } catch (KeyNotCorrect e) {
        System.out.println("The key or email address is not correct.");
    } catch (Exception e) {
        System.out.println("An unexpected error occurred. Please restart the program and try again.");
    }
    

   

}
