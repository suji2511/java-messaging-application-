import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Server implementation using Observer pattern
 */
public class Server {
    private ServerSocket serverSocket;
    private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());
    private ClientHandler coordinator = null;
    private final ScheduledExecutorService heartbeatMonitor = Executors.newSingleThreadScheduledExecutor();
    private static final int HEARTBEAT_INTERVAL_SECONDS = 20;
    private static final int HEARTBEAT_TIMEOUT_SECONDS = 30;

    public static void main(String[] args) throws IOException {
        Server server = new Server();
        server.start(54321);
    }

    public void start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println(TimestampFormatter.formatWithTimestamp("Server started on port " + port));

        // Start heartbeat monitoring
        heartbeatMonitor.scheduleAtFixedRate(this::checkHeartbeats, 
                HEARTBEAT_INTERVAL_SECONDS, HEARTBEAT_INTERVAL_SECONDS, TimeUnit.SECONDS);

        while (true) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected from: " + clientSocket.getInetAddress());

                ClientHandler handler = new ClientHandler(clientSocket, this);

                System.out.println("About to start ClientHandler thread...");
                new Thread(handler).start();
                System.out.println("ClientHandler thread should be running now!");
            } catch (IOException e) {
                System.err.println(TimestampFormatter.formatWithTimestamp("Error accepting client connection: " + e.getMessage()));
            }
        }
    }

public synchronized void addClientWithoutDuplicates(ClientHandler newClient) {
        String newClientId = newClient.getMemberInfo().getId();
        ClientHandler existingClient = null;

        for (ClientHandler client : clients) {
            if (client.getMemberInfo().getId().equals(newClientId)) {
                existingClient = client;
                break;
            }
        }

        if (existingClient != null) {
            System.out.println(TimestampFormatter.formatWithTimestamp(
                    "Found duplicate client ID: " + newClientId + " - replacing"));
            clients.remove(existingClient);

            if (existingClient == coordinator) {
                coordinator = null;
            }
        }

        clients.add(newClient);
    }

    public synchronized void sendMemberList(ClientHandler requester) {
        StringBuilder sb = new StringBuilder();
        Set<String> addedMemberIds = new HashSet<>();

        synchronized (clients) {
            for (ClientHandler ch : clients) {
                if (ch.getMemberInfo().isActive()) {
                    String memberId = ch.getMemberInfo().getId();
                    if (!addedMemberIds.contains(memberId)) {
                        addedMemberIds.add(memberId);

                        sb.append(ch.getMemberInfo().toString());
                        if (ch == coordinator) {
                            sb.append(" [COORDINATOR]");
                        }
                        sb.append(",");
                    }
                }
            }
        }

        if (sb.length() > 0) sb.setLength(sb.length() - 1);
        requester.sendMessage(MessageFactory.createMemberListMessage(sb.toString()));
        System.out.println(TimestampFormatter.formatWithTimestamp("Member list sent to " + requester.getMemberInfo().getId()));
    }

    public synchronized void broadcast(String message) {
        System.out.println(TimestampFormatter.formatWithTimestamp("Broadcasting: " + message));
        for (ClientHandler ch : clients) {
            if (ch.getMemberInfo().isActive()) {
                ch.sendMessage(message);
            }
        }
    }

    public synchronized void sendPrivateMessage(String fromId, String toId, String content) {
        boolean delivered = false;

        for (ClientHandler ch : clients) {
            if (ch.getMemberInfo().getId().equals(toId) && ch.getMemberInfo().isActive()) {
                String formattedMsg = "[PRIVATE from " + fromId + "] " + content;
                ch.sendMessage(formattedMsg);

                if (!fromId.equals(toId)) {
                    for (ClientHandler sender : clients) {
                        if (sender.getMemberInfo().getId().equals(fromId) && sender.getMemberInfo().isActive()) {
                            sender.sendMessage(MessageFactory.createSystemMessage("Message delivered to " + toId));
                            break;
                        }
                    }
                }

                delivered = true;
                System.out.println(TimestampFormatter.formatWithTimestamp("Private message from " + fromId + " to " + toId));
                break;
            }
        }

        if (!delivered) {
            for (ClientHandler sender : clients) {
                if (sender.getMemberInfo().getId().equals(fromId) && sender.getMemberInfo().isActive()) {
                    sender.sendMessage(MessageFactory.createSystemMessage("User " + toId + " not found or offline"));
                    break;
                }
            }
        }
    }

    public synchronized void removeClient(ClientHandler client) {
        System.out.println(TimestampFormatter.formatWithTimestamp("Removing client: " + client.getMemberInfo().getId()));
        client.getMemberInfo().setActive(false);

        if (client == coordinator) {
            assignNewCoordinator();
            broadcast(MessageFactory.createSystemMessage("*** Coordinator " + client.getMemberInfo().getId() + " has left the group. New coordinator assigned. ***"));
        } else {
            broadcast(MessageFactory.createSystemMessage("Member " + client.getMemberInfo().getId() + " has left the group."));
        }
    }

    public synchronized void assignNewCoordinator() {
        coordinator = null;

        for (ClientHandler ch : clients) {
            if (ch.getMemberInfo().isActive()) {
                coordinator = ch;
                coordinator.setCoordinator(true);

                coordinator.sendMessage(MessageFactory.createSystemMessage("*** YOU ARE NOW THE COORDINATOR ***"));

                String coordinatorId = coordinator.getMemberInfo().getId();
                for (ClientHandler client : clients) {
                    if (client != coordinator && client.getMemberInfo().isActive()) {
                        client.sendMessage(MessageFactory.createSystemMessage("*** " + coordinatorId + " IS NOW THE COORDINATOR ***"));
                    }
                }

                System.out.println(TimestampFormatter.formatWithTimestamp("New coordinator assigned: " + coordinator.getMemberInfo().getId()));
                break;
            }
        }

        if (coordinator == null) {
            System.out.println(TimestampFormatter.formatWithTimestamp("No active clients to assign as coordinator"));
        }
    }

    private void checkHeartbeats() {
        System.out.println(TimestampFormatter.formatWithTimestamp("Checking client heartbeats..."));
        List<ClientHandler> inactiveClients = new ArrayList<>();

        synchronized (clients) {
            for (ClientHandler client : clients) {
                MemberInfo info = client.getMemberInfo();
                if (info.isActive() && info.isStale(HEARTBEAT_TIMEOUT_SECONDS)) {
                    System.out.println(TimestampFormatter.formatWithTimestamp("Client " + info.getId() + " has timed out"));
                    inactiveClients.add(client);
                }
            }
        }

        for (ClientHandler client : inactiveClients) {
            try {
                client.getMemberInfo().setActive(false);
                client.disconnect();
                removeClient(client);
            } catch (Exception e) {
                System.out.println(TimestampFormatter.formatWithTimestamp("Error disconnecting inactive client: " + e.getMessage()));
            }
        }
    }

    public synchronized List<ClientHandler> getClients() {
        return new ArrayList<>(clients);
    }

    public boolean isCoordinator(ClientHandler client) {
        return coordinator == client;
    }

    public void shutdown() {
        try {
            heartbeatMonitor.shutdown();
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            synchronized (clients) {
                for (ClientHandler client : clients) {
                    client.disconnect();
                }
                clients.clear();
            }

            System.out.println(TimestampFormatter.formatWithTimestamp("Server shutdown complete"));
        } catch (IOException e) {
            System.err.println(TimestampFormatter.formatWithTimestamp("Error during server shutdown: " + e.getMessage()));
        }
    }
}