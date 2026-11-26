package app.src.main.java;
public class googleDriveAccount {
    private final String key;
    private final String name;
    private final String emailAddress;

    public googleDriveAccount(String key, String name, String emailAddress) throws KeyNotCorrect {
        this.key = key;
        this.name = name;
        this.emailAddress = emailAddress;
    }

    public  String getKey() {
        return this.key;
    }

    public String getName() {
        return this.name;
    }
    public String getEmailAddress() {
        return emailAddress;
    }

    public static boolean isEmailValid(String email) throws KeyNotCorrect {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        if(email == null) {
            throw new KeyNotCorrect("Email address is null.");
        }
        if(!email.matches(emailRegex)) {
            throw new KeyNotCorrect("Invalid email address format.");
        }
        return true;
    }

    public static boolean isKeyValid(String key) throws KeyNotCorrect {
        if(key == null || key.isEmpty()) {
            throw new KeyNotCorrect("API key is null or empty.");
        }
        // add the actual validation logic for the API key here, e.g., checking against a list of valid keys or making an API call to validate the key
        // For now, we will just assume the key is valid if it's not null or empty
        return true;
    }

}
