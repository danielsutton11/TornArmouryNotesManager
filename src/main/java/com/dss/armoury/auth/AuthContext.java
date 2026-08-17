package com.dss.armoury.auth;

import com.dss.armoury.domain.Role;

/**
 * Per-request identity + permissions, attached by AuthInterceptor and read by
 * controllers. tenantId is the faction resolved from the armoury key; every
 * data access is scoped to it. factionBlocked means "valid armoury key, but this
 * caller is not a current member of that tenant's faction".
 */
public record AuthContext(
        Long tenantId,
        TornIdentity identity,   // null when the Torn key was missing/invalid
        Role role,
        boolean canWrite,
        boolean factionBlocked
) {
    public static final String ATTR = "armoury.authContext";

    public boolean isMember() {
        return identity != null && !factionBlocked;
    }

    public Long userId() { return identity == null ? null : identity.userId(); }
    public String name() { return identity == null ? null : identity.name(); }

    /** "Name [id]" for audit/updatedBy, or "unknown" if unidentified. */
    public String actorLabel() {
        if (identity == null) return "unknown";
        return identity.name() + " [" + identity.userId() + "]";
    }
}
