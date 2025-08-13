package com.example.plcswing.ui;

import javax.swing.*;

import com.example.plcswing.controller.PlcReader;

import java.awt.*;

public class PlcMonitorUI {
    private JFrame frame;
 // Write tab fields
    private JComboBox<String> writeAreaComboBox;
    private JTextField writeDbNumberField;
  
    // Read tab fields
    private JTextField ipField, rackField, slotField, dbField, startAddrField;
    private JButton connectButton, stopButton;

    // Write tab fields
    private JTextField writeOffsetField, writeValueField, writeBitIndexField;
    private JComboBox<String> writeTypeComboBox;
    private JButton writeButton;

    // Values tab components
    private JLabel statusLabel;

    private final PlcReader reader = new PlcReader(); // Your existing PlcReader instance

    public void show() {
        frame = new JFrame("S7 PLC Monitor");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(450, 500);
        frame.setLayout(new BorderLayout());

        JTabbedPane tabbedPane = new JTabbedPane();

        // === Read tab ===
        JPanel readPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int y = 0;
        ipField = addField(readPanel, "PLC IP:", "192.168.2.250", y++, gbc);
        rackField = addField(readPanel, "Rack:", "0", y++, gbc);
        slotField = addField(readPanel, "Slot:", "0", y++, gbc);
        dbField = addField(readPanel, "DB Number:", "100", y++, gbc);
        startAddrField = addField(readPanel, "Start Address:", "0", y++, gbc);

        connectButton = new JButton("Start Continuous Read");
        addButton(readPanel, connectButton, y++, gbc);
        stopButton = new JButton("Stop Reading");
        addButton(readPanel, stopButton, y++, gbc);

        connectButton.addActionListener(e -> startReading());
        stopButton.addActionListener(e -> stopReading());

        tabbedPane.addTab("Read", readPanel);

        // === Write tab ===
     // === Write tab ===
        JPanel writePanel = new JPanel(new GridBagLayout());
        y = 0;

        // ✅ 1. Area selection (M, Q, I, DB)
        String[] areas = {"M", "Q", "I", "DB"};
        writeAreaComboBox = new JComboBox<>(areas);
        gbc.gridx = 0;
        gbc.gridy = y;
        writePanel.add(new JLabel("Area:"), gbc);
        gbc.gridx = 1;
        writePanel.add(writeAreaComboBox, gbc);
        y++;

        // ✅ 2. DB Number field (default 1)
        writeDbNumberField = addField(writePanel, "DB Number:", "1", y++, gbc);

        // Existing fields:
        writeOffsetField = addField(writePanel, "Offset (byte):", "0", y++, gbc);

        // Type combo
        gbc.gridx = 0;
        gbc.gridy = y;
        writePanel.add(new JLabel("Type:"), gbc);
        String[] types = {"INT", "DINT", "REAL", "LREAL", "SINT", "BYTE", "BOOL"};
        writeTypeComboBox = new JComboBox<>(types);
        gbc.gridx = 1;
        writePanel.add(writeTypeComboBox, gbc);
        y++;

        writeBitIndexField = addField(writePanel, "Bit Index (0-7):", "", y++, gbc);
        writeValueField = addField(writePanel, "Value:", "", y++, gbc);

        // Write button
        writeButton = new JButton("Write Value");
        gbc.gridx = 0;
        gbc.gridy = y++;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        writePanel.add(writeButton, gbc);
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;

        // Button action
        writeButton.addActionListener(e -> writeValueToPlc());

        tabbedPane.addTab("Write", writePanel);

        // === Values tab ===
        JPanel valuesPanel = new JPanel(new BorderLayout());
        statusLabel = new JLabel("Not connected");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        valuesPanel.add(statusLabel, BorderLayout.CENTER);

        tabbedPane.addTab("Values", valuesPanel);

        frame.add(tabbedPane, BorderLayout.CENTER);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JTextField addField(JPanel panel, String label, String defaultValue, int y, GridBagConstraints gbc) {
        gbc.gridx = 0;
        gbc.gridy = y;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        JTextField field = new JTextField(defaultValue, 15);
        panel.add(field, gbc);
        return field;
    }

    private void addButton(JPanel panel, JButton button, int y, GridBagConstraints gbc) {
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        panel.add(button, gbc);
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
    }

    private void startReading() {
        try {
            String ip = ipField.getText();
            int rack = Integer.parseInt(rackField.getText());
            int slot = Integer.parseInt(slotField.getText());
            int db = Integer.parseInt(dbField.getText());
            int start = Integer.parseInt(startAddrField.getText());

            reader.startContinuousRead(ip, rack, slot, db, start, this, 5000); // every 5 seconds
            updateStatus("Started continuous read...");
        } catch (NumberFormatException ex) {
            updateStatus("Invalid input: " + ex.getMessage());
        }
    }

    private void stopReading() {
        reader.stopReading();
        updateStatus("Stopped continuous read.");
    }

//    private void writeValueToPlc() {
//        try {
//            String ip = ipField.getText();
//            int rack = Integer.parseInt(rackField.getText());
//            int slot = Integer.parseInt(slotField.getText());
//            int db = Integer.parseInt(dbField.getText());
//            int start = Integer.parseInt(startAddrField.getText());
//
//            int offset = Integer.parseInt(writeOffsetField.getText());
//            String type = (String) writeTypeComboBox.getSelectedItem();
//            String valueStr = writeValueField.getText().trim();
//
//            Integer bitIndex = null;
//            if ("BOOL".equalsIgnoreCase(type)) {
//                String bitIndexStr = writeBitIndexField.getText().trim();
//                if (bitIndexStr.isEmpty()) {
//                    updateStatus("Bit index required for BOOL type");
//                    return;
//                }
//                bitIndex = Integer.parseInt(bitIndexStr);
//                if (bitIndex < 0 || bitIndex > 7) {
//                    updateStatus("Bit index must be between 0 and 7");
//                    return;
//                }
//            }
//
//            reader.writeToPlc(ip, rack, slot, db, start, offset, type, valueStr, bitIndex);
//            updateStatus("Write command sent: type=" + type + ", offset=" + offset +
//                    ", value=" + valueStr + (bitIndex != null ? ", bit " + bitIndex : ""));
//        } catch (NumberFormatException ex) {
//            updateStatus("Invalid input: " + ex.getMessage());
//        } catch (Exception ex) {
//            updateStatus("Write error: " + ex.getMessage());
//        }
//    }

    
    private void writeValueToPlc() {
        try {
            String ip = ipField.getText();
            int rack = Integer.parseInt(rackField.getText());
            int slot = Integer.parseInt(slotField.getText());

            String area = (String) writeAreaComboBox.getSelectedItem();
            int dbNum = 0;
            if ("DB".equalsIgnoreCase(area)) {
                String dbNumberStr = writeDbNumberField.getText().trim();
                if (dbNumberStr.isEmpty()) {
                    updateStatus("DB Number required for DB area");
                    return;
                }
                dbNum = Integer.parseInt(dbNumberStr);
            }

            int offset = Integer.parseInt(writeOffsetField.getText());
            String type = (String) writeTypeComboBox.getSelectedItem();
            String valueStr = writeValueField.getText().trim();

            Integer bitIndex = null;
            if ("BOOL".equalsIgnoreCase(type)) {
                String bitIndexStr = writeBitIndexField.getText().trim();
                if (bitIndexStr.isEmpty()) {
                    updateStatus("Bit index required for BOOL type");
                    return;
                }
                bitIndex = Integer.parseInt(bitIndexStr);
                if (bitIndex < 0 || bitIndex > 7) {
                    updateStatus("Bit index must be between 0 and 7");
                    return;
                }
            }

            reader.writeToPlc(ip, rack, slot, area, offset, type, valueStr, bitIndex, dbNum);
            updateStatus("Write command sent: area=" + area + ", type=" + type + ", offset=" + offset +
                    ", value=" + valueStr + (bitIndex != null ? ", bit " + bitIndex : "") +
                    (dbNum > 0 ? ", db " + dbNum : ""));

        } catch (NumberFormatException ex) {
            updateStatus("Invalid input: " + ex.getMessage());
        } catch (Exception ex) {
            updateStatus("Write error: " + ex.getMessage());
        }
    }

    public void updateStatus(final String text) {
        SwingUtilities.invokeLater(() ->
                statusLabel.setText("<html>" + text.replaceAll("\n", "<br>") + "</html>"));
    }
}













//package com.example.plcswing;
//
//import javax.swing.*;
//import java.awt.*;
//
//public class PlcMonitorUI {
//    private JFrame frame;
//    private JTextField ipField, rackField, slotField, dbField, startAddrField;
//    private JLabel statusLabel;
//
//    private final PlcReader reader = new PlcReader(); 
//
//    public void show() {
//        frame = new JFrame("S7 PLC Monitor");
//        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
//        frame.setSize(400, 350);
//        frame.setLayout(new GridBagLayout());
//
//        GridBagConstraints gbc = new GridBagConstraints();
//        gbc.insets = new Insets(5, 5, 5, 5);
//        gbc.anchor = GridBagConstraints.WEST;
//
//        ipField = addField("PLC IP:", "192.168.2.250", 0, gbc);
//        rackField = addField("Rack:", "0", 1, gbc);
//        slotField = addField("Slot:", "0", 2, gbc);
//        dbField = addField("DB Number:", "100", 3, gbc);
//        startAddrField = addField("Start Address:", "0", 4, gbc);
//
//        gbc.gridx = 0;
//        gbc.gridy = 5;
//        gbc.gridwidth = 2;
//        gbc.anchor = GridBagConstraints.CENTER;
//        JButton connectButton = new JButton("Start Continuous Read");
//        frame.add(connectButton, gbc);
//
//        gbc.gridy = 6;
//        JButton stopButton = new JButton("Stop Reading");
//        frame.add(stopButton, gbc);
//
//        gbc.gridy = 7;
//        statusLabel = new JLabel("Not connected");
//        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
//        frame.add(statusLabel, gbc);
//
//        connectButton.addActionListener(e -> startReading());
//        stopButton.addActionListener(e -> reader.stopReading());
//
//        frame.setLocationRelativeTo(null);
//        frame.setVisible(true);
//    }
//
//    private JTextField addField(String label, String defaultValue, int y, GridBagConstraints gbc) {
//        gbc.gridx = 0;
//        gbc.gridy = y;
//        frame.add(new JLabel(label), gbc);
//        gbc.gridx = 1;
//        JTextField field = new JTextField(defaultValue, 15);
//        frame.add(field, gbc);
//        return field;
//    }
//
//    private void startReading() {
//        try {
//            String ip = ipField.getText();
//            int rack = Integer.parseInt(rackField.getText());
//            int slot = Integer.parseInt(slotField.getText());
//            int db = Integer.parseInt(dbField.getText());
//            int start = Integer.parseInt(startAddrField.getText());
//
//            reader.startContinuousRead(ip, rack, slot, db, start, this, 5000); // every 2 seconds
//        } catch (NumberFormatException ex) {
//            updateStatus("Invalid input: " + ex.getMessage());
//        }
//    }
//
//    public void updateStatus(final String text) {
//        SwingUtilities.invokeLater(() -> statusLabel.setText("<html>" + text.replaceAll("\n", "<br>") + "</html>"));
//    }
//}
//
//
//
//
//
//
//
//





//package com.example.plcswing;
//
//import javax.swing.*;
//import java.awt.*;
//import java.awt.event.ActionEvent;
//import java.awt.event.ActionListener;
//
//public class PlcMonitorUI {
//    private JFrame frame;
//    private JTextField ipField, rackField, slotField, dbField, startAddrField;
//    private JLabel statusLabel;
//
//    public void show() {
//        frame = new JFrame("S7 PLC Monitor");
//        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
//        frame.setSize(400, 350);
//        frame.setLayout(new GridBagLayout());
//        //layout manager flexible 
//        GridBagConstraints gbc = new GridBagConstraints();
//
//        gbc.insets = new Insets(5,5,5,5);
//        gbc.anchor = GridBagConstraints.WEST;
//
//        ipField = addField("PLC IP:", "192.168.2.250", 0, gbc);
//        rackField = addField("Rack:", "0", 1, gbc);
//        slotField = addField("Slot:", "0", 2, gbc);
//        dbField = addField("DB Number:", "100", 3, gbc);
//        startAddrField = addField("Start Address:", "0", 4, gbc);
//
//        gbc.gridx = 0;
//        gbc.gridy = 5;
//        gbc.gridwidth = 4;
//        gbc.anchor = GridBagConstraints.CENTER;
//        JButton connectButton = new JButton("Connect & Start Reading");
//        frame.add(connectButton, gbc);
//
//        gbc.gridy = 6;
//        statusLabel = new JLabel("Not connected");
//        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
//        frame.add(statusLabel, gbc);
//
//        final PlcMonitorUI self = this;
//        connectButton.addActionListener(new ActionListener() {
//            public void actionPerformed(ActionEvent e) {
//                Thread t = new Thread(new Runnable() {
//                    public void run() {
//                        new PlcReader().readSingleValue(
//                            ipField.getText(),
//                            Integer.parseInt(rackField.getText()),
//                            Integer.parseInt(slotField.getText()),
//                            Integer.parseInt(dbField.getText()),
//                            Integer.parseInt(startAddrField.getText()),
//                            self
//                        );
//                    }
//                });
//                t.start();
//            }
//        });
//
//        frame.setLocationRelativeTo(null);
//        frame.setVisible(true);
//    }
//
//    private JTextField addField(String label, String defaultValue, int y, GridBagConstraints gbc) {
//        gbc.gridx = 0; gbc.gridy = y;
//        frame.add(new JLabel(label), gbc);
//        gbc.gridx = 1;
//        JTextField field = new JTextField(defaultValue, 15);
//        frame.add(field, gbc);
//        return field;
//    }
//
//    public void updateStatus(final String text) {
//        SwingUtilities.invokeLater(new Runnable() {
//            public void run() {
//                statusLabel.setText(text);
//            }
//        });
//    }
//}
