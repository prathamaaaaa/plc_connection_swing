package com.example.plcswing.database;

import java.sql.*;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/plcswing";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static final String CREATE_TABLE_SQL = """
        CREATE TABLE IF NOT EXISTS plc_data (
            id INT AUTO_INCREMENT PRIMARY KEY,
            plc_ip VARCHAR(50),
            offset INT,
            bit_index INT,
            data_type VARCHAR(20),
            value VARCHAR(255),
            read_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """;

    private static final String INSERT_SQL = """
        INSERT INTO plc_data (plc_ip, offset, bit_index, data_type, value) VALUES (?, ?, ?, ?, ?)
    """;

    public DatabaseManager() {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_TABLE_SQL);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void insertParsedValue(String ip, int offset, String type, String value, int bitIndex) {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement pstmt = conn.prepareStatement(INSERT_SQL)) {
            pstmt.setString(1, ip);
            pstmt.setInt(2, offset);
            pstmt.setInt(3, bitIndex);
            pstmt.setString(4, type);
            pstmt.setString(5, value);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}

















//package com.example.plcswing;
//
//import java.sql.*;
//
//public class DatabaseManager {
//    private static final String URL = "jdbc:mysql://localhost:3306/plcswing";
//    private static final String USER = "root";
//    private static final String PASSWORD = "";
//
//    private static final String CREATE_TABLE_SQL = """
//        CREATE TABLE IF NOT EXISTS plc_data (
//            id INT AUTO_INCREMENT PRIMARY KEY,
//            plc_ip VARCHAR(50),
//            offset INT,
//            bit_index INT,
//            data_type VARCHAR(20),
//            value VARCHAR(255),
//            read_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
//        )
//    """;
//
//    private static final String INSERT_SQL = """
//        INSERT INTO plc_data (plc_ip, offset, bit_index, data_type, value) VALUES (?, ?, ?, ?, ?)
//    """;
//
//    public DatabaseManager() {
//        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
//             Statement stmt = conn.createStatement()) {
//            stmt.execute(CREATE_TABLE_SQL);
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//    }
//
//    public void insertParsedValue(String ip, int offset, String type, String value, int bitIndex) {
//        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
//             PreparedStatement pstmt = conn.prepareStatement(INSERT_SQL)) {
//            pstmt.setString(1, ip);
//            pstmt.setInt(2, offset);
//            pstmt.setInt(3, bitIndex);
//            pstmt.setString(4, type);
//            pstmt.setString(5, value);
//            pstmt.executeUpdate();
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//    }
//}
//
//
//



















//package com.example.plcswing;
//
//import java.sql.*;
//
//public class DatabaseManager {
//    private static final String URL = "jdbc:mysql://localhost:3306/plcswing";
//    private static final String USER = "root";
//    private static final String PASSWORD = "";
//
//    private static final String CREATE_TABLE_SQL = """
//        CREATE TABLE IF NOT EXISTS plc_data (
//            id INT AUTO_INCREMENT PRIMARY KEY,
//            plc_ip VARCHAR(50),
//            offset INT,
//            value INT,
//            read_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
//        )
//    """;
//
//    private static final String INSERT_SQL = """
//        INSERT INTO plc_data (plc_ip, offset, value) VALUES (?, ?, ?)
//    """;
//
//    public DatabaseManager() {
//        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
//             Statement stmt = conn.createStatement()) {
//            stmt.execute(CREATE_TABLE_SQL);
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//    }
//
//    public void insertValue(String ip, int offset, int value) {
//        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
//             PreparedStatement pstmt = conn.prepareStatement(INSERT_SQL)) {
//            pstmt.setString(1, ip);
//            pstmt.setInt(2, offset);
//            pstmt.setInt(3, value);
//            pstmt.executeUpdate();
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//    }
//}
