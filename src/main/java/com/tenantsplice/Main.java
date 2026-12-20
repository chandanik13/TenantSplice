package com.tenantsplice;

/**
 * Hello world!
 *
 */
public class Main 
{
     private static final String APP_NAME = "TenantSplice";
     private static final String APP_VERSION = "1.0-SNAPSHOT";
     private static final String APP_DESCRIPTION = "Tenant-Level Database Backup and Recovery CLI";

     private static void displayBanner() {
        System.out.println( "=".repeat( 20 ) );
        System.out.println( "   " + APP_NAME + "   " );
        System.out.println( "=".repeat( 20 ) );
        System.out.println( "Version: " + APP_VERSION );
        System.out.println( APP_DESCRIPTION );
        System.out.println( "Application initialized successfully." );
        
}
   public static void main(String[] args) {

    displayBanner();

    System.out.println("Total arguments: " + args.length);

    for (int i = 0; i < args.length; i++) {
        System.out.println("Argument[" + i + "] = " + args[i]);
    }
}
}