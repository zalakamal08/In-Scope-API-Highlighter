package com.burpext.inscopeapi.logic;

import com.burpext.inscopeapi.model.ApiEntry;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class TextFileParser {

    public List<ApiEntry> parseFile(File file) throws Exception {
        List<ApiEntry> apis = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                // Split by whitespace
                String[] parts = line.split("\\s+");
                String method = "GET";
                String path;

                if (parts.length >= 2) {
                    method = parts[0].toUpperCase();
                    path = parts[1];
                } else {
                    path = parts[0];
                }

                // Cleanup path
                // Remove protocol if user pasted full URL
                path = path.replaceAll("^https?://[^/]+", "");
                // Ensure starts with /
                if (!path.startsWith("/")) {
                    path = "/" + path;
                }
                // Remove query params
                path = path.split("\\?")[0];

                apis.add(new ApiEntry(method, path));
            }
        }
        return apis;
    }
}
