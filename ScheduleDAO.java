package com.busreservation.dao;

import com.busreservation.util.DBConnection;

import java.sql.*;
import java.util.*;

/**
 * ScheduleDAO — search available buses and seat management.
 */
public class ScheduleDAO {

    // ── Search buses by source, destination, date ────────────────────────
    public List<Map<String, Object>> searchSchedules(String source, String destination, String travelDate)
            throws SQLException {

        String sql = """
            SELECT s.schedule_id, s.departure_time, s.arrival_time,
                   s.available_seats, s.fare, s.status,
                   b.bus_name, b.bus_number, b.bus_type, b.amenities,
                   r.source, r.destination, r.distance_km
            FROM schedules s
            JOIN buses  b ON s.bus_id   = b.bus_id
            JOIN routes r ON s.route_id = r.route_id
            WHERE LOWER(r.source)      = LOWER(?)
              AND LOWER(r.destination) = LOWER(?)
              AND DATE(s.departure_time) = ?
              AND s.status = 'SCHEDULED'
              AND s.available_seats > 0
            ORDER BY s.departure_time
            """;

        List<Map<String, Object>> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, source);
            ps.setString(2, destination);
            ps.setDate(3, Date.valueOf(travelDate));

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("scheduleId",      rs.getInt("schedule_id"));
                row.put("departureTime",   rs.getTimestamp("departure_time").toString());
                row.put("arrivalTime",     rs.getTimestamp("arrival_time").toString());
                row.put("availableSeats",  rs.getInt("available_seats"));
                row.put("fare",            rs.getBigDecimal("fare"));
                row.put("status",          rs.getString("status"));
                row.put("busName",         rs.getString("bus_name"));
                row.put("busNumber",       rs.getString("bus_number"));
                row.put("busType",         rs.getString("bus_type"));
                row.put("amenities",       rs.getString("amenities"));
                row.put("source",          rs.getString("source"));
                row.put("destination",     rs.getString("destination"));
                row.put("distanceKm",      rs.getBigDecimal("distance_km"));
                results.add(row);
            }
        }
        return results;
    }

    // ── Get all seats for a schedule ─────────────────────────────────────
    public List<Map<String, Object>> getSeatLayout(int scheduleId) throws SQLException {
        // If seats not yet generated for this schedule, generate them first
        ensureSeatsExist(scheduleId);

        String sql = "SELECT seat_id, seat_number, seat_type, is_booked FROM seats WHERE schedule_id = ? ORDER BY seat_number";
        List<Map<String, Object>> seats = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, scheduleId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> seat = new LinkedHashMap<>();
                seat.put("seatId",     rs.getInt("seat_id"));
                seat.put("seatNumber", rs.getString("seat_number"));
                seat.put("seatType",   rs.getString("seat_type"));
                seat.put("isBooked",   rs.getBoolean("is_booked"));
                seats.add(seat);
            }
        }
        return seats;
    }

    // ── Auto-generate seats for a schedule if missing ────────────────────
    private void ensureSeatsExist(int scheduleId) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM seats WHERE schedule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(checkSql)) {

            ps.setInt(1, scheduleId);
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) return; // already exist
        }

        // Get total seats from bus
        String busSql = """
            SELECT b.total_seats FROM schedules s
            JOIN buses b ON s.bus_id = b.bus_id
            WHERE s.schedule_id = ?
            """;
        int totalSeats = 40;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(busSql)) {

            ps.setInt(1, scheduleId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) totalSeats = rs.getInt("total_seats");
        }

        // Insert seats
        String insertSql = "INSERT INTO seats (schedule_id, seat_number, seat_type) VALUES (?, ?, ?)";
        String[] types = {"WINDOW","AISLE","MIDDLE","AISLE","WINDOW"};
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertSql)) {

            for (int i = 1; i <= totalSeats; i++) {
                ps.setInt(1, scheduleId);
                ps.setString(2, String.valueOf(i));
                ps.setString(3, types[(i - 1) % 5]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ── Get schedule detail by ID ────────────────────────────────────────
    public Map<String, Object> getScheduleById(int scheduleId) throws SQLException {
        String sql = """
            SELECT s.*, b.bus_name, b.bus_number, b.bus_type, b.amenities,
                   r.source, r.destination
            FROM schedules s
            JOIN buses  b ON s.bus_id   = b.bus_id
            JOIN routes r ON s.route_id = r.route_id
            WHERE s.schedule_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, scheduleId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("scheduleId",    rs.getInt("schedule_id"));
                row.put("departureTime", rs.getTimestamp("departure_time").toString());
                row.put("arrivalTime",   rs.getTimestamp("arrival_time").toString());
                row.put("availableSeats",rs.getInt("available_seats"));
                row.put("fare",          rs.getBigDecimal("fare"));
                row.put("busName",       rs.getString("bus_name"));
                row.put("busNumber",     rs.getString("bus_number"));
                row.put("busType",       rs.getString("bus_type"));
                row.put("amenities",     rs.getString("amenities"));
                row.put("source",        rs.getString("source"));
                row.put("destination",   rs.getString("destination"));
                return row;
            }
        }
        return null;
    }
}
