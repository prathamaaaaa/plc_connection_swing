package com.example.plcswing;

import javax.swing.SwingUtilities;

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
