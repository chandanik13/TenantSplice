package com.tenantsplice.core;

public final class OrderPlanner {
    private OrderPlanner(){

    }
    public enum Action {
        INSERT,
        SKIP,
        CONFLICT,
        ABSENT
    }

    public static Action compareOrder(
        String backupOrder,
        String liveOrder){

            if(backupOrder == null){
                return Action.ABSENT;

            }
            if(liveOrder == null){
                return Action.INSERT;

            }
            if (backupOrder.equals(liveOrder)){
                return Action.SKIP;
            }
            return Action.CONFLICT;
        }
    
    
}
