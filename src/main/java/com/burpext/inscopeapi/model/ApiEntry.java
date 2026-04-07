package com.burpext.inscopeapi.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiEntry {
    private String method;
    private String path;

    public ApiEntry() {
    }

    public ApiEntry(String method, String path) {
        this.method = method != null ? method.toUpperCase() : "GET";
        this.path = path;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method != null ? method.toUpperCase() : "GET";
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ApiEntry apiEntry = (ApiEntry) o;
        return Objects.equals(method, apiEntry.method) && Objects.equals(path, apiEntry.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(method, path);
    }

    /**
     * String representation formatted for the Seen API set (e.g., "GET /api/v1")
     */
    public String toIdentifier() {
        return getMethod() + " " + getPath();
    }
}
