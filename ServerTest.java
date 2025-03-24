import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.Before;
import org.junit.After;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

/**
 * JUnit tests for Server class
 */
public class ServerTest {
    private static final int TEST_PORT = 12346;
    private Server server;
    private ExecutorService executor;
    
    @Before
    public void setUp() {
        executor = Executors.newSingleThreadExecutor();
        // Start server in a separate thread
        executor.submit(() -> {
            try {
                server = new Server();
                server.start(TEST_PORT);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        
        // Allow time for server to start
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown();
        }
        executor.shutdownNow();
    }
    
    @Test
    public void testClientConnection() throws IOException {
        // Test that a client can connect to the server
        try (Socket clientSocket = new Socket("localhost", TEST_PORT)) {
            assertTrue("Client socket should be connected", clientSocket.isConnected());
            
            // Set up input/output streams
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            
            // Read the initial prompt
            String prompt = in.readLine();
            assertNotNull("Server should send a prompt", prompt);
            assertTrue("Prompt should ask for ID", prompt.contains("Enter your ID"));
            
            // Send a user ID
            out.println("testUser");
            
            // Wait for potential server messages
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Test
    public void testMultipleClientConnections() throws IOException {
        // Test that multiple clients can connect
        try (
            Socket client1 = new Socket("localhost", TEST_PORT);
            Socket client2 = new Socket("localhost", TEST_PORT)
        ) {
            assertTrue("Client 1 should connect", client1.isConnected());
            assertTrue("Client 2 should connect", client2.isConnected());
            
            // Set up client 1
            PrintWriter out1 = new PrintWriter(client1.getOutputStream(), true);
            BufferedReader in1 = new BufferedReader(new InputStreamReader(client1.getInputStream()));
            in1.readLine(); // Read the prompt
            out1.println("user1");
            
            // Set up client 2
            PrintWriter out2 = new PrintWriter(client2.getOutputStream(), true);
            BufferedReader in2 = new BufferedReader(new InputStreamReader(client2.getInputStream()));
            in2.readLine(); // Read the prompt
            out2.println("user2");
            
            // Give time for processing
            Thread.sleep(500);
            
            // Test that client 1 can send a message
            out1.println(MessageFactory.BROADCAST_PREFIX + "Hello from user1");
            
            // Check that client 2 receives the message
            String received = null;
            long startTime = System.currentTimeMillis();
            while (System.currentTimeMillis() - startTime < 2000) { // 2 sec timeout
                if (in2.ready()) {
                    received = in2.readLine();
                    if (received != null && received.contains("Hello from user1")) {
                        break;
                    }
                }
                Thread.sleep(100);
            }
            
            assertNotNull("Client 2 should receive message from client 1", received);
            assertTrue("Message should contain the sent text", received.contains("Hello from user1"));
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}