package com.expenseiq.dao;

import com.expenseiq.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsDAOImpl {

    /**
     * DAY — hourly aggregation for today.
     * Returns list of {label, credit, debit}
     */
    public List<Map<String, Object>> aggregateDay(int userId) {
        String sql = """
            SELECT HOUR(created_at) AS label,
                   SUM(CASE WHEN type='CREDIT' THEN amount ELSE 0 END) AS credit,
                   SUM(CASE WHEN type='DEBIT'  THEN amount ELSE 0 END) AS debit
            FROM transactions
            WHERE user_id = ? AND DATE(transaction_date) = CURDATE()
            GROUP BY HOUR(created_at)
            ORDER BY label
            """;
        return query(sql, userId);
    }

    /**
     * WEEK — daily aggregation for the trailing 7 days.
     */
    public List<Map<String, Object>> aggregateWeek(int userId) {
        String sql = """
            SELECT DATE_FORMAT(transaction_date, '%a %d') AS label,
                   SUM(CASE WHEN type='CREDIT' THEN amount ELSE 0 END) AS credit,
                   SUM(CASE WHEN type='DEBIT'  THEN amount ELSE 0 END) AS debit
            FROM transactions
            WHERE user_id = ? AND transaction_date >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            GROUP BY transaction_date
            ORDER BY transaction_date
            """;
        return query(sql, userId);
    }

    /**
     * MONTH — daily aggregation for the current calendar month.
     */
    public List<Map<String, Object>> aggregateMonth(int userId) {
        String sql = """
            SELECT DAY(transaction_date) AS label,
                   SUM(CASE WHEN type='CREDIT' THEN amount ELSE 0 END) AS credit,
                   SUM(CASE WHEN type='DEBIT'  THEN amount ELSE 0 END) AS debit
            FROM transactions
            WHERE user_id = ?
              AND MONTH(transaction_date) = MONTH(CURDATE())
              AND YEAR(transaction_date)  = YEAR(CURDATE())
            GROUP BY DAY(transaction_date)
            ORDER BY label
            """;
        return query(sql, userId);
    }

    /**
     * YEAR — monthly aggregation for the past 12 months.
     */
    public List<Map<String, Object>> aggregateYear(int userId) {
        String sql = """
            SELECT DATE_FORMAT(transaction_date, '%b %Y') AS label,
                   SUM(CASE WHEN type='CREDIT' THEN amount ELSE 0 END) AS credit,
                   SUM(CASE WHEN type='DEBIT'  THEN amount ELSE 0 END) AS debit
            FROM transactions
            WHERE user_id = ? AND transaction_date >= DATE_SUB(CURDATE(), INTERVAL 11 MONTH)
            GROUP BY YEAR(transaction_date), MONTH(transaction_date)
            ORDER BY YEAR(transaction_date), MONTH(transaction_date)
            """;
        return query(sql, userId);
    }

    private List<Map<String, Object>> query(String sql, int userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("label",  rs.getString("label"));
                    row.put("credit", rs.getBigDecimal("credit"));
                    row.put("debit",  rs.getBigDecimal("debit"));
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Analytics query failed", e);
        }
        return result;
    }
}
