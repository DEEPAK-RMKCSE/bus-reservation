# 🚌 SwiftBus — Bus Reservation System
Complete full-stack Java web application with JDBC + MySQL + Servlet backend.

---

## 📁 Project Structure

```
bus-reservation/
├── frontend/
│   └── bus-reservation-frontend.html   ← All pages in one file
│
├── backend/
│   ├── pom.xml                         ← Maven dependencies
│   └── src/main/java/com/busreservation/
│       ├── util/
│       │   └── DBConnection.java       ← JDBC connection
│       ├── model/
│       │   ├── User.java
│       │   └── Models.java             ← Bus, Route, Schedule, Booking, Payment
│       ├── dao/
│       │   ├── UserDAO.java            ← User CRUD
│       │   ├── ScheduleDAO.java        ← Search buses, seat layout
│       │   ├── BookingDAO.java         ← Book, cancel, history
│       │   └── PaymentAndAdminDAO.java ← Payments + Admin stats
│       └── servlet/
│           └── Servlets.java           ← All HTTP Servlets
│
└── database/
    └── schema.sql                      ← Full DB schema + seed data
```

---

## ⚙️ Setup Instructions

### 1. Database Setup
```sql
-- Run in MySQL Workbench or CLI
source database/schema.sql;
```

### 2. Configure JDBC
Edit `DBConnection.java`:
```java
private static final String DB_URL      = "jdbc:mysql://localhost:3306/bus_reservation_db";
private static final String DB_USER     = "root";
private static final String DB_PASSWORD = "your_password";
```

### 3. Maven Dependencies (pom.xml includes)
- `com.mysql:mysql-connector-j:8.3.0`   ← JDBC Driver
- `org.mindrot:jbcrypt:0.4`             ← Password hashing
- `jakarta.servlet-api:6.0.0`           ← Servlet API
- `jakarta.servlet.jsp.jstl`            ← JSP JSTL

### 4. Build & Deploy
```bash
cd backend
mvn clean package
# Deploy bus-reservation.war to Tomcat 10+ webapps/
```

### 5. Frontend
- Serve the HTML file via Tomcat's `webapp/` folder
- Or open directly in browser for the standalone demo

---

## 🔗 Servlet URL Mapping

| Method | URL               | Description              |
|--------|-------------------|--------------------------|
| POST   | /register         | Register new user        |
| POST   | /login            | Login & create session   |
| GET    | /logout           | Invalidate session       |
| GET    | /search-buses     | Search by route + date   |
| GET    | /seat-layout      | Get seat map for schedule|
| POST   | /book             | Create booking (atomic)  |
| POST   | /payment          | Process payment          |
| POST   | /cancel-booking   | Cancel + refund          |
| GET    | /booking-history  | User's booking history   |
| GET    | /admin/dashboard  | Admin panel              |

---

## 🗄️ Database Tables

| Table                 | Purpose                        |
|-----------------------|--------------------------------|
| `users`               | Login accounts (USER / ADMIN)  |
| `buses`               | Bus details, type, seats       |
| `routes`              | Source → destination, fare     |
| `schedules`           | Bus + Route + date/time        |
| `seats`               | Individual seat availability   |
| `bookings`            | Booking records with PNR       |
| `booking_passengers`  | Passenger info per booking     |
| `payments`            | Payment transactions           |

---

## 🔐 Security Features
- Passwords hashed with **BCrypt** (never stored plain)
- **PreparedStatements** everywhere (SQL injection proof)
- Session-based authentication
- Admin role checked on every admin route
- JDBC **transactions** for booking (atomic seat locking)

---

## 🧪 Test Login Credentials
| Role  | Email                   | Password |
|-------|-------------------------|----------|
| Admin | admin@busreserve.com    | admin123 |
| User  | john@example.com        | john123  |

*(Update the hashed passwords in the DB seed after running BCrypt)*
