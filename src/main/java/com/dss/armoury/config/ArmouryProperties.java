package com.dss.armoury.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "armoury")
public class ArmouryProperties {

    private String armouryKey = "";
    private Long factionId;
    private boolean requireFactionMembership = true;
    private int identityCacheMinutes = 5;
    private String tornApiBase = "https://api.torn.com";
    private List<Category> categories = new ArrayList<>();

    public record Category(String id, String label, String colour) {}

    public String getArmouryKey() { return armouryKey; }
    public void setArmouryKey(String v) { this.armouryKey = v; }

    public Long getFactionId() { return factionId; }
    public void setFactionId(Long v) { this.factionId = v; }

    public boolean isRequireFactionMembership() { return requireFactionMembership; }
    public void setRequireFactionMembership(boolean v) { this.requireFactionMembership = v; }

    public int getIdentityCacheMinutes() { return identityCacheMinutes; }
    public void setIdentityCacheMinutes(int v) { this.identityCacheMinutes = v; }

    public String getTornApiBase() { return tornApiBase; }
    public void setTornApiBase(String v) { this.tornApiBase = v; }

    public List<Category> getCategories() { return categories; }
    public void setCategories(List<Category> v) { this.categories = v; }
}
