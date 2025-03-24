/**
 * Factory design pattern implementation for creating different message types
 */
public class MessageFactory {
    public static final String BROADCAST_PREFIX = "BROADCAST|";
    public static final String PRIVATE_PREFIX = "PRIVATE|";
    public static final String SYSTEM_PREFIX = "SYSTEM|";
    public static final String MEMBERS_PREFIX = "MEMBERS|";
    public static final String HEARTBEAT_PREFIX = "HEARTBEAT|";
    
    public static String createBroadcastMessage(String senderId, String content) {
        return BROADCAST_PREFIX + senderId + ": " + content;
    }
    
    public static String createPrivateMessage(String senderId, String receiverId, String content) {
        return PRIVATE_PREFIX + senderId + "|" + receiverId + "|" + content;
    }
    
    public static String createSystemMessage(String content) {
        return SYSTEM_PREFIX + content;
    }
    
    public static String createMemberListMessage(String memberList) {
        return MEMBERS_PREFIX + memberList;
    }
    
    public static String createHeartbeatMessage(String id) {
        return HEARTBEAT_PREFIX + id;
    }
}