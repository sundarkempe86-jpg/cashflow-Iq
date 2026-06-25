package com.expenseiq.dao;

import com.expenseiq.model.Budget;
import com.expenseiq.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BudgetDAOImpl implements BudgetDAO {

    @Override
    public void insert(Budget b) {
        String sql = "INSERT INTO budgets (user_id, category, monthly_limit) VALUES (?,?,?)";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, b.getUserId());
            ps.setString(2, b.getCategory());
            ps.setBigDecimal(3, b.getMonthlyLimit());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Insert budget failed", e);
        }
    }

    @Override
    public List<Budget> findByUserId(int userId) {
        String sql = "SELECT * FROM budgets WHERE user_id = ?";
        List<Budget> list = new ArrayList<>();
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Fetch budgets failed", e);
        }
        return list;
    }

    @Override
    public void update(Budget b) {
        String sql = "UPDATE budgets SET monthly_limit = ? WHERE budget_id = ?";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, b.getMonthlyLimit());
            ps.setInt(2, b.getBudgetId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Update budget failed", e);
        }
    }

    @Override
    public void delete(int budgetId) {
        String sql = "DELETE FROM budgets WHERE budget_id = ?";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, budgetId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Delete budget failed", e);
        }
    }

    private Budget map(ResultSet rs) throws SQLException {
        return new Budget(
            rs.getInt("budget_id"),
            rs.getInt("user_id"),
            rs.getString("category"),
            rs.getBigDecimal("monthly_limit")
        );
    }
}
