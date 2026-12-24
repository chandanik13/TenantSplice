package com.tenantsplice.domain;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class RecoveryModel {

    private RecoveryModel() {}
    //Stores the complete recovery request
    public record Scope(String target,UUID tenantId, String backupId, List<UUID> orderIds, String incidentId){
                    public Scope{
                    Objects.requireNonNull(tenantId );

                        //Remove duplicate IDs and sort them
                        orderIds = orderIds.stream()
                                    .distinct()
                                    .sorted()
                                    .toList();

                                //Validate number of orders    
                                if(orderIds.isEmpty()|| orderIds.size()>100){
                                    throw new IllegalArgumentException("Select 1 to 100 distinct orders");

                                }
                            }
                        }
                        // Represents an individual order
                        public record Order(
                                        UUID tenantId,
                                        UUID orderId,
                                        String status,
                                        long totalPaise){
                                            
                                        public Order{
                                            Objects.requireNonNull(tenantId);
                                            Objects.requireNonNull(orderId);

                                            if(status == null || status.isBlank() || totalPaise < 0){
                                                    throw new IllegalArgumentException("Invalid order");
                                                }
                                        }                    
                            }
                    // Possible recovery decisions
                    public enum Action {
                        INSERT, SKIP, CONFLICT, ABSENT
                    }

                    //Stores the recovery decision for one order
                    public record Step(UUID orderId, Action action){}
                                            
}
