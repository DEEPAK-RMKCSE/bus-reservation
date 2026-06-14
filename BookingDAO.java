package com.busreservation.dao;

import com.busreservation.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/**
 * BookingDAO — complete booking lifecycle with JDBC transactions.
 */
public class BookingDAO {

    // ── Create Booking (atomic transaction) ─────────────────────────────
    /**
     * @param userId      logged-in user
     * @param scheduleId  selected schedule
     * @param seatIds     list of selected seat IDs
     * @param passengers  list of maps: {name, age, gender, seatId}
     * @param totalAmount calculated total fare
     * @return PNR number on success
     */
    public String createBooking(int userId, int scheduleId,
                                List<Integer> seatIds,
                                List<Map<String, String>> passengers,
                                BigDecimal totalAmount) throws SQLException {

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);   // ← START TRANSACTION

            // 1. Generate PNR
            String pnr = "PNR" + System.currentTimeMillis();

            // 2. Insert booking record
            int bookingId = insertBooking(conn, userId, scheduleId, totalAmount, pnr);

            // 3. Mark seats as booked
            markSeatsBooked(conn, seatIds);

            // 4. Insert passengers
            insertPassengers(conn, bookingId, passengers);

            // 5. Decrement available_seats on schedule
            updateAvailableSeats(conn, scheduleId, -seatIds.size());

            conn.commit();   // ← COMMIT
            return pnr;

        } catch (SQLException e) {
            if (conn != null) conn.rollback();   // ← ROLLBACK on error
            throw e;
        } finally {
            if (conn != null) { conn.setAutoCommit(true); conn.close(); }
        }
    }

    private int insertBooking(Connection conn, int userId, int scheduleId,
                              BigDecimal amount, String pnr) throws SQLException {
        String sql = "INSERT INTO bookings (user_id, schedule_id, total_amount, status, pnr_number) VALUES (?,?,?,'PENDING',?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, scheduleId);
            ps.setBigDecimal(3, amount);
            ps.setString(4, pnr);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
            throw new SQLException("Failed to get booking ID");
        }
    }

    private void markSeatsBooked(Connection conn, List<Integer> seatIds) throws SQLException {
        String sql = "UPDATE seats SET is_booked = TRUE WHERE seat_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int seatId : seatIds) {
                ps.setInt(1, seatId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertPassengers(Connection conn, int bookingId,
                                   List<Map<String, String>> passengers) throws SQLException {
        String sql = "INSERT INTO booking_passengers (booking_id, seat_id, name, age, gender) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map<String, String> p : passengers) {
                ps.setInt(1, bookingId);
                ps.setInt(2, Integer.parseInt(p.get("seatId")));
                ps.setString(3, p.get("name"));
                ps.setInt(4, Integer.parseInt(p.get("age")));
                ps.setString(5, p.get("gender"));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void updateAvailableSeats(Connection conn, int scheduleId, int delta) throws SQLException {
        String sql = "UPDATE schedules SET available_seats = available_seats + ? WHERE schedule_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, scheduleId);
            ps.executeUpdate();
        }
    }

    // ── Confirm booking after payment ────────────────────────────────────
    public boolean confirmBooking(int bookingId) throws SQLException {
        String sql = "UPDATE bookings SET status = 'CONFIRMED' WHERE booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    // ── Cancel booking (atomic) ──────────────────────────────────────────
    public boolean cancelBooking(int bookingId, int userId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Verify ownership & get schedule ID
            Map<String, Object> booking = getBookingById(bookingId);
            if (booking == null || (int) booking.get("userId") != userId)
                throw new SQLException("Booking not found or unauthorized");

            int scheduleId = (int) booking.get("scheduleId");

            // Count seats being freed
            int seatCount = getSeatCountForBooking(conn, bookingId);

            // Update booking status
            String cancelSql = "UPDATE bookings SET status='CANCELLED' WHERE booking_id=? AND user_id=?";
            try (PreparedStatement ps = conn.prepareStatement(cancelSql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }

            // Free up seats
            String freeSeats = """
                UPDATE seats SET is_booked = FALSE
                WHERE seat_id IN (
                    SELECT bp.seat_id FROM booking_passengers bp WHERE bp.booking_id = ?
                )""";
            try (PreparedStatement ps = conn.prepareStatement(freeSeats)) {
                ps.setInt(1, bookingId);
                ps.executeUpdate();
            }

            // Increment available_seats
            updateAvailableSeats(conn, scheduleId, seatCount);

            conn.commit();
            return true;

        } catch (SQLException e) {
            if (conn != null) conn.rollback();
            throw e;
        } finally {
            if (conn != null) { conn.setAutoCommit(true); conn.close(); }
        }
    }

    // ── Booking history for a user ───────────────────────────────────────
    public List<Map<String, Object>> getBookingHistory(int userId) throws SQLException {
        String sql = """
            SELECT b.booking_id, b.pnr_number, b.booking_date, b.total_amount, b.status,
                   r.source, r.destination, s.departure_time, s.arrival_time,
                   bus.bus_name, bus.bus_type
            FROM bookings b
            JOIN schedules s  ON b.schedule_id = s.schedule_id
            JOIN routes    r  ON s.route_id    = r.route_id
            JOIN buses     bus ON s.bus_id     = bus.bus_id
            WHERE b.user_id = ?
            ORDER BY b.booking_date DESC
            """;
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("bookingId",     rs.getInt("booking_id"));
                m.put("pnrNumber",     rs.getString("pnr_number"));
                m.put("bookingDate",   rs.getTimestamp("booking_date").toString());
                m.put("totalAmount",   rs.getBigDecimal("total_amount"));
                m.put("status",        rs.getString("status"));
                m.put("source",        rs.getString("source"));
                m.put("destination",   rs.getString("destination"));
                m.put("departureTime", rs.getTimestamp("departure_time").toString());
                m.put("arrivalTime",   rs.getTimestamp("arrival_time").toString());
                m.put("busName",       rs.getString("bus_name"));
                m.put("busType",       rs.getString("bus_type"));
                list.add(m);
            }
        }
        return list;
    }

    // ── Get booking by ID ────────────────────────────────────────────────
    public Map<String, Object> getBookingById(int bookingId) throws SQLException {
        String sql = "SELECT * FROM bookings WHERE booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("bookingId",   rs.getInt("booking_id"));
                m.put("userId",      rs.getInt("user_id"));
                m.put("scheduleId",  rs.getInt("schedule_id"));
                m.put("totalAmount", rs.getBigDecimal("total_amount"));
                m.put("status",      rs.getString("status"));
                m.put("pnrNumber",   rs.getString("pnr_number"));
                return m;
            }
        }
        return null;
    }

    private int getSeatCountForBooking(Connection conn, int bookingId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM booking_passengers WHERE booking_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
