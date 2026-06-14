package com.busreservation.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

// ══════════════════════════════════════════════════════════════
// Bus
// ══════════════════════════════════════════════════════════════
class Bus {
    private int    busId;
    private String busNumber;
    private String busName;
    private String busType;      // AC / NON_AC / SLEEPER / SEMI_SLEEPER
    private int    totalSeats;
    private String amenities;
    private boolean active;

    public int     getBusId()               { return busId; }
    public void    setBusId(int id)         { this.busId = id; }
    public String  getBusNumber()           { return busNumber; }
    public void    setBusNumber(String n)   { this.busNumber = n; }
    public String  getBusName()             { return busName; }
    public void    setBusName(String n)     { this.busName = n; }
    public String  getBusType()             { return busType; }
    public void    setBusType(String t)     { this.busType = t; }
    public int     getTotalSeats()          { return totalSeats; }
    public void    setTotalSeats(int s)     { this.totalSeats = s; }
    public String  getAmenities()           { return amenities; }
    public void    setAmenities(String a)   { this.amenities = a; }
    public boolean isActive()               { return active; }
    public void    setActive(boolean a)     { this.active = a; }
}

// ══════════════════════════════════════════════════════════════
// Route
// ══════════════════════════════════════════════════════════════
class Route {
    private int        routeId;
    private String     source;
    private String     destination;
    private BigDecimal distanceKm;
    private BigDecimal baseFare;

    public int        getRouteId()              { return routeId; }
    public void       setRouteId(int id)        { this.routeId = id; }
    public String     getSource()               { return source; }
    public void       setSource(String s)       { this.source = s; }
    public String     getDestination()          { return destination; }
    public void       setDestination(String d)  { this.destination = d; }
    public BigDecimal getDistanceKm()           { return distanceKm; }
    public void       setDistanceKm(BigDecimal d){ this.distanceKm = d; }
    public BigDecimal getBaseFare()             { return baseFare; }
    public void       setBaseFare(BigDecimal f) { this.baseFare = f; }
}

// ══════════════════════════════════════════════════════════════
// Schedule
// ══════════════════════════════════════════════════════════════
class Schedule {
    private int        scheduleId;
    private int        busId;
    private int        routeId;
    private Timestamp  departureTime;
    private Timestamp  arrivalTime;
    private int        availableSeats;
    private BigDecimal fare;
    private String     status;

    // joined fields (for display)
    private String busName;
    private String busType;
    private String busNumber;
    private String source;
    private String destination;
    private String amenities;

    public int        getScheduleId()                  { return scheduleId; }
    public void       setScheduleId(int id)            { this.scheduleId = id; }
    public int        getBusId()                       { return busId; }
    public void       setBusId(int id)                 { this.busId = id; }
    public int        getRouteId()                     { return routeId; }
    public void       setRouteId(int id)               { this.routeId = id; }
    public Timestamp  getDepartureTime()               { return departureTime; }
    public void       setDepartureTime(Timestamp t)    { this.departureTime = t; }
    public Timestamp  getArrivalTime()                 { return arrivalTime; }
    public void       setArrivalTime(Timestamp t)      { this.arrivalTime = t; }
    public int        getAvailableSeats()              { return availableSeats; }
    public void       setAvailableSeats(int s)         { this.availableSeats = s; }
    public BigDecimal getFare()                        { return fare; }
    public void       setFare(BigDecimal f)            { this.fare = f; }
    public String     getStatus()                      { return status; }
    public void       setStatus(String s)              { this.status = s; }
    public String     getBusName()                     { return busName; }
    public void       setBusName(String n)             { this.busName = n; }
    public String     getBusType()                     { return busType; }
    public void       setBusType(String t)             { this.busType = t; }
    public String     getBusNumber()                   { return busNumber; }
    public void       setBusNumber(String n)           { this.busNumber = n; }
    public String     getSource()                      { return source; }
    public void       setSource(String s)              { this.source = s; }
    public String     getDestination()                 { return destination; }
    public void       setDestination(String d)         { this.destination = d; }
    public String     getAmenities()                   { return amenities; }
    public void       setAmenities(String a)           { this.amenities = a; }
}

// ══════════════════════════════════════════════════════════════
// Seat
// ══════════════════════════════════════════════════════════════
class Seat {
    private int     seatId;
    private int     scheduleId;
    private String  seatNumber;
    private String  seatType;   // WINDOW / AISLE / MIDDLE
    private boolean booked;

    public int     getSeatId()              { return seatId; }
    public void    setSeatId(int id)        { this.seatId = id; }
    public int     getScheduleId()          { return scheduleId; }
    public void    setScheduleId(int id)    { this.scheduleId = id; }
    public String  getSeatNumber()          { return seatNumber; }
    public void    setSeatNumber(String n)  { this.seatNumber = n; }
    public String  getSeatType()            { return seatType; }
    public void    setSeatType(String t)    { this.seatType = t; }
    public boolean isBooked()               { return booked; }
    public void    setBooked(boolean b)     { this.booked = b; }
}

// ══════════════════════════════════════════════════════════════
// Booking
// ══════════════════════════════════════════════════════════════
class Booking {
    private int        bookingId;
    private int        userId;
    private int        scheduleId;
    private Timestamp  bookingDate;
    private BigDecimal totalAmount;
    private String     status;    // CONFIRMED / CANCELLED / PENDING
    private String     pnrNumber;

    // joined fields
    private String source;
    private String destination;
    private Timestamp departureTime;
    private String busName;

    public int        getBookingId()                { return bookingId; }
    public void       setBookingId(int id)          { this.bookingId = id; }
    public int        getUserId()                   { return userId; }
    public void       setUserId(int id)             { this.userId = id; }
    public int        getScheduleId()               { return scheduleId; }
    public void       setScheduleId(int id)         { this.scheduleId = id; }
    public Timestamp  getBookingDate()              { return bookingDate; }
    public void       setBookingDate(Timestamp t)   { this.bookingDate = t; }
    public BigDecimal getTotalAmount()              { return totalAmount; }
    public void       setTotalAmount(BigDecimal a)  { this.totalAmount = a; }
    public String     getStatus()                   { return status; }
    public void       setStatus(String s)           { this.status = s; }
    public String     getPnrNumber()                { return pnrNumber; }
    public void       setPnrNumber(String p)        { this.pnrNumber = p; }
    public String     getSource()                   { return source; }
    public void       setSource(String s)           { this.source = s; }
    public String     getDestination()              { return destination; }
    public void       setDestination(String d)      { this.destination = d; }
    public Timestamp  getDepartureTime()            { return departureTime; }
    public void       setDepartureTime(Timestamp t) { this.departureTime = t; }
    public String     getBusName()                  { return busName; }
    public void       setBusName(String n)          { this.busName = n; }
}

// ══════════════════════════════════════════════════════════════
// Payment
// ══════════════════════════════════════════════════════════════
class Payment {
    private int        paymentId;
    private int        bookingId;
    private BigDecimal amount;
    private String     paymentMethod;
    private String     transactionId;
    private String     status;
    private Timestamp  paidAt;

    public int        getPaymentId()                { return paymentId; }
    public void       setPaymentId(int id)          { this.paymentId = id; }
    public int        getBookingId()                { return bookingId; }
    public void       setBookingId(int id)          { this.bookingId = id; }
    public BigDecimal getAmount()                   { return amount; }
    public void       setAmount(BigDecimal a)       { this.amount = a; }
    public String     getPaymentMethod()            { return paymentMethod; }
    public void       setPaymentMethod(String m)    { this.paymentMethod = m; }
    public String     getTransactionId()            { return transactionId; }
    public void       setTransactionId(String t)    { this.transactionId = t; }
    public String     getStatus()                   { return status; }
    public void       setStatus(String s)           { this.status = s; }
    public Timestamp  getPaidAt()                   { return paidAt; }
    public void       setPaidAt(Timestamp t)        { this.paidAt = t; }
}
