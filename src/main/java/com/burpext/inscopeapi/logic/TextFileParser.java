package com.burpext.inscopeapi.logic;

import com.burpext.inscopeapi.model.ApiEntry;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses endpoint lists from either a {@link File} or a raw {@link String}.
 *
 * <p>Each line may be in one of these formats (blank lines and {@code #} comments ignored):
 * <pre>
 *   GET  /api/v1/users
 *   POST /api/v1/login
 *   /api/v1/products          ← method defaults to GET
 *   https://host/api/v1/me    ← full URLs are stripped to just the path
 * </pre>
 */
public class TextFileParser {

    /** Parse from a file on disk. */
    public List<ApiEntry> parseFile(File file) throws Exception {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            return parseReader(br);
        }
    }

    /**
     * Parse from a raw string (e.g. text pasted directly into the UI).
     * Never throws — errors on individual lines are skipped silently.
     */
    public List<ApiEntry> parseText(String rawText) {
        if (rawText == null || rawText.isBlank()) return new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new StringReader(rawText))) {
            return parseReader(br);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    // ── Shared line-by-line logic ─────────────────────────────────────────────

    private List<ApiEntry> parseReader(BufferedReader br) throws IOException {
        List<ApiEntry> apis = new ArrayList<>();
        String line;

        while ((line = br.readLine()) != null) {
            line = line.trim();

            // Skip blanks and comment lines
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] parts = line.split("\\s+");
            String method;
            String path;

            if (parts.length >= 2) {
                // "GET /api/v1/users"  or  "POST https://host/api/..."
                method = parts[0].toUpperCase();
                path   = parts[1];
            } else {
                // Just a path or full URL
                method = "GET";
                path   = parts[0];
            }

            // Strip protocol + host if full URL was pasted
            path = path.replaceAll("^https?://[^/]+", "");
            // Ensure leading slash
            if (!path.startsWith("/")) path = "/" + path;
            // Strip query string
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);

            if (path.length() > 1) { // skip bare "/"
                apis.add(new ApiEntry(method, path));
            }
        }
        return apis;
    }
}
