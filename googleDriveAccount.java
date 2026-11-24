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

}
