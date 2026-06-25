package com.expenseiq.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Transaction {
    private int transactionId;
    private int userId;
    private String type;
    private BigDecimal amount;
    private String category;
    private String description;
    private String securityStatus;
    private String threatDetails;
    private LocalDate transactionDate;

    public Transaction() {}

    public Transaction(int transactionId, int userId, String type, BigDecimal amount,
                       String category, String description, String securityStatus,
                       String threatDetails, LocalDate transactionDate) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.type = type;
        this.amount = amount;
        this.category = category;
        this.description = description;
        this.securityStatus = securityStatus;
        this.threatDetails = threatDetails;
        this.transactionDate = transactionDate;
    }

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSecurityStatus() { return securityStatus; }
    public void setSecurityStatus(String securityStatus) { this.securityStatus = securityStatus; }
    public String getThreatDetails() { return threatDetails; }
    public void setThreatDetails(String threatDetails) { this.threatDetails = threatDetails; }
    public LocalDate getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDate transactionDate) { this.transactionDate = transactionDate; }
}
