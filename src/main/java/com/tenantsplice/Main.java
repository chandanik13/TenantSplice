package com.tenantsplice;

public class Main {
    private static final String APP_NAME = "Tenant Splice";
    private static final String APP_VERSION = "1.1.0-local";
     private static final String APP_DESCRIPTION =  "Recover reviewed orders from a verified PostgreSQL archive.";


    public static void main(String[] args){
        displayBanner();
    }

       private static void displayBanner() {

        System.out.println("=".repeat(40));

        System.out.println(APP_NAME + " " + APP_VERSION);

        System.out.println(APP_DESCRIPTION);

        System.out.println("=".repeat(40));

    }
}