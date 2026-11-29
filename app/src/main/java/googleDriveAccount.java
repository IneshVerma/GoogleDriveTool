import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.auth.oauth2.TokenResponseException;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.About;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;

public class googleDriveAccount {

    private static final JsonFactory JSON = GsonFactory.getDefaultInstance();
    // Read-only: can see file names and sizes, can't open or change anything.
    private static final List<String> SCOPES = List.of(DriveScopes.DRIVE_METADATA_READONLY);
    private static final String TOKENS_DIR = "tokens"; // saved sign-in, so the browser only opens the first time

    private final String clientId;
    private final String clientSecret;
    private final String name;
    private final String emailAddress;

    private Drive drive;        // set by connect()
    private Long storageUsed;   // set by connect()
    private Long storageLimit;  // set by connect(); null = unlimited

    public googleDriveAccount(String clientId, String clientSecret, String name, String emailAddress)
            throws KeyNotCorrect {
        isKeyValid(clientId);
        isSecretValid(clientSecret);
        isEmailValid(emailAddress);
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.name = name;
        this.emailAddress = emailAddress;
    }

    public String getClientId() { return clientId; }
    public String getName() { return name; }
    public String getEmailAddress() { return emailAddress; }
    public Long getStorageUsed() { return storageUsed; }
    public Long getStorageLimit() { return storageLimit; }

    // ---------- validation (format checks before we ever talk to Google) ----------

    public static boolean isEmailValid(String email) throws KeyNotCorrect {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        if (email == null) {
            throw new KeyNotCorrect("Email address is null.");
        }
        if (!email.matches(emailRegex)) {
            throw new KeyNotCorrect("Invalid email address format.");
        }
        return true;
    }

    /** Client IDs look like: 123456789012-abc123xyz.apps.googleusercontent.com */
    public static boolean isKeyValid(String clientId) throws KeyNotCorrect {
        if (clientId == null || clientId.isEmpty()) {
            throw new KeyNotCorrect("Client ID is empty.");
        }
        if (!clientId.matches("^[0-9]+-[a-z0-9]+\\.apps\\.googleusercontent\\.com$")) {
            throw new KeyNotCorrect("That doesn't look like a Client ID. It should end in .apps.googleusercontent.com");
        }
        return true;
    }

    public static boolean isSecretValid(String secret) throws KeyNotCorrect {
        if (secret == null || secret.isEmpty()) {
            throw new KeyNotCorrect("Client secret is empty.");
        }
        if (secret.contains(" ")) {
            throw new KeyNotCorrect("Client secret can't contain spaces.");
        }
        return true;
    }

    // ---------- talking to Google ----------

    /**
     * Signs in (opens the browser the first time) and checks the signed-in account
     * matches the email the user typed. This is the "real" key validation:
     * if the client ID/secret are wrong, Google rejects them here.
     */
    public void connect() throws KeyNotCorrect, IOException, GeneralSecurityException {
        NetHttpTransport http = GoogleNetHttpTransport.newTrustedTransport();

        // Build the same thing credentials.json would contain, from what the user typed.
        GoogleClientSecrets secrets = new GoogleClientSecrets().setInstalled(
                new GoogleClientSecrets.Details()
                        .setClientId(clientId)
                        .setClientSecret(clientSecret));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(http, JSON, secrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new java.io.File(TOKENS_DIR)))
                .setAccessType("offline")
                .build();

        String userId = emailAddress.toLowerCase(); // saved tokens are stored under this name
        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();

        Credential credential;
        try {
            credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize(userId);
        } catch (TokenResponseException e) {
            throw new KeyNotCorrect("Google rejected the Client ID or Client Secret.");
        }

        drive = new Drive.Builder(http, JSON, credential)
                .setApplicationName("Drive Space")
                .build();

        About about;
        try {
            about = drive.about().get()
                    .setFields("user(displayName, emailAddress), storageQuota(usage, limit)")
                    .execute();
        } catch (TokenResponseException e) {
            flow.getCredentialDataStore().delete(userId);
            throw new KeyNotCorrect("Your saved sign-in no longer works with this Client ID/Secret.");
        }

        String signedInAs = about.getUser().getEmailAddress();
        if (!signedInAs.equalsIgnoreCase(emailAddress)) {
            flow.getCredentialDataStore().delete(userId); // forget the wrong account's sign-in
            throw new KeyNotCorrect("You signed in as " + signedInAs
                    + " but entered " + emailAddress + ".");
        }

        storageUsed = about.getStorageQuota().getUsage();
        storageLimit = about.getStorageQuota().getLimit();
    }

    /** Every file the user owns (not folders), biggest first. Call connect() first. */
    public List<File> listFilesBySize() throws IOException {
        if (drive == null) {
            throw new IllegalStateException("Call connect() before listing files.");
        }
        List<File> all = new ArrayList<>();
        String pageToken = null;
        do {
            FileList page = drive.files().list()
                    .setQ("'me' in owners and mimeType != 'application/vnd.google-apps.folder'")
                    .setPageSize(1000)
                    .setFields("nextPageToken, files(id, name, mimeType, quotaBytesUsed, trashed)")
                    .setPageToken(pageToken)
                    .execute();
            all.addAll(page.getFiles());
            pageToken = page.getNextPageToken();
        } while (pageToken != null);

        all.sort(Comparator.comparingLong(googleDriveAccount::sizeOf).reversed());
        return all;
    }

    public static long sizeOf(File f) {
        return f.getQuotaBytesUsed() == null ? 0 : f.getQuotaBytesUsed();
    }

    /** 1536 -> "1.5 KB" */
    public static String humanSize(Long bytes) {
        if (bytes == null) return "0 B";
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = 0;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return unit == 0 ? bytes + " B" : String.format("%.1f %s", value, units[unit]);
    }
}
