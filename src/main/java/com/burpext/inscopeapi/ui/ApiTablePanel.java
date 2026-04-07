package com.burpext.inscopeapi.ui;

import com.burpext.inscopeapi.logic.StateManager;
import com.burpext.inscopeapi.model.ApiEntry;

import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ApiTablePanel {
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JScrollPane scrollPane;
    private final StateManager state;
    private final LogPanel logPanel;

    public ApiTablePanel(StateManager state, LogPanel logPanel) {
        this.state = state;
        this.logPanel = logPanel;

        tableModel = new DefaultTableModel(new Object[]{"Method", "Path"}, 0);
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setRowHeight(20);

        // Add listener to sync table edits back to state
        tableModel.addTableModelListener(new TableEditListener());

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Extracted APIs (Editable)"));
    }

    public Component getComponent() {
        return scrollPane;
    }

    public void refreshTable() {
        tableModel.setRowCount(0); // clear
        for (ApiEntry api : state.getParsedApis()) {
            tableModel.addRow(new Object[]{api.getMethod(), api.getPath()});
        }
    }

    private class TableEditListener implements TableModelListener {
        @Override
        public void tableChanged(TableModelEvent e) {
            if (e.getType() == TableModelEvent.UPDATE) {
                int row = e.getFirstRow();
                int col = e.getColumn();

                List<ApiEntry> parsedApis = state.getParsedApis();
                if (row < 0 || row >= parsedApis.size()) {
                    return;
                }

                Object newValue = tableModel.getValueAt(row, col);

                if (col == 0) { // Method
                    String oldVal = parsedApis.get(row).getMethod();
                    String newValStr = String.valueOf(newValue).toUpperCase();
                    parsedApis.get(row).setMethod(newValStr);
                    logPanel.log(String.format("Row %d: Method changed '%s' -> '%s'", row, oldVal, newValStr));
                } else if (col == 1) { // Path
                    String oldVal = parsedApis.get(row).getPath();
                    String newValStr = String.valueOf(newValue);
                    parsedApis.get(row).setPath(newValStr);
                    logPanel.log(String.format("Row %d: Path changed '%s' -> '%s'", row, oldVal, newValStr));
                }
            }
        }
    }
}
