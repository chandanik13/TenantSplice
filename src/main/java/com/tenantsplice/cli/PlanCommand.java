package com.tenantsplice.cli;

import com.tenantsplice.domain.RecoveryModel.Scope;
import java.util.*;

public final class PlanCommand{
    private PlanCommand(){}
        public static Scope parse(String[] args){

            //check command name
            if(args.length == 0 || !"plan".equals(args[0])){
                throw new IllegalArgumentException("Expected plan command");
            }
            //Store command options
            Map<String, String> options = new HashMap<>();

            // Store multiple order IDs
            List<UUID> ids = new ArrayList<>();

            // Read arguments in pairs
            for(int i =1; i<args.length; i+=2){
                String name = args[i];

                //check whether option value exists 
                if(i+1 >= args.length || args[i+1].startsWith("--") || args[i+1].isBlank()){
                    throw new IllegalArgumentException("Missing option value");
                }

                String value = args[i+1];

                // Process each option
                switch (name) {
                    case "--order-id" -> 
                    ids.add(uuid(value, name));
                        
                    case"--target","--tenant",
                        "--backup", "--incident" ->{
                            if(options.putIfAbsent(name, value) != null){   
                            throw new IllegalArgumentException("Repeated option"+name);
                            }
                        }
                    default -> throw new IllegalArgumentException("Unknown option");
                }
            }
            //Extract values from HashMap
            String target = options.getOrDefault("--target", "");
            String backup = options.getOrDefault("--backup", "");
            String incident = options.getOrDefault("--incident", "");

            // Validate target
            if(!target.equals("demo")){
                throw new IllegalArgumentException("Use --target demo");
            }

            // Validate backup ID
            if(!backup.matches("bk-[a-zA-Z0-9]{32}")){
                throw new IllegalArgumentException("Missing or invalid --backup");
            }

            // Validate incident ID
            if(!incident.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")){
                throw new IllegalArgumentException("Missing or invalid --incident");
            }
            // Validate order IDs
            if(ids.isEmpty()){
                throw new IllegalArgumentException("Missing order IDs");
            }
            for(UUID id : ids){
                if(id == null){
                    throw new IllegalArgumentException("Invalid order ID");
                }
            }
            // Extract and validate tenant ID
             UUID tenantId = uuid(options.getOrDefault("--tenant", ""),"tenant");

            //return validated recovery request
            return new Scope(target,tenantId, backup, ids, incident);
        }

        //convert string to UUID
        private static UUID uuid(String value, String option){
            try{
                UUID id = UUID.fromString(value);
                if(id.toString().equalsIgnoreCase(value)){
                    return id;
                }
            }
            catch(IllegalArgumentException ignored){
                //Provide a consistent validation error below
            }
            throw new IllegalArgumentException("Missing or invalid UUID for " + option);
        }
    }