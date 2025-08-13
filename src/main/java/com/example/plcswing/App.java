package com.example.plcswing;

import javax.swing.SwingUtilities;

import com.example.plcswing.ui.PlcMonitorUI;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(
        		new Runnable() {
            public void run() {
                PlcMonitorUI ui = new PlcMonitorUI();
                ui.show();
            }
        });
    }
}
