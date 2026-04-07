package com.burpext.inscopeapi.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.HighlightColor;
import burp.api.montoya.proxy.http.InterceptedRequest;
import burp.api.montoya.proxy.http.ProxyRequestHandler;
import burp.api.montoya.proxy.http.ProxyRequestReceivedAction;
import burp.api.montoya.proxy.http.ProxyRequestToBeSentAction;
import com.burpext.inscopeapi.logic.ApiMatcher;
import com.burpext.inscopeapi.logic.StateManager;

import javax.swing.*;
import java.awt.*;

public class MainPanel implements ProxyRequestHandler {
    private final JPanel mainPanel;
    private final StateManager state;
    private final LogPanel logPanel;
    private final ApiTablePanel tablePanel;
    private final ControlPanel controlPanel;
    private final MontoyaApi api;
    private final ApiMatcher matcher;

    public MainPanel(MontoyaApi api, StateManager state) {
        this.api = api;
        this.state = state;
        this.matcher = new ApiMatcher();

        mainPanel = new JPanel(new BorderLayout());

        logPanel = new LogPanel(api.logging());
        tablePanel = new ApiTablePanel(state, logPanel);
        controlPanel = new ControlPanel(state, logPanel, tablePanel);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tablePanel.getComponent(), logPanel.getComponent());
        splitPane.setDividerLocation(300);
        splitPane.setResizeWeight(0.6);

        mainPanel.add(controlPanel.getComponent(), BorderLayout.NORTH);
        mainPanel.add(splitPane, BorderLayout.CENTER);
        
        // Try auto load on startup
        if (state.loadState(null)) {
            controlPanel.restoreUiFromState();
            logPanel.log("[AUTO-LOAD] State loaded successfully.");
        } else {
            logPanel.log("[INFO] No previous state to restore.");
        }
    }

    public Component getPanel() {
        return mainPanel;
    }

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest interceptedRequest) {
        String urlStr = interceptedRequest.url();
        
        // Check scope
        if (!api.scope().isInScope(urlStr)) {
            return ProxyRequestReceivedAction.continueWith(interceptedRequest);
        }

        String method = interceptedRequest.method();
        String path = interceptedRequest.path();

        if (matcher.checkMatch(method, path, state.getParsedApis(), state.isCheckMethodEnabled())) {
            String identifier = method + " " + path;

            if (state.isUniqueUrlEnabled()) {
                if (state.getSeenApis().contains(identifier)) {
                    return ProxyRequestReceivedAction.continueWith(interceptedRequest);
                }
                state.addSeenApi(identifier);
            }

            HighlightColor color = HighlightColor.GREEN;
            try {
                color = HighlightColor.valueOf(state.getHighlightColor().toUpperCase());
            } catch (Exception ignored) {}

            logPanel.log("[MATCH] Highlighted (" + state.getHighlightColor() + "): " + identifier);
            
            burp.api.montoya.core.Annotations annotations = burp.api.montoya.core.Annotations.annotations(color);
            return ProxyRequestReceivedAction.continueWith(interceptedRequest, annotations);
        }

        return ProxyRequestReceivedAction.continueWith(interceptedRequest);
    }
    
    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest interceptedRequest) {
        return ProxyRequestToBeSentAction.continueWith(interceptedRequest);
    }
}
