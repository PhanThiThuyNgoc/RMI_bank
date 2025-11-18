package org.example.Server;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.io.*;
import java.util.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.example.Client.Account;
import org.example.Client.ClientCallback;

import java.lang.reflect.Type;

public class BankingServer extends UnicastRemoteObject implements BankingService {
    private static final String DATA_FILE = "accounts.json";
    private Map<String, Account> accounts;
    private Map<String, ClientCallback> loggedInClients;
    private Gson gson;
    
    protected BankingServer() throws RemoteException {
        super();
        this.accounts = new HashMap<>();
        this.loggedInClients = new HashMap<>();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadAccounts();
    }
    
    private void loadAccounts() {
        try {
            File file = new File(DATA_FILE);
            if (!file.exists()) {
                createDefaultAccounts();
                return;
            }
            
            FileReader reader = new FileReader(file);
            Type accountListType = new TypeToken<ArrayList<Account>>(){}.getType();
            List<Account> accountList = gson.fromJson(reader, accountListType);
            reader.close();
            
            if (accountList != null) {
                for (Account acc : accountList) {
                    accounts.put(acc.getAccountNumber(), acc);
                }
            }
            
            System.out.println("Loaded " + accounts.size() + " accounts from file.");
        } catch (Exception e) {
            System.err.println("Error loading accounts: " + e.getMessage());
            createDefaultAccounts();
        }
    }
    
    private void createDefaultAccounts() {
        accounts.put("12345", new Account("12345", 5000));
        accounts.put("67890", new Account("67890", 10000));
        accounts.put("11111", new Account("11111", 7500));
        saveAccounts();
        System.out.println("Created default accounts.");
    }
    
    private synchronized void saveAccounts() {
        try {
            FileWriter writer = new FileWriter(DATA_FILE);
            List<Account> accountList = new ArrayList<>(accounts.values());
            gson.toJson(accountList, writer);
            writer.close();
        } catch (IOException e) {
            System.err.println("Error saving accounts: " + e.getMessage());
        }
    }
    
    @Override
    public synchronized boolean login(String accountNumber, ClientCallback callback) throws RemoteException {
        if (!accounts.containsKey(accountNumber)) {
            Account newAccount = new Account(accountNumber, 0.0);
            accounts.put(accountNumber, newAccount);
            saveAccounts();
            System.out.println("Created new account: " + accountNumber);
        }
        
        loggedInClients.put(accountNumber, callback);
        System.out.println("Client logged in: " + accountNumber);
        return true;
    }
    
    @Override
    public synchronized double checkBalance(String accountNumber) throws RemoteException {
        Account account = accounts.get(accountNumber);
        if (account != null) {
            return account.getBalance();
        }
        return -1;
    }
    
    @Override
    public synchronized boolean deposit(String accountNumber, double amount) throws RemoteException {
        Account account = accounts.get(accountNumber);
        if (account != null && amount > 0) {
            double newBalance = account.getBalance() + amount;
            account.setBalance(newBalance);
            account.addHistory("Đã nạp: " + amount + "    Số dư hiện tại: " + newBalance);
            saveAccounts();
            System.out.println("Deposit: " + accountNumber + " + " + amount);
            return true;
        }
        return false;
    }
    
    @Override
    public synchronized boolean withdraw(String accountNumber, double amount) throws RemoteException {
        Account account = accounts.get(accountNumber);
        if (account != null && amount > 0 && account.getBalance() >= amount) {
            double newBalance = account.getBalance() - amount;
            account.setBalance(newBalance);
            account.addHistory("Đã rút: " + amount + "    Số dư hiện tại: " + newBalance);
            saveAccounts();
            System.out.println("Withdraw: " + accountNumber + " - " + amount);
            return true;
        }
        return false;
    }
    
    @Override
    public synchronized boolean transfer(String fromAccount, String toAccount, double amount, String content) throws RemoteException {
        Account from = accounts.get(fromAccount);
        Account to = accounts.get(toAccount);
        
        if (from != null && to != null && amount > 0 && from.getBalance() >= amount) {
            double originalFromBalance = from.getBalance();
            double originalToBalance = to.getBalance();
            
            from.setBalance(from.getBalance() - amount);
            to.setBalance(to.getBalance() + amount);
            
            String contentStr = (content == null || content.trim().isEmpty()) ? "Không có" : content;
            from.addHistory("Đã chuyển: " + amount + " đến TK: " + toAccount + "    Nội dung: " + contentStr + "    Số dư hiện tại: " + from.getBalance());
            to.addHistory("Đã nhận: " + amount + "    Người chuyển: " + fromAccount + "    Nội dung: " + contentStr);
            
            saveAccounts();
            
            boolean receiverNotified = false;
            ClientCallback toCallback = loggedInClients.get(toAccount);
            if (toCallback != null) {
                try {
                    toCallback.notifyTransferReceived(fromAccount, amount, contentStr);
                    receiverNotified = true;
                    System.out.println("Notified receiver: " + toAccount);
                } catch (RemoteException e) {
                    System.err.println("Failed to notify receiver: " + toAccount);
                }
            }
            
            ClientCallback fromCallback = loggedInClients.get(fromAccount);
            if (fromCallback != null) {
                try {
                    fromCallback.notifyTransferSuccess(toAccount, amount, contentStr);
                    System.out.println("Notified sender: " + fromAccount);
                } catch (RemoteException e) {
                    System.err.println("Failed to notify sender: " + fromAccount);
                }
            }
            
            System.out.println("Transfer completed: " + fromAccount + " -> " + toAccount + ": " + amount);
            return true;
        }
        return false;
    }
    
    @Override
    public synchronized String getAccountHistory(String accountNumber) throws RemoteException {
        Account account = accounts.get(accountNumber);
        if (account != null) {
            StringBuilder history = new StringBuilder();
            history.append("Số dư hiện tại: ").append(account.getBalance()).append("\n");
            for (String record : account.getHistory()) {
                history.append(record).append("\n");
            }
            return history.toString();
        }
        return "Không tìm thấy tài khoản";
    }
    
    @Override
    public synchronized void logout(String accountNumber) throws RemoteException {
        loggedInClients.remove(accountNumber);
        System.out.println("Client logged out: " + accountNumber);
    }
    
    public static void main(String[] args) {
        try {
            BankingServer server = new BankingServer();
            Registry registry = LocateRegistry.createRegistry(1099);
            registry.rebind("BankingService", server);
            System.out.println("Banking Server is running on port 1099...");
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
