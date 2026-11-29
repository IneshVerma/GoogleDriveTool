import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main {

    private static final String STORAGE = "storage.txt";

    public static void main(String[] args) {
        int topN = args.length > 0 ? Integer.parseInt(args[0]) : 20;

        // 1. Load saved details, or ask for them until they pass the format checks.
        String[] saved = readStorage();
        while (saved == null) {
            String clientId = IO.readln("Enter your OAuth Client ID: ").trim();
            String clientSecret = IO.readln("Enter your OAuth Client Secret: ").trim();
            String name = IO.readln("Enter your name: ").trim();
            String emailAddress = IO.readln("Enter your Google email address: ").trim();

            try {
                googleDriveAccount.isKeyValid(clientId);
                googleDriveAccount.isSecretValid(clientSecret);
                googleDriveAccount.isEmailValid(emailAddress);
                writeStorage(clientId, clientSecret, name, emailAddress);
                saved = new String[]{clientId, clientSecret, name, emailAddress};
            } catch (KeyNotCorrect e) {
                System.out.println(e.getMessage() + " Please try again.\n");
            } catch (IOException e) {
                System.out.println("Couldn't save your details to " + STORAGE + ". Please try again.\n");
            }
        }

        // 2. Sign in to Google and show what's using space.
        try {
            googleDriveAccount account = new googleDriveAccount(saved[0], saved[1], saved[2], saved[3]);
            System.out.println("\nHi " + account.getName() + "! Connecting to Google Drive...");
            System.out.println("(The first time, a browser window opens so you can sign in.)\n");
            account.connect();

            String limit = account.getStorageLimit() == null
                    ? "unlimited" : googleDriveAccount.humanSize(account.getStorageLimit());
            System.out.println("Signed in as " + account.getEmailAddress());
            System.out.println("Storage used: " + googleDriveAccount.humanSize(account.getStorageUsed())
                    + " of " + limit + "\n");

            System.out.println("Scanning your files...");
            var files = account.listFilesBySize();
            printTable(files, topN);

        } catch (KeyNotCorrect e) {
            System.out.println("Problem: " + e.getMessage());
            new java.io.File(STORAGE).delete(); // so the next run asks again instead of failing forever
            System.out.println("Your saved details were cleared. Run the program again to re-enter them.");
        } catch (Exception e) {
            System.out.println("Something went wrong: " + e.getMessage());
        }
    }

    /** Returns {clientId, secret, name, email}, or null if the file is missing or incomplete. */
    private static String[] readStorage() {
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(STORAGE))) {
            String line;
            while ((line = br.readLine()) != null && lines.size() < 4) {
                if (!line.isBlank()) {
                    lines.add(line.trim());
                }
            }
        } catch (IOException e) {
            return null; // no file yet
        }
        return lines.size() == 4 ? lines.toArray(new String[0]) : null;
    }

    private static void writeStorage(String clientId, String clientSecret, String name, String email)
            throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(STORAGE))) {
            bw.write(clientId);
            bw.newLine();
            bw.write(clientSecret);
            bw.newLine();
            bw.write(name);
            bw.newLine();
            bw.write(email);
            bw.newLine();
        }
    }

    private static void printTable(List<com.google.api.services.drive.model.File> files, int topN) {
        int count = Math.min(topN, files.size());
        System.out.printf("%nTop %d of %d files by size:%n%n", count, files.size());
        System.out.printf("%4s  %10s  %s%n", "#", "SIZE", "NAME");
        System.out.println("-".repeat(60));
        for (int i = 0; i < count; i++) {
            var f = files.get(i);
            String name = f.getName();
            if (Boolean.TRUE.equals(f.getTrashed())) {
                name += "  (in trash)"; // trash still counts toward storage
            }
            System.out.printf("%4d  %10s  %s%n", i + 1,
                    googleDriveAccount.humanSize(googleDriveAccount.sizeOf(f)), name);
        }
    }
}