package com.busreservation.servlet;

// ─────────────────────────────────────────────────────────────────────────────
// All Servlets in one file for easy reference.
// In a real project, split each class into its own .java file.
// ─────────────────────────────────────────────────────────────────────────────

import com.busreservation.dao.*;
import com.busreservation.model.User;
import com.busreservation.util.DBConnection;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import org.mindrot.jbcrypt.BCrypt;          // add bcrypt jar to pom.xml

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.*;

// ══════════════════════════════════════════════════════════════
// RegisterServlet  →  POST /register
// ══════════════════════════════════════════════════════════════
@WebServlet("/register")
class RegisterServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        String fullName = req.getParameter("fullName");
        String email    = req.getParameter("email");
        String phone    = req.getParameter("phone");
        String password = req.getParameter("password");

        // Basic validation
        if (fullName == null || email == null || password == null
                || fullName.isBlank() || email.isBlank() || password.isBlank()) {
            req.setAttribute("error", "All fields are required.");
            req.getRequestDispatcher("/register.html").forward(req, res);
            return;
        }

        try {
            UserDAO dao = new UserDAO();
            if (dao.emailExists(email)) {
                req.setAttribute("error", "Email already registered.");
                req.getRequestDispatcher("/register.html").forward(req, res);
                return;
            }

            User user = new User(fullName, email, phone, BCrypt.hashpw(password, BCrypt.gensalt()));
            dao.registerUser(user);
            res.sendRedirect(req.getContextPath() + "/login.html?registered=true");

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// LoginServlet  →  POST /login
// ══════════════════════════════════════════════════════════════
@WebServlet("/login")
class LoginServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        String email    = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            UserDAO dao = new UserDAO();
            User user   = dao.getUserByEmail(email);

            if (user == null || !BCrypt.checkpw(password, user.getPassword())) {
                req.setAttribute("error", "Invalid email or password.");
                req.getRequestDispatcher("/login.html").forward(req, res);
                return;
            }

            // Store user in session
            HttpSession session = req.getSession(true);
            session.setAttribute("userId",   user.getUserId());
            session.setAttribute("userName", user.getFullName());
            session.setAttribute("userRole", user.getRole());

            if ("ADMIN".equals(user.getRole())) {
                res.sendRedirect(req.getContextPath() + "/admin/dashboard.html");
            } else {
                res.sendRedirect(req.getContextPath() + "/index.html");
            }

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// LogoutServlet  →  GET /logout
// ══════════════════════════════════════════════════════════════
@WebServlet("/logout")
class LogoutServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.getSession().invalidate();
        res.sendRedirect(req.getContextPath() + "/login.html");
    }
}

// ══════════════════════════════════════════════════════════════
// SearchBusServlet  →  GET /search-buses
// ══════════════════════════════════════════════════════════════
@WebServlet("/search-buses")
class SearchBusServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        String source      = req.getParameter("source");
        String destination = req.getParameter("destination");
        String travelDate  = req.getParameter("travelDate");

        try {
            ScheduleDAO dao = new ScheduleDAO();
            List<Map<String, Object>> results = dao.searchSchedules(source, destination, travelDate);

            req.setAttribute("buses",       results);
            req.setAttribute("source",      source);
            req.setAttribute("destination", destination);
            req.setAttribute("travelDate",  travelDate);
            req.getRequestDispatcher("/search-results.jsp").forward(req, res);

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// SeatLayoutServlet  →  GET /seat-layout?scheduleId=X
// ══════════════════════════════════════════════════════════════
@WebServlet("/seat-layout")
class SeatLayoutServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        requireLogin(req, res);

        int scheduleId = Integer.parseInt(req.getParameter("scheduleId"));
        try {
            ScheduleDAO dao = new ScheduleDAO();
            List<Map<String, Object>> seats    = dao.getSeatLayout(scheduleId);
            Map<String, Object>       schedule = dao.getScheduleById(scheduleId);

            req.setAttribute("seats",    seats);
            req.setAttribute("schedule", schedule);
            req.getRequestDispatcher("/seat-layout.jsp").forward(req, res);

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void requireLogin(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
        }
    }
}

// ══════════════════════════════════════════════════════════════
// BookingServlet  →  POST /book
// ══════════════════════════════════════════════════════════════
@WebServlet("/book")
class BookingServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        int userId     = (int) session.getAttribute("userId");
        int scheduleId = Integer.parseInt(req.getParameter("scheduleId"));
        String[] selectedSeats = req.getParameterValues("seatIds");
        BigDecimal fare        = new BigDecimal(req.getParameter("fare"));

        // Build passenger list from form
        int passengerCount = selectedSeats.length;
        List<Map<String, String>> passengers = new ArrayList<>();
        for (int i = 0; i < passengerCount; i++) {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("seatId", selectedSeats[i]);
            p.put("name",   req.getParameter("pName_"   + i));
            p.put("age",    req.getParameter("pAge_"    + i));
            p.put("gender", req.getParameter("pGender_" + i));
            passengers.add(p);
        }

        List<Integer> seatIds = new ArrayList<>();
        for (String s : selectedSeats) seatIds.add(Integer.parseInt(s));

        BigDecimal total = fare.multiply(BigDecimal.valueOf(passengerCount));

        try {
            BookingDAO dao = new BookingDAO();
            String pnr     = dao.createBooking(userId, scheduleId, seatIds, passengers, total);

            // Store booking info in session for payment page
            session.setAttribute("pendingPnr",      pnr);
            session.setAttribute("pendingAmount",    total);
            session.setAttribute("pendingScheduleId", scheduleId);

            res.sendRedirect(req.getContextPath() + "/payment.html");

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// PaymentServlet  →  POST /payment
// ══════════════════════════════════════════════════════════════
@WebServlet("/payment")
class PaymentServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        String method      = req.getParameter("paymentMethod");
        // In production: integrate real payment gateway here
        String transactionId = "TXN" + System.currentTimeMillis();

        String pnr         = (String)     session.getAttribute("pendingPnr");
        BigDecimal amount  = (BigDecimal) session.getAttribute("pendingAmount");

        try {
            // Lookup booking ID from PNR
            String sql = "SELECT booking_id FROM bookings WHERE pnr_number = ?";
            int bookingId;
            try (var conn = DBConnection.getConnection();
                 var ps   = conn.prepareStatement(sql)) {
                ps.setString(1, pnr);
                var rs = ps.executeQuery();
                if (!rs.next()) throw new ServletException("Booking not found for PNR: " + pnr);
                bookingId = rs.getInt("booking_id");
            }

            // Process payment record
            PaymentDAO paymentDAO = new PaymentDAO();
            paymentDAO.processPayment(bookingId, amount, method, transactionId);

            // Confirm booking
            BookingDAO bookingDAO = new BookingDAO();
            bookingDAO.confirmBooking(bookingId);

            // Clean session
            session.removeAttribute("pendingPnr");
            session.removeAttribute("pendingAmount");
            session.removeAttribute("pendingScheduleId");

            res.sendRedirect(req.getContextPath() + "/booking-confirmation.html?pnr=" + pnr);

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// CancelBookingServlet  →  POST /cancel-booking
// ══════════════════════════════════════════════════════════════
@WebServlet("/cancel-booking")
class CancelBookingServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        int userId    = (int) session.getAttribute("userId");
        int bookingId = Integer.parseInt(req.getParameter("bookingId"));

        try {
            BookingDAO dao = new BookingDAO();
            dao.cancelBooking(bookingId, userId);

            // Refund payment if exists
            PaymentDAO paymentDAO = new PaymentDAO();
            paymentDAO.refundPayment(bookingId);

            res.sendRedirect(req.getContextPath() + "/booking-history.html?cancelled=true");

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// BookingHistoryServlet  →  GET /booking-history
// ══════════════════════════════════════════════════════════════
@WebServlet("/booking-history")
class BookingHistoryServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        int userId = (int) session.getAttribute("userId");
        try {
            BookingDAO dao = new BookingDAO();
            List<Map<String, Object>> history = dao.getBookingHistory(userId);

            req.setAttribute("bookings", history);
            req.getRequestDispatcher("/booking-history.jsp").forward(req, res);

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}

// ══════════════════════════════════════════════════════════════
// AdminDashboardServlet  →  GET /admin/dashboard
// ══════════════════════════════════════════════════════════════
@WebServlet("/admin/dashboard")
class AdminDashboardServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        requireAdmin(req, res);
        try {
            AdminDAO dao = new AdminDAO();
            req.setAttribute("stats",    dao.getDashboardStats());
            req.setAttribute("bookings", dao.getAllBookings());
            req.setAttribute("users",    dao.getAllUsers());
            req.getRequestDispatcher("/admin/dashboard.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void requireAdmin(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("userRole"))) {
            res.sendRedirect(req.getContextPath() + "/login.html");
        }
    }
}
