package com.burpext.inscopeapi;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import com.burpext.inscopeapi.logic.StateManager;
import com.burpext.inscopeapi.ui.MainPanel;

/**
 * Burp Suite extension entry point for In-Scope API Highlighter.
 */
public class InScopeApiHighlighter implements BurpExtension {

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("In-Scope API Highlighter");
        api.logging().logToOutput("In-Scope API Highlighter loaded successfully.");
        api.logging().logToOutput("Features: Postman Collection loader, Text File loader, In-Scope Highlighting");

        StateManager stateManager = new StateManager();
        MainPanel mainPanel = new MainPanel(api, stateManager);

        // Register the UI tab
        api.userInterface().registerSuiteTab("Postman Analyzer", mainPanel.getPanel());

        // Register Proxy handler  → highlights matching requests in Proxy history
        api.proxy().registerRequestHandler(mainPanel);

        // Register global HTTP handler → counts matches from Repeater, Intruder, Scanner, etc.
        api.http().registerHttpHandler(mainPanel);
    }
}
