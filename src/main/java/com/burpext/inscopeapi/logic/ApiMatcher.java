package com.burpext.inscopeapi.logic;

import com.burpext.inscopeapi.model.ApiEntry;
import java.util.List;

public class ApiMatcher {

    /**
     * Checks if a request method and path matches any imported APIs.
     *
     * @param requestMethod The HTTP request method.
     * @param requestPath   The HTTP request path.
     * @param parsedApis    The list of imported APIs.
     * @param checkMethod   Whether to check the HTTP method, or just the path.
     * @return True if it matches, otherwise false.
     */
    public boolean checkMatch(String requestMethod, String requestPath, List<ApiEntry> parsedApis, boolean checkMethod) {
        String reqRawClean = requestPath.endsWith("/") ? requestPath.substring(0, requestPath.length() - 1) : requestPath;
        if (reqRawClean.isEmpty()) {
            reqRawClean = "/";
        }

        for (ApiEntry api : parsedApis) {
            String apiPathClean = api.getPath().endsWith("/") ? api.getPath().substring(0, api.getPath().length() - 1) : api.getPath();
            if (apiPathClean.isEmpty()) {
                apiPathClean = "/";
            }

            if (reqRawClean.equals(apiPathClean)) {
                if (!checkMethod || requestMethod.equalsIgnoreCase(api.getMethod())) {
                    return true;
                }
            }
        }

        return false;
    }
}
