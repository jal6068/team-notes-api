package com.bluestaq.notes;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notes")
public class TeamApiKeyProperties {
    private String teamApiKeys = "";

    public String getTeamApiKeys() {
        return teamApiKeys;
    }

    public void setTeamApiKeys(String teamApiKeys) {
        this.teamApiKeys = teamApiKeys;
    }
}
