package com.expenseiq.dao;

import com.expenseiq.model.Budget;
import java.util.List;

public interface BudgetDAO {
    void insert(Budget budget);
    List<Budget> findByUserId(int userId);
    void update(Budget budget);
    void delete(int budgetId);
}
