package com.burpext.inscopeapi.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.HighlightColor;
import burp.api.montoya.proxy.http.InterceptedRequest;
import burp.api.montoya.proxy.http.ProxyRequestHandler;
import burp.api.montoya.proxy.http.ProxyRequestReceivedAction;
import burp.api.montoya.proxy.http.ProxyRequestToBeSentAction;
import burp.api.montoya.core.Annotations;
import com.burpext.inscopeapi.logic.ApiMatcher;
import com.burpext.inscopeapi.logic.StateManager;

import javax.swing.*;
import java.awt.*;

/**
 * Root panel for the "Postman Analyzer" Burp tab.
 *
 * <p>Also implements {@link ProxyRequestHandler} to intercept Proxy traffic
 * inline — every request that is in Burp scope and matches an imported API
 * is highlighted via Montoya {@link Annotations}.
 */
public class MainPanel implements ProxyRequestHandler {

    private final JPanel        mainPanel;
    private final StateManager  state;
    private final MontoyaApi    api;
    private final ApiMatcher    matcher;

    // Sub-panels (kept as fields so we can call methods on them from the handler)
    private final LogPanel      logPanel;
    private final ApiTablePanel tablePanel;
    private final ControlPanel  controlPanel;

    public MainPanel(MontoyaApi api, StateManager state) {
        this.api     = api;
        this.state   = state;
        this.matcher = new ApiMatcher();

        mainPanel = new JPanel(new BorderLayout());

        logPanel     = new LogPanel(api.logging());
        tablePanel   = new ApiTablePanel(state, logPanel);
        controlPanel = new ControlPanel(state, logPanel, tablePanel);

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                tablePanel.getComponent(),
                logPanel.getComponent());
        split.setDividerLocation(300);
        split.setResizeWeight(0.65);

        mainPanel.add(controlPanel.getComponent(), BorderLayout.NORTH);
        mainPanel.add(split, BorderLayout.CENTER);

        // Auto-load previous session on startup
        if (state.loadState(null)) {
            controlPanel.restoreUiFromState();
            logPanel.log("[AUTO-LOAD] Previous session restored.");
        } else {
            logPanel.log("[INFO] No previous state found — ready to import APIs.");
        }
    }

    public Component getPanel() { return mainPanel; }

    // ── ProxyRequestHandler ───────────────────────────────────────────────────

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest req) {
        // 1. Scope gate — only process in-scope targets
        String url = req.url();
        if (!api.scope().isInScope(url)) {
            return ProxyRequestReceivedAction.continueWith(req);
        }

        String method = req.method();
        String path   = req.path(); // may include query string — ApiMatcher strips it

        // 2. Match against imported APIs
        if (matcher.checkMatch(method, path, state.getParsedApis(), state.isCheckMethodEnabled())) {

            String identifier = method + " " + stripQuery(path);

            // 3. Unique-filter: skip if already seen and unique mode is on
            if (state.isUniqueUrlEnabled()) {
                if (state.getSeenApis().contains(identifier)) {
                    return ProxyRequestReceivedAction.continueWith(req);
                }
            }
            state.addSeenApi(identifier);

            // 4. Resolve highlight colour
            HighlightColor color = resolveHighlightColor(state.getHighlightColor());

            // 5. Increment match counter and notify the UI (must be on EDT)
            int total = state.incrementMatchedCount();
            SwingUtilities.invokeLater(() -> {
                controlPanel.onMatchNotification(total);
                logPanel.log("[MATCH] " + identifier + " → highlighted " + color.name());
            });

            return ProxyRequestReceivedAction.continueWith(req, Annotations.annotations(color));
        }

        return ProxyRequestReceivedAction.continueWith(req);
    }

    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest req) {
        // Nothing to do here — we highlight on receipt, not on send.
        return ProxyRequestToBeSentAction.continueWith(req);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Strip query string from a path for clean display in the log. */
    private static String stripQuery(String path) {
        int idx = path.indexOf('?');
        return idx >= 0 ? path.substring(0, idx) : path;
    }

    /**
     * Safely map a stored colour token (e.g. {@code "pink"}) to a
     * {@link HighlightColor} constant, falling back to {@code GREEN}.
     */
    private static HighlightColor resolveHighlightColor(String token) {
        try {
            return HighlightColor.valueOf(token.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return HighlightColor.GREEN;
        }
    }
}
