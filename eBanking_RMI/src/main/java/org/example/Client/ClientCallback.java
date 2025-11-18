package org.example.Client;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ClientCallback extends Remote {
    void notifyTransferReceived(String fromAccount, double amount, String content) throws RemoteException;
    
    void notifyTransferSuccess(String toAccount, double amount, String content) throws RemoteException;
}
