package edu.eci.arsw.rmichat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;

class ChatRmiTest {

    @Test
    void twoPeersExchangeMessages() throws Exception {
        // (Opcional) hostname explícito para entornos raros de red local
        System.setProperty("java.rmi.server.hostname", "127.0.0.1");

        // Compatibilidad: en JDK 21 esta llamada lanzaría UnsupportedOperationException; la ignoramos.
        try {
            System.setProperty("java.security.policy", "policy/policy");
            System.setSecurityManager(new SecurityManager());
        } catch (UnsupportedOperationException ignored) {
            // JDK 21+: sin SecurityManager; RMI funciona igual para localhost.
        }

        int portA, portB;
        try (var ss = new java.net.ServerSocket(0)) { portA = ss.getLocalPort(); }
        try (var ss = new java.net.ServerSocket(0)) { portB = ss.getLocalPort(); }

        ChatPeer A = new ChatPeer("peerA");
        ChatPeer B = new ChatPeer("peerB");

        A.publish(portA, "peerA");
        B.publish(portB, "peerB");

        A.connectTo("127.0.0.1", portB, "peerB");
        B.connectTo("127.0.0.1", portA, "peerA");

        A.send("hola B");
        B.send("hola A");

        // Espera activa corta hasta que lleguen los callbacks (máx. 2s)
        waitUntil(() -> A.getInbox().stream().anyMatch(s -> s.contains("peerB") && s.contains("hola A")), 2000);
        waitUntil(() -> B.getInbox().stream().anyMatch(s -> s.contains("peerA") && s.contains("hola B")), 2000);

        List<String> inboxA = A.getInbox();
        List<String> inboxB = B.getInbox();
        assertTrue(inboxA.stream().anyMatch(s -> s.contains("peerB") && s.contains("hola A")));
        assertTrue(inboxB.stream().anyMatch(s -> s.contains("peerA") && s.contains("hola B")));
    }

    private static void waitUntil(Callable<Boolean> cond, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (cond.call()) return;
            Thread.sleep(25);
        }
        fail("Timeout esperando condición");
    }
}
