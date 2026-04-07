package com.burpext.inscopeapi.logic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.burpext.inscopeapi.model.ApiEntry;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Central state container for the extension.
 *
 * <p>Thread-safety notes:
 * <ul>
 *   <li>{@link #parsedApis} — uses {@code CopyOnWriteArrayList} so the proxy
 *       handler thread can iterate while the EDT adds/removes rows.</li>
 *   <li>{@link #seenApis}   — backed by a {@code ConcurrentHashMap} key-set.</li>
 *   <li>{@link #matchedCount} — {@code AtomicInteger} for lock-free increments.</li>
 * </ul>
 */
public class StateManager {

    // ── User preferences ─────────────────────────────────────────────────────
    private volatile boolean isUniqueUrlEnabled = false;
    private volatile boolean isCheckMethodEnabled = true;
    private volatile String  highlightColor = "green";

    // ── Runtime state (thread-safe collections) ───────────────────────────────
    private final List<ApiEntry> parsedApis  = new CopyOnWriteArrayList<>();
    private final Set<String>    seenApis    = ConcurrentHashMap.newKeySet();
    private final AtomicInteger  matchedCount = new AtomicInteger(0);

    // ── Persistence ──────────────────────────────────────────────────────────
    private final ObjectMapper mapper = new ObjectMapper();
    private final File defaultStateFile;

    public StateManager() {
        defaultStateFile = new File(System.getProperty("user.home"), ".burp_api_highlighter_state.json");
    }

    // ── Jackson DTO ──────────────────────────────────────────────────────────

    /** Plain POJO used only for JSON serialisation / deserialisation. */
    public static class StateData {
        public boolean       isUniqueUrlEnabled;
        public boolean       isCheckMethodEnabled;
        public String        highlightColor;
        public List<String>  seenApis;
        public List<ApiEntry> parsedApis;
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    /** Clear all runtime state (called on "Reset All"). */
    public void clear() {
        parsedApis.clear();
        seenApis.clear();
        matchedCount.set(0);
    }

    // ── Persistence ──────────────────────────────────────────────────────────

    public boolean saveState(String customPath) {
        File target = resolveFile(customPath);
        try {
            StateData data = new StateData();
            data.isUniqueUrlEnabled  = this.isUniqueUrlEnabled;
            data.isCheckMethodEnabled = this.isCheckMethodEnabled;
            data.highlightColor      = this.highlightColor;
            data.seenApis            = new ArrayList<>(this.seenApis);
            data.parsedApis          = new ArrayList<>(this.parsedApis);
            mapper.writerWithDefaultPrettyPrinter().writeValue(target, data);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean loadState(String customPath) {
        File source = resolveFile(customPath);
        if (!source.exists()) return false;
        try {
            StateData data = mapper.readValue(source, StateData.class);
            this.isUniqueUrlEnabled  = data.isUniqueUrlEnabled;
            this.isCheckMethodEnabled = data.isCheckMethodEnabled;
            this.highlightColor = data.highlightColor != null ? data.highlightColor : "green";

            parsedApis.clear();
            if (data.parsedApis != null) parsedApis.addAll(data.parsedApis);

            seenApis.clear();
            if (data.seenApis != null) seenApis.addAll(data.seenApis);

            matchedCount.set(seenApis.size());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private File resolveFile(String customPath) {
        return (customPath != null && !customPath.trim().isEmpty())
                ? new File(customPath.trim())
                : defaultStateFile;
    }

    // ── Match-count helpers ───────────────────────────────────────────────────

    /** Increment the lifetime matched-request counter and return the new total. */
    public int incrementMatchedCount() { return matchedCount.incrementAndGet(); }

    public int getMatchedCount() { return matchedCount.get(); }

    public void resetMatchedCount() { matchedCount.set(0); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public boolean isUniqueUrlEnabled()           { return isUniqueUrlEnabled; }
    public void setUniqueUrlEnabled(boolean v)    { isUniqueUrlEnabled = v; }

    public boolean isCheckMethodEnabled()          { return isCheckMethodEnabled; }
    public void setCheckMethodEnabled(boolean v)  { isCheckMethodEnabled = v; }

    public String getHighlightColor()              { return highlightColor; }
    public void setHighlightColor(String color)   { this.highlightColor = color; }

    public List<ApiEntry> getParsedApis()          { return parsedApis; }
    public void addParsedApis(List<ApiEntry> apis) { parsedApis.addAll(apis); }

    public Set<String> getSeenApis()               { return seenApis; }
    public void addSeenApi(String id)              { seenApis.add(id); }

    public File getDefaultStateFile()              { return defaultStateFile; }
}
