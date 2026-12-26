package com.jai.tomato_live.model;

public enum OrderStatus {
    PLACED,
    ACCEPTED,
    READY,
    PICKED_UP,
    DELIVERED,
    CANCELLED;
    //currentstatus.canMoveTo(next)
    //example -> placed.canmoveto(accepted) true
    //placed.canmoveto(cancelled) true
    //placed.canmoveto(ready) false
    public boolean canMoveTo(OrderStatus next){
        return switch (this){
            case PLACED -> next == ACCEPTED || next == CANCELLED;
            case ACCEPTED -> next == READY || next == CANCELLED;
            case READY -> next == PICKED_UP || next == CANCELLED;
            case PICKED_UP -> next == DELIVERED || next == CANCELLED;
            case DELIVERED -> false;
            case CANCELLED -> false;
        };
    }
}
