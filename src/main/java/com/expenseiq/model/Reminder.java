package com.expenseiq.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Reminder {
    private int reminderId;
    private int userId;
    private String personName;
    private BigDecimal amount;
    private String direction; // I_OWE or THEY_OWE
    private String note;
    private LocalDate dueDate;
    private boolean settled;

    public Reminder() {}

    public Reminder(int reminderId, int userId, String personName, BigDecimal amount,
                    String direction, String note, LocalDate dueDate, boolean settled) {
        this.reminderId = reminderId;
        this.userId = userId;
        this.personName = personName;
        this.amount = amount;
        this.direction = direction;
        this.note = note;
        this.dueDate = dueDate;
        this.settled = settled;
    }

    public int getReminderId()        { return reminderId; }
    public void setReminderId(int v)  { this.reminderId = v; }
    public int getUserId()            { return userId; }
    public void setUserId(int v)      { this.userId = v; }
    public String getPersonName()     { return personName; }
    public void setPersonName(String v){ this.personName = v; }
    public BigDecimal getAmount()     { return amount; }
    public void setAmount(BigDecimal v){ this.amount = v; }
    public String getDirection()      { return direction; }
    public void setDirection(String v){ this.direction = v; }
    public String getNote()           { return note; }
    public void setNote(String v)     { this.note = v; }
    public LocalDate getDueDate()     { return dueDate; }
    public void setDueDate(LocalDate v){ this.dueDate = v; }
    public boolean isSettled()        { return settled; }
    public void setSettled(boolean v) { this.settled = v; }
}
