import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Command-line interface client as an alternative to GUI
 */
public class CommandLineClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String userId;
    private boolean running = true;
    
    public static void main(String[] args) {
        CommandLineClient client = new CommandLineClient();
        client.start();
    }
    
    public void start() {
        Scanner scanner = new Scanner(System.in);
        
        System.out.print("Enter server IP: ");
        String serverIP = scanner.nextLine().trim();
        if (serverIP.isEmpty()) serverIP = "localhost";
        
        System.out.print("Enter port: ");
        String portStr = scanner.nextLine().trim();
        int port = portStr.isEmpty() ? 12345 : Integer.parseInt(portStr);
        
        System.out.print("Enter your ID: ");
        userId = scanner.nextLine().trim();
        
        try {
            connectToServer(serverIP, port);
            
            // Start a thread to read server messages
            Thread serverReader = new Thread(this::readServerMessages);
            serverReader.setDaemon(true);
            serverReader.start();
            
            // Process user input
            System.out.println("\nCommands:");
            System.out.println("  /broadcast <message> - Send a broadcast message");
            System.out.println("  /private <userId> <message> - Send a private message");
            System.out.println("  /members - Get the list of connected members");
            System.out.println("  /quit - Disconnect and exit");
            System.out.println("  Just type a message to broadcast it\n");
            
            while (running) {
                String input = scanner.nextLine();
                processUserInput(input);
            }
            
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        } finally {
            try {
                if (socket != null) socket.close();
            } catch (IOException e) {
                System.err.println("Error closing socket: " + e.getMessage());
            }
            scanner.close();
        }
    }
    
    private void connectToServer(String serverIP, int port) throws IOException {
        socket = new Socket(serverIP, port);
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        
        // Read the initial prompt and send user ID
        String prompt = in.readLine();
        System.out.println(prompt);
        out.println(userId);
        
        System.out.println(TimestampFormatter.formatWithTimestamp("Connected to server at " + serverIP + ":" + port));
    }
    
    private void readServerMessages() {
        try {
            String line;
            while (running && (line = in.readLine()) != null) {
                if (line.startsWith(MessageFactory.HEARTBEAT_PREFIX)) {
                    // Silently handle heartbeats
                    continue;
                } else if (line.startsWith(MessageFactory.MEMBERS_PREFIX)) {
                    String members = line.substring(MessageFactory.MEMBERS_PREFIX.length());
                    System.out.println(TimestampFormatter.formatWithTimestamp("\nConnected members:"));
                    for (String member : members.split(",")) {
                        System.out.println("  - " + member);
                    }
                    System.out.println();
                } else if (line.startsWith(MessageFactory.SYSTEM_PREFIX)) {
                    System.out.println(TimestampFormatter.formatWithTimestamp("[SYSTEM] " + 
                            line.substring(MessageFactory.SYSTEM_PREFIX.length())));
                } else if (line.startsWith(MessageFactory.PRIVATE_PREFIX)) {
                    String[] parts = line.substring(MessageFactory.PRIVATE_PREFIX.length()).split("\\|", 3);
                    if (parts.length == 3) {
                        String senderId = parts[0];
                        String content = parts[2];
                        System.out.println(TimestampFormatter.formatWithTimestamp("[PRIVATE from " + senderId + "] " + content));
                    }
                } else if (line.startsWith("[PRIVATE from ")) {
                    // Handle direct private message format
                    System.out.println(TimestampFormatter.formatWithTimestamp(line));
                } else if (line.startsWith(MessageFactory.BROADCAST_PREFIX)) {
                    System.out.println(TimestampFormatter.formatWithTimestamp(
                            line.substring(MessageFactory.BROADCAST_PREFIX.length())));
                } else {
                    System.out.println(TimestampFormatter.formatWithTimestamp(line));
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println(TimestampFormatter.formatWithTimestamp("Disconnected from server: " + e.getMessage()));
                running = false;
            }
        }
    }
    
    private void processUserInput(String input) {
        if (input.startsWith("/quit")) {
            running = false;
            System.out.println(TimestampFormatter.formatWithTimestamp("Disconnecting from server..."));
        } else if (input.startsWith("/members")) {
            out.println("GET_MEMBERS");
        } else if (input.startsWith("/private ")) {
            // Format: /private userId message
            String[] parts = input.split(" ", 3);
            if (parts.length < 3) {
                System.out.println("Usage: /private <userId> <message>");
                return;
            }
            String recipientId = parts[1];
            String message = parts[2];
            out.println(MessageFactory.PRIVATE_PREFIX + recipientId + "|" + message);
            System.out.println(TimestampFormatter.formatWithTimestamp("[PRIVATE to " + recipientId + "] " + message));
        } else if (input.startsWith("/broadcast ")) {
            String message = input.substring("/broadcast ".length());
            out.println(MessageFactory.BROADCAST_PREFIX + message);
        } else {
            // Default to broadcast
            out.println(MessageFactory.BROADCAST_PREFIX + input);
        }
    }
}