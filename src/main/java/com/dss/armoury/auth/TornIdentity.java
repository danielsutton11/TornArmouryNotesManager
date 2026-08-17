package com.dss.armoury.auth;

/** Who the caller is, as resolved from their public Torn API key. */
public record TornIdentity(long userId, String name, Long factionId) {}
