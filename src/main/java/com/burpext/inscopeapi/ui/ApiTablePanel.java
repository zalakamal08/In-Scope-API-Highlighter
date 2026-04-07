package com.burpext.inscopeapi.ui;

import com.burpext.inscopeapi.logic.StateManager;
import com.burpext.inscopeapi.model.ApiEntry;

import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Scrollable table that shows all imported APIs (Method | Path | Tested).
 *
 * <p>Features:
 * <ul>
 *   <li>All cells are editable (method, path, tested checkbox).</li>
 *   <li>Edits are synced back to {@link StateManager} immediately.</li>
 *   <li>Right-click context menu: <em>Delete Row</em>.</li>
 * </ul>
 */
public class ApiTablePanel {

    private final DefaultTableModel tableModel;
    private final JTable            table;
    private final JScrollPane       scrollPane;
    private final StateManager      state;
    private final LogPanel          logPanel;

    // Flag to suppress listener firing during bulk refreshes
    private boolean refreshing = false;

    public ApiTablePanel(StateManager state, LogPanel logPanel) {
        this.state    = state;
        this.logPanel = logPanel;

        // ── Table model ────────────────────────────────────────────────────
        tableModel = new DefaultTableModel(new Object[]{"Method", "Path", "Tested"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                // Column 2 → Boolean so Swing renders a checkbox
                return columnIndex == 2 ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return true; // all columns editable
            }
        };

        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setRowHeight(22);

        // Resize columns: Method=80 | Tested=60 | Path=rest
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(0).setMaxWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(60);
        table.getColumnModel().getColumn(2).setMaxWidth(70);

        // ── Table edit listener ────────────────────────────────────────────
        tableModel.addTableModelListener(new TableEditListener());

        // ── Right-click context menu ───────────────────────────────────────
        JPopupMenu popup = new JPopupMenu();
        JMenuItem  miDelete = new JMenuItem("Delete Row");
        miDelete.addActionListener(e -> deleteSelectedRow());
        popup.add(miDelete);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeTriggerPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeTriggerPopup(e);
            }

            private void maybeTriggerPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        table.setRowSelectionInterval(row, row);
                        popup.show(table, e.getX(), e.getY());
                    }
                }
            }
        });

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Extracted APIs (Editable — right-click to delete)"));
    }

    public Component getComponent() { return scrollPane; }

    /** Repopulate the table from {@link StateManager#getParsedApis()}. */
    public void refreshTable() {
        refreshing = true;
        try {
            tableModel.setRowCount(0);
            for (ApiEntry api : state.getParsedApis()) {
                tableModel.addRow(new Object[]{api.getMethod(), api.getPath(), api.isTested()});
            }
        } finally {
            refreshing = false;
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void deleteSelectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) return;

        List<ApiEntry> apis = state.getParsedApis();
        if (row >= apis.size()) return;

        ApiEntry removed = apis.get(row);
        // CopyOnWriteArrayList supports remove(int index) via the standard List interface
        ((java.util.concurrent.CopyOnWriteArrayList<ApiEntry>) apis).remove(row);

        refreshing = true;
        try {
            tableModel.removeRow(row);
        } finally {
            refreshing = false;
        }
        logPanel.log("Deleted row " + row + ": " + removed.toIdentifier());
    }

    // ── Inner listener ────────────────────────────────────────────────────────

    private class TableEditListener implements TableModelListener {
        @Override
        public void tableChanged(TableModelEvent e) {
            if (refreshing || e.getType() != TableModelEvent.UPDATE) return;

            int row = e.getFirstRow();
            int col = e.getColumn();

            List<ApiEntry> apis = state.getParsedApis();
            if (row < 0 || row >= apis.size()) return;

            ApiEntry entry = apis.get(row);
            Object newValue = tableModel.getValueAt(row, col);

            switch (col) {
                case 0: { // Method
                    String updated = String.valueOf(newValue).toUpperCase();
                    logPanel.log(String.format("Row %d: Method '%s' → '%s'", row, entry.getMethod(), updated));
                    entry.setMethod(updated);
                    break;
                }
                case 1: { // Path
                    String updated = String.valueOf(newValue);
                    logPanel.log(String.format("Row %d: Path '%s' → '%s'", row, entry.getPath(), updated));
                    entry.setPath(updated);
                    break;
                }
                case 2: { // Tested checkbox
                    boolean tested = Boolean.TRUE.equals(newValue);
                    entry.setTested(tested);
                    logPanel.log(String.format("Row %d: %s marked as %s",
                            row, entry.toIdentifier(), tested ? "TESTED ✓" : "untested"));
                    break;
                }
            }
        }
    }
}
