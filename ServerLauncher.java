import java.io.IOException;

/**
 * Simple launcher class for the server
 */
public class ServerLauncher {
    public static void main(String[] args) {
        int port = 12345; // Default port
        
        // Parse command-line arguments for custom port
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number. Using default port 12345.");
            }
        }
        
        try {
            Server server = new Server();
            server.start(port);
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }
}