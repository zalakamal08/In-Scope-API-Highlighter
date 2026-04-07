package com.burpext.inscopeapi.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Objects;

/**
 * Represents a single imported API endpoint (method + path).
 * The optional {@code tested} flag allows the analyst to mark entries during a test session.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiEntry {
    private String method;
    private String path;
    /** Transient "tested" flag — persisted in state so it survives Save/Load. */
    private boolean tested = false;

    public ApiEntry() {
    }

    public ApiEntry(String method, String path) {
        this.method = method != null ? method.toUpperCase() : "GET";
        this.path = path;
    }

    public String getMethod() { return method; }

    public void setMethod(String method) {
        this.method = method != null ? method.toUpperCase() : "GET";
    }

    public String getPath() { return path; }

    public void setPath(String path) { this.path = path; }

    public boolean isTested() { return tested; }

    public void setTested(boolean tested) { this.tested = tested; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ApiEntry apiEntry = (ApiEntry) o;
        return Objects.equals(method, apiEntry.method) && Objects.equals(path, apiEntry.path);
    }

    @Override
    public int hashCode() { return Objects.hash(method, path); }

    /** Returns {@code "GET /api/v1/user"} — used as the key for the seen-set. */
    public String toIdentifier() { return getMethod() + " " + getPath(); }
}
