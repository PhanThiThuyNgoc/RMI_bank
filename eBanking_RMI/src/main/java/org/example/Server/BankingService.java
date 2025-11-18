package org.example.Server;

import org.example.Client.ClientCallback;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface BankingService extends Remote {
    boolean login(String accountNumber, ClientCallback callback) throws RemoteException;
    
    double checkBalance(String accountNumber) throws RemoteException;
    
    boolean deposit(String accountNumber, double amount) throws RemoteException;
    
    boolean withdraw(String accountNumber, double amount) throws RemoteException;
    
    boolean transfer(String fromAccount, String toAccount, double amount, String content) throws RemoteException;
    
    String getAccountHistory(String accountNumber) throws RemoteException;
    
    void logout(String accountNumber) throws RemoteException;
}
