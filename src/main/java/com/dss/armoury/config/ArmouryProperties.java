package com.dss.armoury.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "armoury")
public class ArmouryProperties {

    /** Master key for /api/admin/** (tenant management). Only you hold this. */
    private String adminKey = "";

    /** When true, reads are refused to callers not in the tenant's faction. */
    private boolean requireFactionMembership = true;

    private int identityCacheMinutes = 5;
    private String tornApiBase = "https://api.torn.com";

    /** Ownership categories are shared across all factions in the family. */
    private List<Category> categories = new ArrayList<>();

    public record Category(String id, String label, String colour) {}

    public String getAdminKey() { return adminKey; }
    public void setAdminKey(String v) { this.adminKey = v; }

    public boolean isRequireFactionMembership() { return requireFactionMembership; }
    public void setRequireFactionMembership(boolean v) { this.requireFactionMembership = v; }

    public int getIdentityCacheMinutes() { return identityCacheMinutes; }
    public void setIdentityCacheMinutes(int v) { this.identityCacheMinutes = v; }

    public String getTornApiBase() { return tornApiBase; }
    public void setTornApiBase(String v) { this.tornApiBase = v; }

    public List<Category> getCategories() { return categories; }
    public void setCategories(List<Category> v) { this.categories = v; }
}
