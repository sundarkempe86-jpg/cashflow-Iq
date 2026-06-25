package com.expenseiq.dao;

import com.expenseiq.model.Reminder;
import com.expenseiq.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReminderDAOImpl {

    public void insert(Reminder r) {
        String sql = "INSERT INTO reminders (user_id, person_name, amount, direction, note, due_date) VALUES (?,?,?,?,?,?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUserId());
            ps.setString(2, r.getPersonName());
            ps.setBigDecimal(3, r.getAmount());
            ps.setString(4, r.getDirection());
            ps.setString(5, r.getNote());
            ps.setDate(6, r.getDueDate() != null ? Date.valueOf(r.getDueDate()) : null);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) r.setReminderId(keys.getInt(1));
            }
        } catch (SQLException e) { throw new RuntimeException("Insert reminder failed", e); }
    }

    public List<Reminder> findByUserId(int userId) {
        String sql = "SELECT * FROM reminders WHERE user_id = ? ORDER BY is_settled ASC, due_date ASC";
        List<Reminder> list = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { throw new RuntimeException("Fetch reminders failed", e); }
        return list;
    }

    public void settle(int reminderId) {
        String sql = "UPDATE reminders SET is_settled = 1 WHERE reminder_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reminderId);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("Settle reminder failed", e); }
    }

    public void delete(int reminderId) {
        String sql = "DELETE FROM reminders WHERE reminder_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reminderId);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("Delete reminder failed", e); }
    }

    private Reminder map(ResultSet rs) throws SQLException {
        Date dd = rs.getDate("due_date");
        return new Reminder(
            rs.getInt("reminder_id"), rs.getInt("user_id"),
            rs.getString("person_name"), rs.getBigDecimal("amount"),
            rs.getString("direction"), rs.getString("note"),
            dd != null ? dd.toLocalDate() : null,
            rs.getInt("is_settled") == 1
        );
    }
}
