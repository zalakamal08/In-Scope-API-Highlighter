package com.burpext.inscopeapi.ui;

import com.burpext.inscopeapi.logic.PostmanParser;
import com.burpext.inscopeapi.logic.StateManager;
import com.burpext.inscopeapi.logic.TextFileParser;
import com.burpext.inscopeapi.model.ApiEntry;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ControlPanel {
    private final JPanel panel;
    private final StateManager state;
    private final LogPanel logPanel;
    private final ApiTablePanel apiTablePanel;

    private JLabel lblStatus;
    private JCheckBox cbUnique;
    private JCheckBox cbCheckMethod;
    private JComboBox<String> colorCombo;
    private JTextField statePathField;

    // Ordered map of display name to generic color name (or Burp highlight color names)
    private static final Map<String, String> HIGHLIGHT_COLORS = new LinkedHashMap<>();
    static {
        HIGHLIGHT_COLORS.put("Classic Green", "green");
        HIGHLIGHT_COLORS.put("Ocean Teal", "cyan");
        HIGHLIGHT_COLORS.put("Sunset Orange", "orange");
        HIGHLIGHT_COLORS.put("Royal Magenta", "magenta");
        HIGHLIGHT_COLORS.put("Soft Pink", "pink");
    }

    public ControlPanel(StateManager state, LogPanel logPanel, ApiTablePanel apiTablePanel) {
        this.state = state;
        this.logPanel = logPanel;
        this.apiTablePanel = apiTablePanel;

        panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        buildRow1();
        buildRow2();
        buildRow3();

        // Restore UI from state
        restoreUiFromState();
    }

    public Component getComponent() {
        return panel;
    }

    private void buildRow1() {
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton btnLoad = new JButton("Load Postman Collection");
        btnLoad.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnLoad.addActionListener(e -> loadCollection());

        JButton btnImportText = new JButton("Import Text File");
        btnImportText.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnImportText.addActionListener(e -> loadTextFile());

        JButton btnReset = new JButton("Reset All");
        btnReset.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnReset.setForeground(Color.RED);
        btnReset.addActionListener(e -> resetState());

        lblStatus = new JLabel("Status: Waiting for input...");
        lblStatus.setForeground(Color.GRAY);

        row1.add(btnLoad);
        row1.add(btnImportText);
        row1.add(btnReset);
        row1.add(Box.createHorizontalStrut(20));
        row1.add(lblStatus);

        panel.add(row1);
    }

    private void buildRow2() {
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));

        cbUnique = new JCheckBox("Unique Highlight Only");
        cbUnique.addActionListener(e -> {
            state.setUniqueUrlEnabled(cbUnique.isSelected());
            logPanel.log("Unique filter: " + state.isUniqueUrlEnabled());
        });

        cbCheckMethod = new JCheckBox("Check Method", true);
        cbCheckMethod.addActionListener(e -> {
            state.setCheckMethodEnabled(cbCheckMethod.isSelected());
            logPanel.log("Check Method: " + state.isCheckMethodEnabled());
        });

        JLabel colorLabel = new JLabel("Highlight Color:");
        colorLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        colorCombo = new JComboBox<>(HIGHLIGHT_COLORS.keySet().toArray(new String[0]));
        colorCombo.addActionListener(e -> {
            String selectedName = (String) colorCombo.getSelectedItem();
            String color = HIGHLIGHT_COLORS.getOrDefault(selectedName, "green");
            state.setHighlightColor(color);
            logPanel.log("Highlight Color changed to: " + selectedName + " (" + color + ")");
        });

        row2.add(cbUnique);
        row2.add(cbCheckMethod);
        row2.add(Box.createHorizontalStrut(20));
        row2.add(colorLabel);
        row2.add(colorCombo);

        panel.add(row2);
    }

    private void buildRow3() {
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JLabel pathLabel = new JLabel("State File:");
        pathLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        statePathField = new JTextField(state.getDefaultStateFile().getAbsolutePath(), 40);
        statePathField.setFont(new Font("Monospaced", Font.PLAIN, 11));

        JButton btnBrowse = new JButton("Browse...");
        btnBrowse.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btnBrowse.addActionListener(e -> browseStatePath());

        JButton btnSave = new JButton("Save State");
        btnSave.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnSave.setForeground(Color.BLUE);
        btnSave.addActionListener(e -> saveState());

        JButton btnLoadState = new JButton("Load State");
        btnLoadState.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnLoadState.setForeground(Color.BLUE);
        btnLoadState.addActionListener(e -> loadState());

        row3.add(pathLabel);
        row3.add(statePathField);
        row3.add(btnBrowse);
        row3.add(Box.createHorizontalStrut(10));
        row3.add(btnSave);
        row3.add(btnLoadState);

        panel.add(row3);
    }

    public void restoreUiFromState() {
        cbUnique.setSelected(state.isUniqueUrlEnabled());
        cbCheckMethod.setSelected(state.isCheckMethodEnabled());

        for (Map.Entry<String, String> entry : HIGHLIGHT_COLORS.entrySet()) {
            if (entry.getValue().equals(state.getHighlightColor())) {
                colorCombo.setSelectedItem(entry.getKey());
                break;
            }
        }

        apiTablePanel.refreshTable();
        
        int totalApis = state.getParsedApis().size();
        int seenCount = state.getSeenApis().size();
        if (totalApis > 0 || seenCount > 0) {
            lblStatus.setText(String.format("Restored: %d APIs, %d seen", totalApis, seenCount));
            lblStatus.setForeground(new Color(0, 100, 0));
        }
    }

    private void loadCollection() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            logPanel.log("Loading collection: " + file.getAbsolutePath());
            try {
                List<ApiEntry> apis = new PostmanParser().parseCollection(file);
                appendApis(apis);
                logPanel.log("Successfully parsed " + apis.size() + " APIs from collection.");
            } catch (Exception ex) {
                logPanel.log("Error extracting APIs: " + ex.getMessage());
                lblStatus.setText("Error loading collection");
                lblStatus.setForeground(Color.RED);
            }
        }
    }

    private void loadTextFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            logPanel.log("Loading text file: " + file.getAbsolutePath());
            try {
                List<ApiEntry> apis = new TextFileParser().parseFile(file);
                appendApis(apis);
                logPanel.log("Successfully parsed " + apis.size() + " APIs from text file.");
            } catch (Exception ex) {
                logPanel.log("Error parsing text file: " + ex.getMessage());
                lblStatus.setText("Error loading text file");
                lblStatus.setForeground(Color.RED);
            }
        }
    }

    private void appendApis(List<ApiEntry> newApis) {
        state.addParsedApis(newApis);
        apiTablePanel.refreshTable();
        lblStatus.setText("Total Loaded: " + state.getParsedApis().size() + " APIs");
        lblStatus.setForeground(new Color(0, 100, 0)); // Dark Green
    }

    private void resetState() {
        state.clear();
        apiTablePanel.refreshTable();
        lblStatus.setText("Status: Waiting for input...");
        lblStatus.setForeground(Color.GRAY);
        logPanel.log("Extension state reset.");
    }

    private void browseStatePath() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select State File Location");
        chooser.setSelectedFile(new File(statePathField.getText()));

        if (chooser.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) {
            String selectedPath = chooser.getSelectedFile().getPath();
            if (!selectedPath.endsWith(".json")) {
                selectedPath += ".json";
            }
            statePathField.setText(selectedPath);
            logPanel.log("State file path set to: " + selectedPath);
        }
    }

    private void saveState() {
        String path = statePathField.getText();
        if (state.saveState(path)) {
            logPanel.log("[SAVED] State saved to: " + path);
            lblStatus.setText("State Saved!");
            lblStatus.setForeground(Color.BLUE);
        } else {
            logPanel.log("[ERROR] Error saving state.");
            lblStatus.setText("Save Failed");
            lblStatus.setForeground(Color.RED);
        }
    }

    private void loadState() {
        String path = statePathField.getText();
        if (state.loadState(path)) {
            restoreUiFromState();
            logPanel.log("[LOADED] State loaded.");
        } else {
            logPanel.log("[INFO] No saved state found at: " + path);
            lblStatus.setText("No saved state found");
            lblStatus.setForeground(Color.GRAY);
        }
    }
    
    // Polyfill for order-preserving map
    private static class LinkedHashMap<K,V> extends HashMap<K,V> {
        java.util.LinkedList<K> keys = new java.util.LinkedList<>();
        
        @Override
        public V put(K key, V value) {
            if (!keys.contains(key)) keys.add(key);
            return super.put(key, value);
        }
        
        @Override
        public java.util.Set<K> keySet() {
            return new java.util.LinkedHashSet<>(keys);
        }
        
        @Override
        public java.util.Set<Map.Entry<K,V>> entrySet() {
            java.util.LinkedHashSet<Map.Entry<K,V>> list = new java.util.LinkedHashSet<>();
            for(K k: keys) {
                list.add(new java.util.AbstractMap.SimpleEntry<>(k, get(k)));
            }
            return list;
        }
    }
}
