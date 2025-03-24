import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.Before;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * JUnit tests for MemberInfo class
 */
public class MemberTest {
    private MemberInfo member;
    private final String testId = "testUser";
    private final String testIp = "127.0.0.1";
    private final int testPort = 9000;
    
    @Before
    public void setUp() {
        member = new MemberInfo(testId, testIp, testPort);
    }
    
    @Test
    public void testMemberCreation() {
        assertEquals("ID should match", testId, member.getId());
        assertEquals("IP should match", testIp, member.getIp());
        assertEquals("Port should match", testPort, member.getPort());
        assertTrue("Member should be active by default", member.isActive());
        assertNotNull("Heartbeat should be initialized", member.getLastHeartbeat());
    }
    
    @Test
    public void testHeartbeatUpdate() {
        Instant initialHeartbeat = member.getLastHeartbeat();
        
        // Simulate delay
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        member.updateHeartbeat();
        Instant updatedHeartbeat = member.getLastHeartbeat();
        
        assertTrue("Updated heartbeat should be after initial heartbeat", 
                updatedHeartbeat.isAfter(initialHeartbeat));
    }
    
    @Test
    public void testIsStale() {
        assertFalse("New member should not be stale", member.isStale(10));
        
        // Set heartbeat to 15 seconds ago
        Instant oldHeartbeat = Instant.now().minus(15, ChronoUnit.SECONDS);
        
        // Create a member with a manipulated heartbeat for testing
        MemberInfo staleMember = new MemberInfo(testId, testIp, testPort) {
            @Override
            public Instant getLastHeartbeat() {
                return oldHeartbeat;
            }
        };
        
        assertTrue("Member with old heartbeat should be stale with 10 sec threshold", 
                staleMember.isStale(10));
        assertFalse("Member with old heartbeat should not be stale with 20 sec threshold", 
                staleMember.isStale(20));
    }
    
    @Test
    public void testSetActive() {
        assertTrue("Member should start active", member.isActive());
        member.setActive(false);
        assertFalse("Member should be inactive after setActive(false)", member.isActive());
        member.setActive(true);
        assertTrue("Member should be active after setActive(true)", member.isActive());
    }
    
    @Test
    public void testToString() {
        String expected = testId + " (" + testIp + ":" + testPort + ")";
        assertEquals("toString should return formatted member info", expected, member.toString());
    }
}