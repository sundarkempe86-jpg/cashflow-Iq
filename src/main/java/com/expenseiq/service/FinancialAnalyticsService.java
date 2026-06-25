package com.expenseiq.service;

import com.expenseiq.dao.BudgetDAO;
import com.expenseiq.dao.TransactionDAO;
import com.expenseiq.model.Budget;
import com.expenseiq.model.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FinancialAnalyticsService {

    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;
    private final SecurityScannerService scanner = new SecurityScannerService();

    public FinancialAnalyticsService(TransactionDAO transactionDAO, BudgetDAO budgetDAO) {
        this.transactionDAO = transactionDAO;
        this.budgetDAO = budgetDAO;
    }

    public BigDecimal totalCredited(int userId) {
        return sumByType(userId, "CREDIT");
    }

    public BigDecimal totalDebited(int userId) {
        return sumByType(userId, "DEBIT");
    }

    public BigDecimal netBalance(int userId) {
        return totalCredited(userId).subtract(totalDebited(userId));
    }

    public Map<String, BigDecimal> categoryPercentages(int userId) {
        List<Transaction> debits = transactionDAO.findByUserId(userId).stream()
            .filter(t -> "DEBIT".equals(t.getType()))
            .collect(Collectors.toList());

        BigDecimal total = debits.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(BigDecimal.ZERO) == 0) return Map.of();

        return debits.stream().collect(Collectors.groupingBy(
            Transaction::getCategory,
            Collectors.collectingAndThen(
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add),
                sum -> sum.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP)
            )
        ));
    }

    /** Returns running cumulative net balance ordered by transaction date. */
    public List<BigDecimal> cumulativeNetBalance(int userId) {
        List<Transaction> sorted = transactionDAO.findByUserId(userId).stream()
            .sorted((a, b) -> a.getTransactionDate().compareTo(b.getTransactionDate()))
            .collect(Collectors.toList());

        BigDecimal running = BigDecimal.ZERO;
        java.util.List<BigDecimal> result = new java.util.ArrayList<>();
        for (Transaction t : sorted) {
            running = "CREDIT".equals(t.getType())
                ? running.add(t.getAmount())
                : running.subtract(t.getAmount());
            result.add(running);
        }
        return result;
    }

    /** Checks each category spend vs budget limit and prints alert if over 80%. */
    public void checkBudgetAlerts(int userId) {
        List<Budget> budgets = budgetDAO.findByUserId(userId);
        Map<String, BigDecimal> categorySpend = transactionDAO.findByUserId(userId).stream()
            .filter(t -> "DEBIT".equals(t.getType()))
            .collect(Collectors.groupingBy(
                Transaction::getCategory,
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)
            ));

        for (Budget b : budgets) {
            BigDecimal spent = categorySpend.getOrDefault(b.getCategory(), BigDecimal.ZERO);
            BigDecimal threshold = b.getMonthlyLimit().multiply(BigDecimal.valueOf(0.80));
            if (spent.compareTo(threshold) >= 0) {
                System.out.printf("[ALERT] %s: spent $%.2f / limit $%.2f (%.1f%%)%n",
                    b.getCategory(), spent, b.getMonthlyLimit(),
                    spent.multiply(BigDecimal.valueOf(100)).divide(b.getMonthlyLimit(), 1, RoundingMode.HALF_UP).doubleValue());
            }
        }
    }

    public long countFlagged(int userId) {
        return transactionDAO.findByUserId(userId).stream()
            .filter(t -> "FLAGGED".equals(t.getSecurityStatus()))
            .count();
    }

    private BigDecimal sumByType(int userId, String type) {
        return transactionDAO.findByUserId(userId).stream()
            .filter(t -> type.equals(t.getType()))
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
