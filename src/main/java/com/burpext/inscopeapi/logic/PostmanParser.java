package com.burpext.inscopeapi.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.burpext.inscopeapi.model.ApiEntry;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses Postman Collection v2 / v2.1 JSON files into {@link ApiEntry} objects.
 *
 * <p>Handles both common request formats:
 * <ul>
 *   <li><b>Object form</b>: {@code "request": { "method": "GET", "url": {...} }} — standard v2.1</li>
 *   <li><b>String form</b>: {@code "request": "https://api.example.com/v1/users"} — some v2 exports</li>
 * </ul>
 */
public class PostmanParser {

    private final ObjectMapper mapper = new ObjectMapper();

    public List<ApiEntry> parseCollection(File file) throws Exception {
        JsonNode root = mapper.readTree(file);
        List<ApiEntry> apis = new ArrayList<>();
        extractRecursively(root, apis);
        return apis;
    }

    // ── Recursive visitor ─────────────────────────────────────────────────────

    private void extractRecursively(JsonNode node, List<ApiEntry> apis) {
        if (node.isArray()) {
            for (JsonNode item : node) {
                extractRecursively(item, apis);
            }
            return;
        }

        if (!node.isObject()) return;

        // ── Parse "request" node if present ──────────────────────────────────
        if (node.has("request")) {
            JsonNode req = node.get("request");

            if (req.isTextual()) {
                // String-form: "request": "https://api.example.com/v1/users"
                // Some older Postman v2 exports use this shorthand; default method to GET.
                String path = extractPathFromRawUrl(req.asText());
                if (!path.isEmpty()) {
                    apis.add(new ApiEntry("GET", path));
                }

            } else if (req.isObject()) {
                // Object-form: standard v2.1
                String method = req.has("method") ? req.get("method").asText("GET") : "GET";
                String pathStr = extractPathFromUrlNode(req.get("url"));
                if (!pathStr.isEmpty()) {
                    apis.add(new ApiEntry(method, pathStr));
                }
            }
            // If req is neither textual nor object (null, boolean, etc.) — skip silently.
        }

        // ── Recurse into "item" arrays (folders / sub-folders) ───────────────
        if (node.has("item")) {
            extractRecursively(node.get("item"), apis);
        }
    }

    // ── URL extraction helpers ────────────────────────────────────────────────

    /**
     * Extracts the path from a Postman {@code url} node, which may be:
     * <ul>
     *   <li>An object with a {@code path} array: {@code ["api","v1","users"]}</li>
     *   <li>An object with a {@code raw} string: {@code "https://{{host}}/api/v1"}</li>
     *   <li>A plain string URL.</li>
     * </ul>
     */
    private String extractPathFromUrlNode(JsonNode url) {
        if (url == null) return "";

        // Preferred: structured path array ["api","v1","users"] → /api/v1/users
        if (url.isObject() && url.has("path") && url.get("path").isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode segment : url.get("path")) {
                sb.append("/").append(segment.asText());
            }
            return sb.length() > 0 ? sb.toString() : "/";
        }

        // Fallback: raw URL string
        String rawUrl = "";
        if (url.isTextual()) {
            rawUrl = url.asText();
        } else if (url.isObject() && url.has("raw")) {
            rawUrl = url.get("raw").asText();
        }

        return extractPathFromRawUrl(rawUrl);
    }

    /**
     * Extracts just the path portion from a full URL string, stripping:
     * <ol>
     *   <li>Protocol + host: {@code https://example.com}</li>
     *   <li>Leading Postman variables: {@code {{baseUrl}}}</li>
     *   <li>Query parameters: {@code ?page=1&limit=20}</li>
     * </ol>
     */
    private String extractPathFromRawUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return "";

        // 1. Strip protocol://host
        String path = rawUrl.replaceAll("^https?://[^/]+", "");
        // 2. Strip leading {{variable}} placeholders (e.g. {{baseUrl}}/api/v1)
        path = path.replaceAll("^\\{\\{[^}]*\\}\\}", "");
        // 3. Ensure leading slash
        if (!path.startsWith("/")) path = "/" + path;
        // 4. Strip query string
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);

        return path.equals("/") ? "" : path; // don't add bare root "/" as an entry
    }
}
