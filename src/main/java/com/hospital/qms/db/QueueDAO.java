package com.hospital.qms.db;

import com.hospital.qms.model.Department;
import com.hospital.qms.model.QueueTicket;
import com.hospital.qms.model.QueueTicket.Priority;
import com.hospital.qms.model.QueueTicket.Status;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class QueueDAO {

    // ── Departments ───────────────────────────────────────────────────────────

    public List<Department> getAllDepartments() throws SQLException {
        List<Department> list = new ArrayList<>();
        String sql = "SELECT id, name, code FROM departments ORDER BY name";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Department(rs.getInt("id"), rs.getString("name"), rs.getString("code")));
            }
        }
        return list;
    }

    // ── Ticket generation ────────────────────────────────────────────────────

    /**
     * Generates the next ticket number for a department, e.g. "GEN-004".
     */
    public String generateTicketNumber(String deptCode) throws SQLException {
        String sql = "SELECT COUNT(*) FROM queue_tickets qt "
                   + "JOIN departments d ON qt.department_id = d.id "
                   + "WHERE d.code = ? AND DATE(qt.issued_at) = CURDATE()";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, deptCode);
            ResultSet rs = ps.executeQuery();
            int count = rs.next() ? rs.getInt(1) : 0;
            return deptCode + "-" + String.format("%03d", count + 1);
        }
    }

    /** Inserts a new ticket and returns its generated ID. */
    public int issueTicket(QueueTicket ticket) throws SQLException {
        String sql = "INSERT INTO queue_tickets "
                   + "(ticket_number, patient_name, patient_phone, department_id, priority, status) "
                   + "VALUES (?, ?, ?, ?, ?, 'WAITING')";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ticket.getTicketNumber());
            ps.setString(2, ticket.getPatientName());
            ps.setString(3, ticket.getPatientPhone());
            ps.setInt(4, ticket.getDepartmentId());
            ps.setString(5, ticket.getPriority().name());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    // ── Queue retrieval ───────────────────────────────────────────────────────

    /** All WAITING tickets for today, sorted by priority (EMERGENCY first) then issue time. */
    public List<QueueTicket> getWaitingQueue() throws SQLException {
        String sql = "SELECT qt.*, d.name AS dept_name, d.code AS dept_code "
                   + "FROM queue_tickets qt JOIN departments d ON qt.department_id = d.id "
                   + "WHERE qt.status = 'WAITING' AND DATE(qt.issued_at) = CURDATE() "
                   + "ORDER BY FIELD(qt.priority,'EMERGENCY','URGENT','NORMAL'), qt.issued_at ASC";
        return fetchTickets(sql);
    }

    /** All tickets for today (all statuses) for the display board. */
    public List<QueueTicket> getTodayTickets() throws SQLException {
        String sql = "SELECT qt.*, d.name AS dept_name, d.code AS dept_code "
                   + "FROM queue_tickets qt JOIN departments d ON qt.department_id = d.id "
                   + "WHERE DATE(qt.issued_at) = CURDATE() "
                   + "ORDER BY qt.issued_at DESC";
        return fetchTickets(sql);
    }

    /** Tickets currently being SERVED (for display board). */
    public List<QueueTicket> getServingNow() throws SQLException {
        String sql = "SELECT qt.*, d.name AS dept_name, d.code AS dept_code "
                   + "FROM queue_tickets qt JOIN departments d ON qt.department_id = d.id "
                   + "WHERE qt.status = 'SERVING' AND DATE(qt.issued_at) = CURDATE() "
                   + "ORDER BY qt.counter_number ASC";
        return fetchTickets(sql);
    }

    // ── Status updates ────────────────────────────────────────────────────────

    /** Calls the next WAITING ticket for a given counter. */
    public QueueTicket callNext(int counterNumber) throws SQLException {
        // Find next waiting ticket
        String findSql = "SELECT qt.*, d.name AS dept_name, d.code AS dept_code "
                       + "FROM queue_tickets qt JOIN departments d ON qt.department_id = d.id "
                       + "WHERE qt.status = 'WAITING' AND DATE(qt.issued_at) = CURDATE() "
                       + "ORDER BY FIELD(qt.priority,'EMERGENCY','URGENT','NORMAL'), qt.issued_at ASC LIMIT 1";
        List<QueueTicket> found = fetchTickets(findSql);
        if (found.isEmpty()) return null;

        QueueTicket next = found.get(0);
        String updateSql = "UPDATE queue_tickets SET status='SERVING', counter_number=? WHERE id=?";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(updateSql)) {
            ps.setInt(1, counterNumber);
            ps.setInt(2, next.getId());
            ps.executeUpdate();
        }
        next.setStatus(Status.SERVING);
        next.setCounterNumber(counterNumber);
        return next;
    }

    public void markServed(int ticketId) throws SQLException {
        String sql = "UPDATE queue_tickets SET status='SERVED', served_at=NOW() WHERE id=?";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.executeUpdate();
        }
    }

    public void markSkipped(int ticketId) throws SQLException {
        String sql = "UPDATE queue_tickets SET status='SKIPPED' WHERE id=?";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.executeUpdate();
        }
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    public int countWaiting()  throws SQLException { return countByStatus("WAITING"); }
    public int countServing()  throws SQLException { return countByStatus("SERVING"); }
    public int countServed()   throws SQLException { return countByStatus("SERVED");  }

    private int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM queue_tickets WHERE status=? AND DATE(issued_at)=CURDATE()";
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private List<QueueTicket> fetchTickets(String sql) throws SQLException {
        List<QueueTicket> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                QueueTicket t = new QueueTicket();
                t.setId(rs.getInt("id"));
                t.setTicketNumber(rs.getString("ticket_number"));
                t.setPatientName(rs.getString("patient_name"));
                t.setPatientPhone(rs.getString("patient_phone"));
                t.setDepartmentId(rs.getInt("department_id"));
                t.setDepartmentName(rs.getString("dept_name"));
                t.setPriority(Priority.valueOf(rs.getString("priority")));
                t.setStatus(Status.valueOf(rs.getString("status")));
                Timestamp issued = rs.getTimestamp("issued_at");
                if (issued != null) t.setIssuedAt(issued.toLocalDateTime());
                Timestamp served = rs.getTimestamp("served_at");
                if (served != null) t.setServedAt(served.toLocalDateTime());
                int counter = rs.getInt("counter_number");
                if (!rs.wasNull()) t.setCounterNumber(counter);
                list.add(t);
            }
        }
        return list;
    }
}
