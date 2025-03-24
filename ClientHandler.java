import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {
    private Socket socket;
    private Server server;
    private PrintWriter out;
    private BufferedReader in;
    private MemberInfo memberInfo;
    private boolean isCoordinator = false;
    private boolean running = true;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    public MemberInfo getMemberInfo() { return memberInfo; }

    public void sendMessage(String message) {
        if (out != null && memberInfo != null && memberInfo.isActive()) {
            out.println(message);
        }
    }

    public void setCoordinator(boolean coordinator) {
        isCoordinator = coordinator;
        if (coordinator) {
            sendMessage(MessageFactory.createSystemMessage("*** YOU ARE NOW THE COORDINATOR ***"));
        }
    }

    public boolean isCoordinator() { return isCoordinator; }

    public void disconnect() {
        running = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println(TimestampFormatter.formatWithTimestamp("Error closing client socket: " + e.getMessage()));
        }
    }

    public void run() {
        System.out.println("ClientHandler thread started.");
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            out.println(TimestampFormatter.formatWithTimestamp("Enter your ID:"));
            String id = in.readLine();
            System.out.println("Received ID from client: " + id);

            memberInfo = new MemberInfo(id, socket.getInetAddress().getHostAddress(), socket.getPort());
            server.addClientWithoutDuplicates(this);

            System.out.println(TimestampFormatter.formatWithTimestamp("New client registered with ID: " + id));

            synchronized (server) {
                boolean firstClient = true;
                for (ClientHandler client : server.getClients()) {
                    if (client != this && client.getMemberInfo().isActive()) {
                        firstClient = false;
                        break;
                    }
                }

                if (firstClient) {
                    System.out.println(TimestampFormatter.formatWithTimestamp(id + " is the first client - assigning as coordinator"));
                    server.assignNewCoordinator();
                } else {
                    ClientHandler currentCoordinator = null;
                    for (ClientHandler client : server.getClients()) {
                        if (client.isCoordinator() && client.getMemberInfo().isActive()) {
                            currentCoordinator = client;
                            break;
                        }
                    }

                    if (currentCoordinator != null) {
                        sendMessage(MessageFactory.createSystemMessage("*** Current coordinator is: " + currentCoordinator.getMemberInfo().getId() + " ***"));
                    } else {
                        server.assignNewCoordinator();
                    }
                }
            }

            server.broadcast(MessageFactory.createSystemMessage("User " + id + " has joined the group."));

            Thread heartbeatThread = new Thread(() -> {
                while (running && memberInfo.isActive()) {
                    try {
                        Thread.sleep(10000);
                        if (out != null) {
                            out.println(MessageFactory.createHeartbeatMessage(memberInfo.getId()));
                            memberInfo.updateHeartbeat();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
            heartbeatThread.setDaemon(true);
            heartbeatThread.start();

            String line;
            while (running && (line = in.readLine()) != null) {
                memberInfo.updateHeartbeat();
                if (line.startsWith(MessageFactory.HEARTBEAT_PREFIX)) {
                    continue;
                } else if (line.startsWith(MessageFactory.BROADCAST_PREFIX)) {
                    String content = line.substring(MessageFactory.BROADCAST_PREFIX.length());
                    server.broadcast(MessageFactory.createBroadcastMessage(memberInfo.getId(), content));
                } else if (line.startsWith(MessageFactory.PRIVATE_PREFIX)) {
                    String[] parts = line.substring(MessageFactory.PRIVATE_PREFIX.length()).split("\\|", 2);
                    if (parts.length == 2) {
                        String recipientId = parts[0];
                        String content = parts[1];
                        server.sendPrivateMessage(memberInfo.getId(), recipientId, content);
                    }
                } else if (line.equals("GET_MEMBERS")) {
                    server.sendMemberList(this);
                }
            }
        } catch (IOException e) {
            System.out.println(TimestampFormatter.formatWithTimestamp("Client disconnected: " + e.getMessage()));
        } finally {
            disconnect();
            server.removeClient(this);
        }
    }
}