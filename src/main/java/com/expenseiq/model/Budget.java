package com.expenseiq.model;

import java.math.BigDecimal;

public class Budget {
    private int budgetId;
    private int userId;
    private String category;
    private BigDecimal monthlyLimit;

    public Budget() {}

    public Budget(int budgetId, int userId, String category, BigDecimal monthlyLimit) {
        this.budgetId = budgetId;
        this.userId = userId;
        this.category = category;
        this.monthlyLimit = monthlyLimit;
    }

    public int getBudgetId() { return budgetId; }
    public void setBudgetId(int budgetId) { this.budgetId = budgetId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getMonthlyLimit() { return monthlyLimit; }
    public void setMonthlyLimit(BigDecimal monthlyLimit) { this.monthlyLimit = monthlyLimit; }
}
