package edu.eci.arsw.rmichat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.*;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Peer RMI para chat P2P con callbacks.
 * Modo CLI:
 *   --localPort=23000 --alias=peerA [--remoteHost=127.0.0.1 --remotePort=23001 --remoteAlias=peerB]
 */
public class ChatPeer extends UnicastRemoteObject implements ChatEndpoint {

    private final String myName;
    private volatile ChatEndpoint remote; // referencia remota (opcional)
    private final List<String> inbox = new CopyOnWriteArrayList<>();

    public ChatPeer(String myName) throws RemoteException {
        super(0);
        this.myName = Objects.requireNonNull(myName);
    }

    /** Publica este endpoint en el registry local (creándolo si no existe). */
    public void publish(int localRegistryPort, String alias) throws RemoteException {
        Registry reg;
        try {
            reg = LocateRegistry.getRegistry("127.0.0.1", localRegistryPort);
            reg.list(); // prueba
        } catch (RemoteException e) {
            reg = LocateRegistry.createRegistry(localRegistryPort);
        }
        reg.rebind(alias, this);
        System.out.println("Publicado " + alias + " en 127.0.0.1:" + localRegistryPort);
    }

    /** Conecta hacia un peer remoto ya publicado en su registry. */
    public void connectTo(String host, int port, String alias) throws RemoteException, NotBoundException {
        Registry reg = LocateRegistry.getRegistry(host, port);
        remote = (ChatEndpoint) reg.lookup(alias);
        System.out.println("Conectado a " + host + ":" + port + "/" + alias);
    }

    /** Envía mensaje al peer remoto (si está configurado). */
    public void send(String message) throws RemoteException {
        if (remote != null) remote.receive(myName, message);
        else System.out.println("(sin remoto) " + message);
    }

    // --- Callbacks remotos ---
    @Override public void receive(String from, String message) throws RemoteException {
        String line = "[remoto] " + from + ": " + message;
        inbox.add(line);
        System.out.println(line);
    }

    @Override public String getName() { return myName; }

    public List<String> getInbox() { return inbox; }

    // --- CLI ---
    public static void main(String[] args) throws Exception {
        String alias = "peer";
        int localPort = 23000;

        String remoteHost = null, remoteAlias = null; Integer remotePort = null;

        for (String a : args) {
            if (a.startsWith("--alias=")) alias = a.substring(8);
            else if (a.startsWith("--localPort=")) localPort = Integer.parseInt(a.substring(12));
            else if (a.startsWith("--remoteHost=")) remoteHost = a.substring(13);
            else if (a.startsWith("--remotePort=")) remotePort = Integer.parseInt(a.substring(13));
            else if (a.startsWith("--remoteAlias=")) remoteAlias = a.substring(14);
        }

        System.setProperty("java.security.policy", "policy/policy");
        try {
            if (System.getSecurityManager() == null) System.setSecurityManager(new SecurityManager());
        } catch (UnsupportedOperationException ignored) { /* JDK 21+: sin SM */ }

        ChatPeer me = new ChatPeer(alias);
        me.publish(localPort, alias);

        if (remoteHost != null && remotePort != null && remoteAlias != null) {
            boolean connected = false;
            for (int i = 0; i < 20 && !connected; i++) { // ~10s total
                try {
                    me.connectTo(remoteHost, remotePort, remoteAlias);
                    connected = true;
                } catch (java.rmi.NotBoundException e) {
                    System.out.println("Alias no disponible aún en el registry, reintentando...");
                    Thread.sleep(500);
                }
            }
            if (!connected) {
                System.out.println("No se pudo conectar al remoto; quedo esperando. Puede enviar mensajes locales.");
            }
        } else {
            System.out.println("Esperando conexión remota (opcional)...");
        }


        System.out.println("Escriba texto y ENTER para enviar. Ctrl+C para salir.");
        try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = br.readLine()) != null) {
                me.send(line);
            }
        }
    }
}
