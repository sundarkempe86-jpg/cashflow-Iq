package com.expenseiq.dao;

import com.expenseiq.model.Transaction;
import com.expenseiq.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAOImpl implements TransactionDAO {

    @Override
    public void insert(Transaction t) {
        String sql = "INSERT INTO transactions (user_id, type, amount, category, description, security_status, threat_details, transaction_date) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, t.getUserId());
            ps.setString(2, t.getType());
            ps.setBigDecimal(3, t.getAmount());
            ps.setString(4, t.getCategory());
            ps.setString(5, t.getDescription());
            ps.setString(6, t.getSecurityStatus());
            ps.setString(7, t.getThreatDetails());
            ps.setDate(8, Date.valueOf(t.getTransactionDate()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Insert transaction failed", e);
        }
    }

    @Override
    public List<Transaction> findByUserId(int userId) {
        String sql = "SELECT * FROM transactions WHERE user_id = ? ORDER BY transaction_date DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fetch transactions failed", e);
        }
        return list;
    }

    @Override
    public void updateSecurityStatus(int transactionId, String status, String threatDetails) {
        String sql = "UPDATE transactions SET security_status = ?, threat_details = ? WHERE transaction_id = ?";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, threatDetails);
            ps.setInt(3, transactionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Update security status failed", e);
        }
    }

    @Override
    public void delete(int transactionId) {
        String sql = "DELETE FROM transactions WHERE transaction_id = ?";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transactionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Delete transaction failed", e);
        }
    }

    private Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(
            rs.getInt("transaction_id"),
            rs.getInt("user_id"),
            rs.getString("type"),
            rs.getBigDecimal("amount"),
            rs.getString("category"),
            rs.getString("description"),
            rs.getString("security_status"),
            rs.getString("threat_details"),
            rs.getDate("transaction_date").toLocalDate()
        );
    }
}
