package com.hospital.qms.model;

import java.time.LocalDateTime;

public class QueueTicket {

    public enum Priority { NORMAL, URGENT, EMERGENCY }
    public enum Status   { WAITING, SERVING, SERVED, SKIPPED }

    private int           id;
    private String        ticketNumber;
    private String        patientName;
    private String        patientPhone;
    private int           departmentId;
    private String        departmentName;
    private Priority      priority;
    private Status        status;
    private LocalDateTime issuedAt;
    private LocalDateTime servedAt;
    private Integer       counterNumber;

    public QueueTicket() {}

    // ── Getters ──────────────────────────────────────────────────────────────
    public int           getId()             { return id; }
    public String        getTicketNumber()   { return ticketNumber; }
    public String        getPatientName()    { return patientName; }
    public String        getPatientPhone()   { return patientPhone; }
    public int           getDepartmentId()   { return departmentId; }
    public String        getDepartmentName() { return departmentName; }
    public Priority      getPriority()       { return priority; }
    public Status        getStatus()         { return status; }
    public LocalDateTime getIssuedAt()       { return issuedAt; }
    public LocalDateTime getServedAt()       { return servedAt; }
    public Integer       getCounterNumber()  { return counterNumber; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(int id)                         { this.id = id; }
    public void setTicketNumber(String ticketNumber)  { this.ticketNumber = ticketNumber; }
    public void setPatientName(String patientName)    { this.patientName = patientName; }
    public void setPatientPhone(String patientPhone)  { this.patientPhone = patientPhone; }
    public void setDepartmentId(int departmentId)     { this.departmentId = departmentId; }
    public void setDepartmentName(String n)           { this.departmentName = n; }
    public void setPriority(Priority priority)        { this.priority = priority; }
    public void setStatus(Status status)              { this.status = status; }
    public void setIssuedAt(LocalDateTime issuedAt)   { this.issuedAt = issuedAt; }
    public void setServedAt(LocalDateTime servedAt)   { this.servedAt = servedAt; }
    public void setCounterNumber(Integer n)           { this.counterNumber = n; }
}
