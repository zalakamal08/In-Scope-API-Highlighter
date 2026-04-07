package com.burpext.inscopeapi.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.Annotations;
import burp.api.montoya.core.HighlightColor;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.handler.ResponseReceivedAction;
import burp.api.montoya.proxy.http.InterceptedRequest;
import burp.api.montoya.proxy.http.ProxyRequestHandler;
import burp.api.montoya.proxy.http.ProxyRequestReceivedAction;
import burp.api.montoya.proxy.http.ProxyRequestToBeSentAction;
import com.burpext.inscopeapi.logic.ApiMatcher;
import com.burpext.inscopeapi.logic.StateManager;

import javax.swing.*;
import java.awt.*;

/**
 * Root panel for the "Postman Analyzer" Burp tab.
 *
 * <p>Implements <em>two</em> Burp handler interfaces so that every request
 * — regardless of the originating tool — is evaluated against the imported
 * API list:
 *
 * <ul>
 *   <li>{@link ProxyRequestHandler} — intercepts Proxy history traffic and
 *       sets a coloured highlight annotation on the Proxy history row.</li>
 *   <li>{@link HttpHandler} — intercepts traffic from <strong>all other tools</strong>
 *       (Repeater, Intruder, Scanner, Sequencer, Extensions …) and updates the
 *       match counter + log. Proxy requests are intentionally skipped here to
 *       avoid double-counting.</li>
 * </ul>
 *
 * Both delegates call the shared {@link #processRequest} method which handles
 * scope checking, deduplication, and counter updates on the EDT.
 */
public class MainPanel implements ProxyRequestHandler, HttpHandler {

    private final JPanel        mainPanel;
    private final StateManager  state;
    private final MontoyaApi    api;
    private final ApiMatcher    matcher;

    private final LogPanel     logPanel;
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

        // Auto-load previous session
        if (state.loadState(null)) {
            controlPanel.restoreUiFromState();
            logPanel.log("[AUTO-LOAD] Previous session restored.");
        } else {
            logPanel.log("[INFO] No previous state found — ready to import APIs.");
        }
    }

    public Component getPanel() { return mainPanel; }

    // ── ProxyRequestHandler ───────────────────────────────────────────────────
    // Handles Proxy traffic specifically so we can set the highlight annotation
    // on the Proxy history row.

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest req) {
        MatchResult result = processRequest(req.url(), req.method(), req.path(), "Proxy");
        if (result.matched) {
            return ProxyRequestReceivedAction.continueWith(req, Annotations.annotations(result.color));
        }
        return ProxyRequestReceivedAction.continueWith(req);
    }

    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest req) {
        // Nothing to do after the user approves — highlighting already applied.
        return ProxyRequestToBeSentAction.continueWith(req);
    }

    // ── HttpHandler ───────────────────────────────────────────────────────────
    // Catches all other tools: Repeater, Intruder, Scanner, Sequencer, etc.
    // Proxy requests are explicitly skipped to avoid double-counting.

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent req) {
        // Skip Proxy — already handled and counted by ProxyRequestHandler above.
        if (req.toolSource().isFromTool(ToolType.PROXY)) {
            return RequestToBeSentAction.continueWith(req);
        }
        String toolName = req.toolSource().toolType().name(); // e.g. "REPEATER", "INTRUDER"
        processRequest(req.url(), req.method(), req.path(), toolName);
        // Non-proxy tools don't have a "proxy history" row to highlight,
        // but the match is counted and logged.
        return RequestToBeSentAction.continueWith(req);
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived res) {
        // Reserved for future response-code tracking (P2 feature).
        return ResponseReceivedAction.continueWith(res);
    }

    // ── Shared matching logic ─────────────────────────────────────────────────

    /**
     * Core request evaluation used by both handler interfaces.
     *
     * @param url      Full URL string (used for scope check).
     * @param method   HTTP method (GET, POST, …).
     * @param rawPath  Path that may include a query string — stripped internally.
     * @param toolName Human-readable tool label for the log entry.
     * @return {@link MatchResult} indicating whether a match occurred and which colour to use.
     */
    private MatchResult processRequest(String url, String method, String rawPath, String toolName) {
        // 1. Scope gate
        if (!api.scope().isInScope(url)) return MatchResult.NO_MATCH;

        // 2. Path match (query string stripped inside ApiMatcher)
        if (!matcher.checkMatch(method, rawPath, state.getParsedApis(), state.isCheckMethodEnabled())) {
            return MatchResult.NO_MATCH;
        }

        String cleanPath  = stripQuery(rawPath);
        String identifier = method + " " + cleanPath;

        // 3. Unique-filter
        if (state.isUniqueUrlEnabled() && state.getSeenApis().contains(identifier)) {
            return MatchResult.NO_MATCH;
        }
        state.addSeenApi(identifier);

        // 4. Resolve colour and update counter
        HighlightColor color = resolveColor(state.getHighlightColor());
        int total = state.incrementMatchedCount();

        // 5. Push UI update back to the EDT
        final String logLine = String.format("[MATCH:%s] %s → highlighted %s", toolName, identifier, color.name());
        SwingUtilities.invokeLater(() -> {
            controlPanel.onMatchNotification(total);
            logPanel.log(logLine);
        });

        return new MatchResult(true, color);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static String stripQuery(String path) {
        int idx = path.indexOf('?');
        return idx >= 0 ? path.substring(0, idx) : path;
    }

    private static HighlightColor resolveColor(String token) {
        try {
            return HighlightColor.valueOf(token.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return HighlightColor.GREEN;
        }
    }

    // ── Value object ──────────────────────────────────────────────────────────

    private static final class MatchResult {
        static final MatchResult NO_MATCH = new MatchResult(false, HighlightColor.GREEN);

        final boolean      matched;
        final HighlightColor color;

        MatchResult(boolean matched, HighlightColor color) {
            this.matched = matched;
            this.color   = color;
        }
    }
}
