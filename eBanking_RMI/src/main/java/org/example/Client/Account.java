package org.example.Client;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Account implements Serializable {
    private String accountNumber;
    private double balance;
    private List<String> history;
    
    public Account() {
        this.history = new ArrayList<>();
    }
    
    public Account(String accountNumber, double balance) {
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.history = new ArrayList<>();
    }
    
    public String getAccountNumber() {
        return accountNumber;
    }
    
    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }
    
    public double getBalance() {
        return balance;
    }
    
    public void setBalance(double balance) {
        this.balance = balance;
    }
    
    public List<String> getHistory() {
        return history;
    }
    
    public void setHistory(List<String> history) {
        this.history = history;
    }
    
    public void addHistory(String record) {
        this.history.add(record);
    }
}
