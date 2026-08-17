package com.dss.armoury.domain;

/**
 * READONLY is implied by the absence of an access row and is never persisted;
 * only COUNCIL and LEADERSHIP are stored in the access table.
 */
public enum Role {
    READONLY, COUNCIL, LEADERSHIP;

    public boolean canWrite() {
        return this == COUNCIL || this == LEADERSHIP;
    }

    public String apiValue() {
        return name().toLowerCase();
    }
}
