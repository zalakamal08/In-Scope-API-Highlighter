package com.burpext.inscopeapi.logic;

import com.burpext.inscopeapi.model.ApiEntry;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Matches an incoming request path against the list of imported API templates.
 *
 * <p>Matching rules:
 * <ul>
 *   <li>Query strings are stripped before comparison.</li>
 *   <li>Trailing slashes are normalised.</li>
 *   <li>Path-parameter placeholders are treated as wildcards:
 *       {@code {userId}} (Postman/OpenAPI) and {@code :userId} (Express style)
 *       each match any single path segment.</li>
 * </ul>
 */
public class ApiMatcher {

    /**
     * Returns {@code true} if the request matches any imported API definition.
     *
     * @param requestMethod HTTP method (e.g. "GET").
     * @param rawRequestPath  Full path possibly including query string (e.g. "/api/v1/user?page=1").
     * @param parsedApis      The imported API list from state.
     * @param checkMethod     Whether HTTP method must also match.
     */
    public boolean checkMatch(String requestMethod,
                              String rawRequestPath,
                              List<ApiEntry> parsedApis,
                              boolean checkMethod) {

        String requestPath = stripQueryString(rawRequestPath);
        requestPath = normalizePath(requestPath);

        for (ApiEntry api : parsedApis) {
            if (checkMethod && !requestMethod.equalsIgnoreCase(api.getMethod())) {
                continue; // method mismatch — skip early
            }

            String apiPath = normalizePath(api.getPath());
            Pattern pattern = buildPattern(apiPath);

            if (pattern.matcher(requestPath).matches()) {
                return true;
            }
        }
        return false;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Remove {@code ?foo=bar} suffix. */
    private String stripQueryString(String path) {
        if (path == null) return "/";
        int idx = path.indexOf('?');
        return idx >= 0 ? path.substring(0, idx) : path;
    }

    /** Normalise trailing slash; ensure leading slash. */
    private String normalizePath(String path) {
        if (path == null || path.isEmpty()) return "/";
        if (!path.startsWith("/")) path = "/" + path;
        // Strip trailing slash (unless root)
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    /**
     * Convert a path template into a compiled regex pattern.
     * <ul>
     *   <li>{@code {param}} → {@code [^/]+}</li>
     *   <li>{@code :param}  → {@code [^/]+}</li>
     *   <li>Literal segments are {@link Pattern#quote quoted}.</li>
     * </ul>
     */
    private Pattern buildPattern(String apiPath) {
        String[] segments = apiPath.split("/", -1);
        
        // Allow loose prefix matching (e.g. gateway prefixes not in the API list).
        // Instead of anchoring to the start (^), we allow any prefix (.*).
        StringBuilder regex = new StringBuilder(".*");

        for (int i = 0; i < segments.length; i++) {
            String seg = segments[i];
            
            // split() on a string starting with "/" puts an empty string at index 0.
            if (i == 0 && seg.isEmpty()) {
                continue;
            }
            
            regex.append("/");

            if (seg.startsWith("{") && seg.endsWith("}")) {
                // Postman / OpenAPI style: {userId}
                regex.append("[^/]+");
            } else if (seg.startsWith(":") && seg.length() > 1) {
                // Express / route style: :userId
                regex.append("[^/]+");
            } else {
                regex.append(Pattern.quote(seg));
            }
        }
        regex.append("$");
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE);
    }
}
