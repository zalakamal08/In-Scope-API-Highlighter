package com.burpext.inscopeapi.ui;

import com.burpext.inscopeapi.logic.PostmanParser;
import com.burpext.inscopeapi.logic.StateManager;
import com.burpext.inscopeapi.logic.TextFileParser;
import com.burpext.inscopeapi.model.ApiEntry;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Top-most control strip — buttons, toggles, and status labels.
 *
 * <p>Rows:
 * <ol>
 *   <li>Import buttons + status labels (Total loaded / Matched count).</li>
 *   <li>Unique-highlight toggle · Check-Method toggle · Colour picker.</li>
 *   <li>State file path + Save / Load / Export Matched.</li>
 * </ol>
 */
public class ControlPanel {

    private final JPanel        panel;
    private final StateManager  state;
    private final LogPanel      logPanel;
    private final ApiTablePanel apiTablePanel;

    private JLabel       lblStatus;
    private JLabel       lblMatchedCount;
    private JCheckBox    cbUnique;
    private JCheckBox    cbCheckMethod;
    private JComboBox<String> colorCombo;
    private JTextField   statePathField;

    /** Display-name → Burp highlight color token (order preserved). */
    private static final Map<String, String> HIGHLIGHT_COLORS = new LinkedHashMap<>();
    static {
        HIGHLIGHT_COLORS.put("Classic Green",   "green");
        HIGHLIGHT_COLORS.put("Ocean Teal",      "cyan");
        HIGHLIGHT_COLORS.put("Sunset Orange",   "orange");
        HIGHLIGHT_COLORS.put("Royal Magenta",   "magenta");
        HIGHLIGHT_COLORS.put("Soft Pink",       "pink");
    }

    public ControlPanel(StateManager state, LogPanel logPanel, ApiTablePanel apiTablePanel) {
        this.state         = state;
        this.logPanel      = logPanel;
        this.apiTablePanel = apiTablePanel;

        panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        buildRow1();
        buildRow2();
        buildRow3();
    }

    public Component getComponent() { return panel; }

    // ── Row builders ─────────────────────────────────────────────────────────

    private void buildRow1() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        JButton btnLoad = styledButton("Load Postman Collection", Font.BOLD);
        btnLoad.setToolTipText("Import a Postman Collection v2 / v2.1 JSON file");
        btnLoad.addActionListener(e -> loadCollection());

        JButton btnText = styledButton("Import Text File", Font.BOLD);
        btnText.setToolTipText("Import a plain-text file with one endpoint per line (METHOD /path)");
        btnText.addActionListener(e -> loadTextFile());

        JButton btnPaste = styledButton("Paste Endpoints", Font.BOLD);
        btnPaste.setToolTipText("Paste a list of endpoints directly — no file needed");
        btnPaste.setForeground(new Color(0, 110, 60));
        btnPaste.addActionListener(e -> pasteEndpoints());

        JButton btnReset = styledButton("Reset All", Font.BOLD);
        btnReset.setForeground(Color.RED);
        btnReset.addActionListener(e -> resetState());

        lblStatus = new JLabel("Status: Waiting for input…");
        lblStatus.setForeground(Color.GRAY);

        lblMatchedCount = new JLabel("Matched: 0");
        lblMatchedCount.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblMatchedCount.setForeground(new Color(0, 90, 180));

        row.add(btnLoad);
        row.add(btnText);
        row.add(btnPaste);
        row.add(btnReset);
        row.add(Box.createHorizontalStrut(16));
        row.add(lblStatus);
        row.add(Box.createHorizontalStrut(16));
        row.add(lblMatchedCount);

        panel.add(row);
    }

    private void buildRow2() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        cbUnique = new JCheckBox("Unique Highlight Only");
        cbUnique.setToolTipText("Each endpoint is highlighted at most once per session.");
        cbUnique.addActionListener(e -> {
            state.setUniqueUrlEnabled(cbUnique.isSelected());
            logPanel.log("Unique filter: " + state.isUniqueUrlEnabled());
        });

        cbCheckMethod = new JCheckBox("Check Method", true);
        cbCheckMethod.setToolTipText("When disabled, only the path is checked — method is ignored.");
        cbCheckMethod.addActionListener(e -> {
            state.setCheckMethodEnabled(cbCheckMethod.isSelected());
            logPanel.log("Check Method: " + state.isCheckMethodEnabled());
        });

        JLabel colorLbl = new JLabel("Highlight Color:");
        colorLbl.setFont(new Font("SansSerif", Font.BOLD, 12));

        colorCombo = new JComboBox<>(HIGHLIGHT_COLORS.keySet().toArray(new String[0]));
        colorCombo.addActionListener(e -> {
            String name  = (String) colorCombo.getSelectedItem();
            String token = HIGHLIGHT_COLORS.getOrDefault(name, "green");
            state.setHighlightColor(token);
            logPanel.log("Highlight colour → " + name + " (" + token + ")");
        });

        row.add(cbUnique);
        row.add(cbCheckMethod);
        row.add(Box.createHorizontalStrut(16));
        row.add(colorLbl);
        row.add(colorCombo);

        panel.add(row);
    }

    private void buildRow3() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        JLabel pathLbl = new JLabel("State File:");
        pathLbl.setFont(new Font("SansSerif", Font.BOLD, 12));

        statePathField = new JTextField(state.getDefaultStateFile().getAbsolutePath(), 38);
        statePathField.setFont(new Font("Monospaced", Font.PLAIN, 11));

        JButton btnBrowse = styledButton("Browse…", Font.PLAIN);
        btnBrowse.addActionListener(e -> browseStatePath());

        JButton btnSave = styledButton("Save State", Font.BOLD);
        btnSave.setForeground(Color.BLUE);
        btnSave.addActionListener(e -> saveState());

        JButton btnLoad = styledButton("Load State", Font.BOLD);
        btnLoad.setForeground(Color.BLUE);
        btnLoad.addActionListener(e -> loadState());

        JButton btnExport = styledButton("Export Matched", Font.BOLD);
        btnExport.setForeground(new Color(100, 0, 150));
        btnExport.setToolTipText("Save the list of matched (seen) endpoints to a text file.");
        btnExport.addActionListener(e -> exportMatched());

        row.add(pathLbl);
        row.add(statePathField);
        row.add(btnBrowse);
        row.add(Box.createHorizontalStrut(8));
        row.add(btnSave);
        row.add(btnLoad);
        row.add(Box.createHorizontalStrut(8));
        row.add(btnExport);

        panel.add(row);
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /** Restore all UI widgets from the current state (call after loadState). */
    public void restoreUiFromState() {
        cbUnique.setSelected(state.isUniqueUrlEnabled());
        cbCheckMethod.setSelected(state.isCheckMethodEnabled());

        for (Map.Entry<String, String> e : HIGHLIGHT_COLORS.entrySet()) {
            if (e.getValue().equals(state.getHighlightColor())) {
                colorCombo.setSelectedItem(e.getKey());
                break;
            }
        }

        apiTablePanel.refreshTable();

        int total = state.getParsedApis().size();
        int seen  = state.getSeenApis().size();
        if (total > 0 || seen > 0) {
            setStatus(String.format("Restored: %d APIs, %d seen", total, seen), new Color(0, 100, 0));
        }
        lblMatchedCount.setText("Matched: " + state.getMatchedCount());
    }

    /**
     * Called from the proxy handler (via {@code SwingUtilities.invokeLater}) whenever
     * a request matches an imported API.
     *
     * @param totalMatches the cumulative matched-request count from {@link StateManager}.
     */
    public void onMatchNotification(int totalMatches) {
        lblMatchedCount.setText("Matched: " + totalMatches);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void loadCollection() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Postman Collection (.json)");
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            logPanel.log("Loading Postman collection: " + f.getAbsolutePath());
            try {
                List<ApiEntry> apis = new PostmanParser().parseCollection(f);
                appendApis(apis);
                logPanel.log("Parsed " + apis.size() + " endpoints from collection.");
            } catch (Exception ex) {
                logPanel.log("[ERROR] " + ex.getMessage());
                setStatus("Error loading collection", Color.RED);
            }
        }
    }

    private void loadTextFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Text File — one endpoint per line: METHOD /path");
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            logPanel.log("Loading text file: " + f.getAbsolutePath());
            try {
                List<ApiEntry> apis = new TextFileParser().parseFile(f);
                appendApis(apis);
                logPanel.log("Parsed " + apis.size() + " endpoints from text file.");
            } catch (Exception ex) {
                logPanel.log("[ERROR] " + ex.getMessage());
                setStatus("Error loading text file", Color.RED);
            }
        }
    }

    /**
     * Opens a modal dialog with a text area so the user can paste endpoint lines
     * directly — no need to save to a file first.
     *
     * <p>Accepted formats (one per line):
     * <pre>
     *   GET  /api/v1/users
     *   POST /api/v1/login
     *   /api/v1/products          ← defaults to GET
     *   https://host/api/v1/me    ← full URL, host stripped automatically
     *   # comment line (ignored)
     * </pre>
     */
    private void pasteEndpoints() {
        JDialog dialog = new JDialog(
                (java.awt.Frame) SwingUtilities.getWindowAncestor(panel),
                "Paste Endpoints", true /* modal */);
        dialog.setLayout(new BorderLayout(8, 8));
        dialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Instructions
        JLabel instructions = new JLabel(
                "<html><b>Paste your endpoint list below</b> — one per line.<br>" +
                "Formats: <code>GET /api/v1/users</code> &nbsp;|&nbsp; " +
                "<code>/api/v1/users</code> &nbsp;|&nbsp; full URLs.<br>" +
                "Lines starting with <code>#</code> are ignored as comments.</html>");
        instructions.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        dialog.add(instructions, BorderLayout.NORTH);

        // Text area
        JTextArea textArea = new JTextArea(20, 60);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setLineWrap(false);
        JScrollPane scroll = new JScrollPane(textArea);
        scroll.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        dialog.add(scroll, BorderLayout.CENTER);

        // Buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JLabel feedback = new JLabel(" ");
        feedback.setForeground(Color.RED);

        JButton btnImport = new JButton("Import");
        btnImport.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnImport.setForeground(new Color(0, 110, 60));
        btnImport.addActionListener(ev -> {
            List<ApiEntry> apis = new TextFileParser().parseText(textArea.getText());
            if (apis.isEmpty()) {
                feedback.setText("No valid endpoints found — check format.");
            } else {
                appendApis(apis);
                logPanel.log("[PASTE] Added " + apis.size() + " endpoints.");
                dialog.dispose();
            }
        });

        JButton btnCancel = new JButton("Cancel");
        btnCancel.addActionListener(ev -> dialog.dispose());

        btnRow.add(feedback);
        btnRow.add(btnImport);
        btnRow.add(btnCancel);
        dialog.add(btnRow, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setLocationRelativeTo(panel);
        dialog.setResizable(true);
        dialog.setVisible(true);
    }

    private void appendApis(List<ApiEntry> newApis) {
        state.addParsedApis(newApis);
        apiTablePanel.refreshTable();
        setStatus("Total Loaded: " + state.getParsedApis().size() + " APIs", new Color(0, 100, 0));
    }

    private void resetState() {
        state.clear();
        apiTablePanel.refreshTable();
        lblMatchedCount.setText("Matched: 0");
        setStatus("Status: Waiting for input…", Color.GRAY);
        logPanel.log("Extension state reset.");
    }

    private void browseStatePath() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select State File Location");
        chooser.setSelectedFile(new File(statePathField.getText()));
        if (chooser.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) {
            String p = chooser.getSelectedFile().getPath();
            if (!p.endsWith(".json")) p += ".json";
            statePathField.setText(p);
            logPanel.log("State path → " + p);
        }
    }

    private void saveState() {
        String path = statePathField.getText();
        if (state.saveState(path)) {
            logPanel.log("[SAVED] → " + path);
            setStatus("State Saved!", Color.BLUE);
        } else {
            logPanel.log("[ERROR] Failed to save state.");
            setStatus("Save Failed", Color.RED);
        }
    }

    private void loadState() {
        String path = statePathField.getText();
        if (state.loadState(path)) {
            restoreUiFromState();
            logPanel.log("[LOADED] ← " + path);
        } else {
            logPanel.log("[INFO] No saved state at: " + path);
            setStatus("No saved state found", Color.GRAY);
        }
    }

    private void exportMatched() {
        Set<String> seen = state.getSeenApis();
        if (seen.isEmpty()) {
            JOptionPane.showMessageDialog(panel,
                    "No matched endpoints to export yet.\nBrowse the target through Burp first.",
                    "Export Matched", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Matched Endpoints");
        chooser.setSelectedFile(new File("matched_endpoints.txt"));
        if (chooser.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) {
            File out = chooser.getSelectedFile();
            try (PrintWriter pw = new PrintWriter(new FileWriter(out))) {
                seen.stream().sorted().forEach(pw::println);
                logPanel.log("[EXPORT] " + seen.size() + " matched endpoints → " + out.getAbsolutePath());
                setStatus("Exported " + seen.size() + " endpoints!", new Color(100, 0, 150));
            } catch (IOException ex) {
                logPanel.log("[ERROR] Export failed: " + ex.getMessage());
                setStatus("Export Failed", Color.RED);
            }
        }
    }

    // ── Utilities ─────────────────────────────────────────────────────────────

    private void setStatus(String text, Color color) {
        lblStatus.setText(text);
        lblStatus.setForeground(color);
    }

    private static JButton styledButton(String label, int fontStyle) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("SansSerif", fontStyle, 12));
        return btn;
    }
}
