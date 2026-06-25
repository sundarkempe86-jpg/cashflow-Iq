package com.expenseiq.dao;

import com.expenseiq.model.Transaction;
import java.util.List;

public interface TransactionDAO {
    void insert(Transaction transaction);
    List<Transaction> findByUserId(int userId);
    void updateSecurityStatus(int transactionId, String status, String threatDetails);
    void delete(int transactionId);
}
