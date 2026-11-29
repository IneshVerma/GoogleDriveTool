# Drive Space

A command-line Java tool that connects to your Google Drive and shows you **what is taking up your storage**, with your files sorted from largest to smallest.

Drive Space is **read-only**. It can see file names and sizes, but it cannot open, change, move, or delete anything in your Drive.

> Student project — MVP (minimum viable product).

---

## Features

- Sign in securely with your Google account (OAuth 2.0). The program never sees your password.
- Shows your total storage used and your storage limit.
- Lists every file you own, sorted by size, largest first.
- Shows sizes in readable units (B, KB, MB, GB, TB).
- Flags files that are in the trash, which still count toward your storage.
- Saves your details and sign-in, so you only have to set things up once.
- Checks that the account you sign in with matches the email you entered.

---

## Example output

```
Hi Alex! Connecting to Google Drive...
(The first time, a browser window opens so you can sign in.)

Signed in as alex@gmail.com
Storage used: 11.4 GB of 15.0 GB

Scanning your files...

Top 5 of 1284 files by size:

   #        SIZE  NAME
------------------------------------------------------------
   1      2.1 GB  vacation-2025.mp4
   2    850.3 MB  backup.zip  (in trash)
   3    412.7 MB  lecture-recording.mov
   4     98.2 MB  thesis-draft.pdf
   5     45.0 MB  photos.zip
```

---

## Requirements

- **Java 25 or newer.** The program uses `IO.readln`, which was added in Java 25. Check your version with `java -version`.
- **A Google account.**
- **An internet connection.**
- Gradle is **not** required. The project includes the Gradle wrapper (`gradlew`), which downloads everything it needs.

### Dependencies

These are downloaded automatically by Gradle (see `app/build.gradle`):

| Library | Purpose |
|---|---|
| `com.google.apis:google-api-services-drive` | Google Drive API v3 client |
| `com.google.api-client:google-api-client` | Core Google API support (HTTP, JSON, auth) |
| `com.google.oauth-client:google-oauth-client-jetty` | Browser sign-in for desktop/terminal apps |

---

## Setup

### 1. Get your Google OAuth Client ID and Secret

Drive Space needs an **OAuth Client ID** and **Client Secret** to talk to Google. A plain API key will **not** work, because API keys can only access public data, not your personal files.

1. Go to the [Google Cloud Console](https://console.cloud.google.com/) and create a new project.
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Go to **APIs & Services → OAuth consent screen** (this may be called **Google Auth Platform**):
   - Choose **External**.
   - Fill in an app name (e.g. "Drive Space") and your email.
   - Under **Audience / Test users**, **add your own Gmail address**. If you skip this, Google will block the sign-in.
4. Go to **Credentials → Create credentials → OAuth client ID**.
   - Application type: **Desktop app**
   - Click **Create**.
5. A popup shows your **Client ID** and **Client Secret**. Keep this page open, or copy both values somewhere safe.

### 2. Download the project

```
git clone <your-repo-url>
cd drive-space
```

### 3. Build it

**Windows (Command Prompt):**
```
gradlew build
```

**Windows (PowerShell):**
```
.\gradlew build
```

**Mac / Linux:**
```
./gradlew build
```

The first build takes a minute while it downloads Gradle and the libraries. You should see `BUILD SUCCESSFUL`.

---

## Running the program

**Windows:**
```
gradlew run --console=plain
```

**Mac / Linux:**
```
./gradlew run --console=plain
```

`--console=plain` keeps Gradle's progress bar from mixing in with the program's questions.

To show more or fewer files (the default is 20):
```
gradlew run --console=plain --args="50"
```

### First run

1. The program asks for:
   - your **Client ID** (ends in `.apps.googleusercontent.com`)
   - your **Client Secret**
   - your **name**
   - your **Google email address**
2. Your details are saved to `storage.txt`.
3. A browser window opens. Sign in with the **same Google account** you entered.
4. You will see **"Google hasn't verified this app."** This is normal for test apps. Click **Continue**.
5. Click **Allow** to give read-only access.
6. Go back to the terminal to see your results.

### Later runs

The program remembers your details (`storage.txt`) and your sign-in (`tokens/`), so it goes straight to the results.

### Starting over

To enter different details or sign in with a different account, delete `storage.txt` and the `tokens/` folder, then run the program again.

---

## Project structure

```
drive-space/
├── gradlew, gradlew.bat         Gradle wrapper (runs the build)
├── gradle/                      Gradle wrapper files
├── settings.gradle              Project name
├── app/
│   ├── build.gradle             Dependencies and run settings
│   └── src/main/java/
│       ├── Main.java            User input, saving details, printing results
│       ├── googleDriveAccount.java   Google sign-in and fetching Drive data
│       └── KeyNotCorrect.java   Custom exception for invalid details
├── storage.txt                  (created on first run, do not commit)
└── tokens/                      (created on first run, do not commit)
```

### What each class does

- **`Main`**: handles everything the user sees. It loads saved details from `storage.txt` or asks for them, validates them, saves them, then connects and prints the results table.
- **`googleDriveAccount`**: handles everything to do with Google:
  - Validates the format of the Client ID, Client Secret, and email.
  - `connect()`: signs the user in with OAuth, checks the signed-in email matches, and reads total storage usage.
  - `listFilesBySize()`: fetches every file the user owns (page by page) and sorts them by size.
  - `humanSize()`: converts bytes into readable units.
- **`KeyNotCorrect`**: a custom checked exception thrown when a key, secret, or email is invalid or rejected by Google.

---

## How it works

1. **Sign-in (OAuth 2.0).** The program opens Google's sign-in page in your browser. After you click "Allow", Google redirects to a small temporary server the program runs on `http://localhost:8888`, which gives the program an **access token**. The token is saved in `tokens/` so you don't have to sign in every time.
2. **Permission (scope).** The program only asks for `drive.metadata.readonly`, the smallest permission that lets it see file names and sizes. It cannot read file contents or make changes.
3. **Storage summary.** It calls the Drive `about` endpoint to get your email and your storage usage and limit.
4. **Listing files.** It calls the Drive `files.list` endpoint for files you own, skipping folders. Google returns results in pages of up to 1000, so the program keeps requesting pages until there are none left.
5. **Sizing.** It uses each file's `quotaBytesUsed` (how much storage it actually uses) rather than `size`, because Google Docs, Sheets, and Slides often have no `size` value.
6. **Sorting and display.** Files are sorted largest first and printed as a table.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `That doesn't look like a Client ID` | Make sure you pasted the **Client ID**, not an API key or the secret. It should end in `.apps.googleusercontent.com`. |
| Browser shows **"Access blocked"** or error 403 | Add your Gmail as a **test user** on the OAuth consent screen. |
| Browser shows **error 401: invalid_client** and the terminal just waits | The Client ID is wrong. Press **Ctrl+C**, delete `storage.txt`, and run again. |
| `Google rejected the Client ID or Client Secret` | The secret is wrong. The program clears `storage.txt` automatically, so run it again and re-enter your details. |
| `You signed in as X but entered Y` | Sign in with the same account as the email you typed, or run again and enter the correct email. |
| `Address already in use` / port 8888 error | Another program is using port 8888. Change `setPort(8888)` in `googleDriveAccount.java` to another number, such as `8889`. |
| `cannot find symbol: IO` | You need Java 25+. Upgrade, or replace `IO.readln` with a `Scanner`. |
| The program doesn't wait for typing | Make sure `app/build.gradle` contains `run { standardInput = System.in }`. |
| Imports are red in VS Code | Press Ctrl+Shift+P → **Java: Clean Java Language Server Workspace**, then restart VS Code. |

---

## Security notes

- `storage.txt` contains your **Client Secret** and `tokens/` contains your **sign-in token**. **Never commit or share them.** Both are listed in `.gitignore`:
  ```
  .gradle/
  build/
  storage.txt
  tokens/
  ```
- These files are stored as plain text. That is acceptable for a local MVP, but a production app should store secrets in the operating system's secure credential store.
- You can revoke the app's access at any time at [myaccount.google.com/permissions](https://myaccount.google.com/permissions).

---

## Limitations

- Shows **Google Drive** files only. Gmail and Google Photos also use your storage, but they are not listed.
- Only lists files **you own**. Files shared with you don't count toward your storage.
- While the Google Cloud app is in **Testing** mode, only accounts added as test users can sign in.
- Terminal only; there is no graphical interface.

## Possible future improvements

- Show total size by **folder** or by **file type** (videos, images, PDFs, etc.).
- Filter options, such as only trashed files or only files over a certain size.
- Export results to a CSV file.
- Store secrets securely instead of in plain text.
- Add unit tests for the validation and size-formatting methods.

---

## Built with

- Java 25
- Gradle
- Google Drive API v3
- Google API Client Library for Java
