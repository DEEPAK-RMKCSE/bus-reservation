package com.busreservation.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection – Singleton JDBC connection utility.
 * Update DB_URL, DB_USER, DB_PASSWORD to match your MySQL setup.
 */
public class DBConnection {

    private static final String DB_URL      = "jdbc:mysql://localhost:3306/bus_reservation_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER     = "root";
    private static final String DB_PASSWORD = "your_password_here";
    private static final String DRIVER      = "com.mysql.cj.jdbc.Driver";

    // Prevent instantiation
    private DBConnection() {}

    /**
     * Returns a new Connection each call.
     * Use try-with-resources to auto-close after use.
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found. Add mysql-connector-j.jar to classpath.", e);
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }
}
