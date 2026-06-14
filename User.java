package com.busreservation.model;

import java.sql.Timestamp;

public class User {
    private int userId;
    private String fullName;
    private String email;
    private String phone;
    private String password;
    private String role;         // USER | ADMIN
    private Timestamp createdAt;

    public User() {}

    public User(String fullName, String email, String phone, String password) {
        this.fullName = fullName;
        this.email    = email;
        this.phone    = phone;
        this.password = password;
        this.role     = "USER";
    }

    // ── Getters & Setters ──────────────────────────────────────────────────

    public int       getUserId()              { return userId; }
    public void      setUserId(int userId)    { this.userId = userId; }

    public String    getFullName()            { return fullName; }
    public void      setFullName(String n)    { this.fullName = n; }

    public String    getEmail()               { return email; }
    public void      setEmail(String e)       { this.email = e; }

    public String    getPhone()               { return phone; }
    public void      setPhone(String p)       { this.phone = p; }

    public String    getPassword()            { return password; }
    public void      setPassword(String pw)   { this.password = pw; }

    public String    getRole()                { return role; }
    public void      setRole(String role)     { this.role = role; }

    public Timestamp getCreatedAt()           { return createdAt; }
    public void      setCreatedAt(Timestamp t){ this.createdAt = t; }
}
