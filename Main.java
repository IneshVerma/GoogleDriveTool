public static void main(String[] args) {
   boolean go1 = true;
   
    

   while (go1){
        String key = IO.readln("Enter API key: ");
        String name = IO.readln("Enter your name: ");
        String emailAddress = IO.readln("Enter your email address: ");
        try{
            googleDriveAccount account = new googleDriveAccount(key, name, emailAddress);
            go1 = false;
        } catch (KeyNotCorrect e) {
            System.out.println("The key or email address is not correct. Please try again.");
            continue;
        }
   }

   

}
