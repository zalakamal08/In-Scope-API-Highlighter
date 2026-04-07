package com.burpext.inscopeapi.ui;

import burp.api.montoya.logging.Logging;

import javax.swing.*;
import java.awt.*;

public class LogPanel {
    private final JTextArea logArea;
    private final JScrollPane scrollPane;
    private final Logging logging;

    public LogPanel(Logging logging) {
        this.logging = logging;
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        
        scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Extension Logs"));
    }

    public Component getComponent() {
        return scrollPane;
    }

    public void log(String message) {
        logArea.append(message + "\n");
        // Scroll to bottom
        logArea.setCaretPosition(logArea.getDocument().getLength());
        // Also log to Burp standard output
        if (logging != null) {
            logging.logToOutput(message);
        }
    }
}
