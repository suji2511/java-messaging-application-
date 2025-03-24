import static org.junit.Assert.*;
import org.junit.Test;

/**
 * JUnit tests for MessageFactory class
 */
public class MessageFactoryTest {
    
    @Test
    public void testCreateBroadcastMessage() {
        String senderId = "user1";
        String content = "Hello everyone!";
        String result = MessageFactory.createBroadcastMessage(senderId, content);
        
        assertEquals("Broadcast message format incorrect", 
                MessageFactory.BROADCAST_PREFIX + senderId + ": " + content, result);
    }
    
    @Test
    public void testCreatePrivateMessage() {
        String senderId = "user1";
        String receiverId = "user2";
        String content = "Private message";
        String result = MessageFactory.createPrivateMessage(senderId, receiverId, content);
        
        assertEquals("Private message format incorrect", 
                MessageFactory.PRIVATE_PREFIX + senderId + "|" + receiverId + "|" + content, result);
    }
    
    @Test
    public void testCreateSystemMessage() {
        String content = "System notification";
        String result = MessageFactory.createSystemMessage(content);
        
        assertEquals("System message format incorrect", 
                MessageFactory.SYSTEM_PREFIX + content, result);
    }
    
    @Test
    public void testCreateMemberListMessage() {
        String memberList = "user1,user2,user3";
        String result = MessageFactory.createMemberListMessage(memberList);
        
        assertEquals("Member list message format incorrect", 
                MessageFactory.MEMBERS_PREFIX + memberList, result);
    }
    
    @Test
    public void testCreateHeartbeatMessage() {
        String id = "user1";
        String result = MessageFactory.createHeartbeatMessage(id);
        
        assertEquals("Heartbeat message format incorrect", 
                MessageFactory.HEARTBEAT_PREFIX + id, result);
    }
}
