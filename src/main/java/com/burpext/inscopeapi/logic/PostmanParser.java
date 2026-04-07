package com.burpext.inscopeapi.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.burpext.inscopeapi.model.ApiEntry;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PostmanParser {

    private final ObjectMapper mapper = new ObjectMapper();

    public List<ApiEntry> parseCollection(File file) throws Exception {
        JsonNode root = mapper.readTree(file);
        List<ApiEntry> apis = new ArrayList<>();
        extractRecursively(root, apis);
        return apis;
    }

    private void extractRecursively(JsonNode node, List<ApiEntry> apis) {
        if (node.isArray()) {
            for (JsonNode item : node) {
                extractRecursively(item, apis);
            }
        } else if (node.isObject()) {
            if (node.has("request")) {
                JsonNode req = node.get("request");
                String method = "GET";
                if (req.has("method")) {
                    method = req.get("method").asText("GET");
                }

                String pathStr = "";
                JsonNode url = req.get("url");

                if (url != null && url.isObject() && url.has("path") && url.get("path").isArray()) {
                    StringBuilder pathBuilder = new StringBuilder("/");
                    for (JsonNode p : url.get("path")) {
                        if (pathBuilder.length() > 1) {
                            pathBuilder.append("/");
                        }
                        pathBuilder.append(p.asText());
                    }
                    pathStr = pathBuilder.toString();
                } else {
                    String rawUrl = "";
                    if (url != null && url.isTextual()) {
                        rawUrl = url.asText();
                    } else if (url != null && url.isObject() && url.has("raw")) {
                        rawUrl = url.get("raw").asText();
                    }

                    if (!rawUrl.isEmpty()) {
                        // Regex: Remove plain protocol http://domain
                        String temp = rawUrl.replaceAll("^https?://[^/]+", "");
                        // Remove {{vars}} at start
                        temp = temp.replaceAll("^\\{\\{.*?\\}\\}", "");
                        
                        if (!temp.startsWith("/")) {
                            temp = "/" + temp;
                        }
                        // Remove query params ?foo=bar
                        pathStr = temp.split("\\?")[0];
                    }
                }

                if (!pathStr.isEmpty()) {
                    apis.add(new ApiEntry(method, pathStr));
                }
            }

            if (node.has("item")) {
                extractRecursively(node.get("item"), apis);
            }
        }
    }
}
