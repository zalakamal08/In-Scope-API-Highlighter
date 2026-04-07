package com.burpext.inscopeapi.logic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.burpext.inscopeapi.model.ApiEntry;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StateManager {

    private boolean isUniqueUrlEnabled = false;
    private boolean isCheckMethodEnabled = true;
    private String highlightColor = "green";
    private Set<String> seenApis = new HashSet<>();
    private List<ApiEntry> parsedApis = new ArrayList<>();

    private final ObjectMapper mapper = new ObjectMapper();
    private final File defaultStateFile;

    public StateManager() {
        defaultStateFile = new File(System.getProperty("user.home"), ".burp_api_highlighter_state.json");
    }

    public static class StateData {
        public boolean isUniqueUrlEnabled;
        public boolean isCheckMethodEnabled;
        public String highlightColor;
        public List<String> seenApis;
        public List<ApiEntry> parsedApis;
    }

    public void clear() {
        seenApis.clear();
        parsedApis.clear();
    }

    public boolean saveState(String customPath) {
        File fileToSave = customPath != null && !customPath.trim().isEmpty() ? new File(customPath.trim()) : defaultStateFile;
        try {
            StateData data = new StateData();
            data.isUniqueUrlEnabled = this.isUniqueUrlEnabled;
            data.isCheckMethodEnabled = this.isCheckMethodEnabled;
            data.highlightColor = this.highlightColor;
            data.seenApis = new ArrayList<>(this.seenApis);
            data.parsedApis = this.parsedApis;

            mapper.writerWithDefaultPrettyPrinter().writeValue(fileToSave, data);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean loadState(String customPath) {
        File fileToLoad = customPath != null && !customPath.trim().isEmpty() ? new File(customPath.trim()) : defaultStateFile;
        if (!fileToLoad.exists()) {
            return false;
        }

        try {
            StateData data = mapper.readValue(fileToLoad, StateData.class);
            this.isUniqueUrlEnabled = data.isUniqueUrlEnabled;
            this.isCheckMethodEnabled = data.isCheckMethodEnabled;
            this.highlightColor = data.highlightColor != null ? data.highlightColor : "green";
            this.seenApis = data.seenApis != null ? new HashSet<>(data.seenApis) : new HashSet<>();
            this.parsedApis = data.parsedApis != null ? data.parsedApis : new ArrayList<>();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public File getDefaultStateFile() {
        return defaultStateFile;
    }

    // Getters and Setters
    public boolean isUniqueUrlEnabled() {
        return isUniqueUrlEnabled;
    }

    public void setUniqueUrlEnabled(boolean uniqueUrlEnabled) {
        isUniqueUrlEnabled = uniqueUrlEnabled;
    }

    public boolean isCheckMethodEnabled() {
        return isCheckMethodEnabled;
    }

    public void setCheckMethodEnabled(boolean checkMethodEnabled) {
        isCheckMethodEnabled = checkMethodEnabled;
    }

    public String getHighlightColor() {
        return highlightColor;
    }

    public void setHighlightColor(String highlightColor) {
        this.highlightColor = highlightColor;
    }

    public Set<String> getSeenApis() {
        return seenApis;
    }

    public void addSeenApi(String identifier) {
        seenApis.add(identifier);
    }

    public List<ApiEntry> getParsedApis() {
        return parsedApis;
    }

    public void addParsedApis(List<ApiEntry> apis) {
        this.parsedApis.addAll(apis);
    }
}
