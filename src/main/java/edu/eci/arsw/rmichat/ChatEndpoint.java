package edu.eci.arsw.rmichat;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ChatEndpoint extends Remote {
    void receive(String from, String message) throws RemoteException;
    String getName() throws RemoteException;
}
