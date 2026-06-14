package com.busreservation.dao;

import com.busreservation.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

// ══════════════════════════════════════════════════════════════
// PaymentDAO
// ══════════════════════════════════════════════════════════════
class PaymentDAO {

    public boolean processPayment(int bookingId, BigDecimal amount,
                                   String method, String transactionId) throws SQLException {
        String sql = "INSERT INTO payments (booking_id, amount, payment_method, transaction_id, status) VALUES (?,?,?,?,'SUCCESS')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            ps.setBigDecimal(2, amount);
            ps.setString(3, method);
            ps.setString(4, transactionId);
            return ps.executeUpdate() > 0;
        }
    }

    public Map<String, Object> getPaymentByBookingId(int bookingId) throws SQLException {
        String sql = "SELECT * FROM payments WHERE booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("paymentId",     rs.getInt("payment_id"));
                m.put("bookingId",     rs.getInt("booking_id"));
                m.put("amount",        rs.getBigDecimal("amount"));
                m.put("paymentMethod", rs.getString("payment_method"));
                m.put("transactionId", rs.getString("transaction_id"));
                m.put("status",        rs.getString("status"));
                m.put("paidAt",        rs.getTimestamp("paid_at").toString());
                return m;
            }
        }
        return null;
    }

    /** Mark payment as REFUNDED when booking is cancelled */
    public boolean refundPayment(int bookingId) throws SQLException {
        String sql = "UPDATE payments SET status='REFUNDED' WHERE booking_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        }
    }
}

// ══════════════════════════════════════════════════════════════
// AdminDAO
// ══════════════════════════════════════════════════════════════
class AdminDAO {

    // Dashboard stats
    public Map<String, Object> getDashboardStats() throws SQLException {
        String sql = """
            SELECT
              (SELECT COUNT(*) FROM users   WHERE role='USER')      AS total_users,
              (SELECT COUNT(*) FROM bookings WHERE status='CONFIRMED') AS total_bookings,
              (SELECT COALESCE(SUM(amount),0) FROM payments WHERE status='SUCCESS') AS total_revenue,
              (SELECT COUNT(*) FROM buses WHERE is_active=TRUE)     AS active_buses,
              (SELECT COUNT(*) FROM bookings WHERE status='CANCELLED') AS cancelled_bookings
            """;
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            if (rs.next()) {
                Map<String, Object> stats = new LinkedHashMap<>();
                stats.put("totalUsers",        rs.getInt("total_users"));
                stats.put("totalBookings",      rs.getInt("total_bookings"));
                stats.put("totalRevenue",       rs.getBigDecimal("total_revenue"));
                stats.put("activeBuses",        rs.getInt("active_buses"));
                stats.put("cancelledBookings",  rs.getInt("cancelled_bookings"));
                return stats;
            }
        }
        return Collections.emptyMap();
    }

    // All bookings (admin view)
    public List<Map<String, Object>> getAllBookings() throws SQLException {
        String sql = """
            SELECT b.booking_id, b.pnr_number, b.booking_date, b.total_amount, b.status,
                   u.full_name, u.email,
                   r.source, r.destination, s.departure_time,
                   bus.bus_name
            FROM bookings b
            JOIN users     u   ON b.user_id    = u.user_id
            JOIN schedules s   ON b.schedule_id = s.schedule_id
            JOIN routes    r   ON s.route_id    = r.route_id
            JOIN buses     bus ON s.bus_id      = bus.bus_id
            ORDER BY b.booking_date DESC
            """;
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("bookingId",     rs.getInt("booking_id"));
                m.put("pnrNumber",     rs.getString("pnr_number"));
                m.put("bookingDate",   rs.getTimestamp("booking_date").toString());
                m.put("totalAmount",   rs.getBigDecimal("total_amount"));
                m.put("status",        rs.getString("status"));
                m.put("userName",      rs.getString("full_name"));
                m.put("userEmail",     rs.getString("email"));
                m.put("source",        rs.getString("source"));
                m.put("destination",   rs.getString("destination"));
                m.put("departureTime", rs.getTimestamp("departure_time").toString());
                m.put("busName",       rs.getString("bus_name"));
                list.add(m);
            }
        }
        return list;
    }

    // Add a new bus
    public boolean addBus(String busNumber, String busName, String busType,
                           int totalSeats, String amenities) throws SQLException {
        String sql = "INSERT INTO buses (bus_number, bus_name, bus_type, total_seats, amenities) VALUES (?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, busNumber);
            ps.setString(2, busName);
            ps.setString(3, busType);
            ps.setInt(4, totalSeats);
            ps.setString(5, amenities);
            return ps.executeUpdate() > 0;
        }
    }

    // Add a new schedule
    public boolean addSchedule(int busId, int routeId, Timestamp departure,
                                Timestamp arrival, BigDecimal fare) throws SQLException {
        String sql = """
            INSERT INTO schedules (bus_id, route_id, departure_time, arrival_time, available_seats, fare)
            SELECT ?, ?, ?, ?, b.total_seats, ?
            FROM buses b WHERE b.bus_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, busId);
            ps.setInt(2, routeId);
            ps.setTimestamp(3, departure);
            ps.setTimestamp(4, arrival);
            ps.setBigDecimal(5, fare);
            ps.setInt(6, busId);
            return ps.executeUpdate() > 0;
        }
    }

    // All users
    public List<Map<String, Object>> getAllUsers() throws SQLException {
        String sql = "SELECT user_id, full_name, email, phone, role, created_at FROM users ORDER BY created_at DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId",    rs.getInt("user_id"));
                m.put("fullName",  rs.getString("full_name"));
                m.put("email",     rs.getString("email"));
                m.put("phone",     rs.getString("phone"));
                m.put("role",      rs.getString("role"));
                m.put("createdAt", rs.getTimestamp("created_at").toString());
                list.add(m);
            }
        }
        return list;
    }
}
