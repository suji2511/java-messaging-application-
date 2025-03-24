import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Stores information about a group member
 * Implements Observer pattern (as an observable subject)
 */
public class MemberInfo {
    private String id;
    private String ip;
    private int port;
    private Instant lastHeartbeat;
    private boolean active;

    public MemberInfo(String id, String ip, int port) {
        this.id = id;
        this.ip = ip;
        this.port = port;
        this.lastHeartbeat = Instant.now();
        this.active = true;
    }

    public String getId() { return id; }
    public String getIp() { return ip; }
    public int getPort() { return port; }
    public Instant getLastHeartbeat() { return lastHeartbeat; }
    public boolean isActive() { return active; }
    
    public void setActive(boolean active) { this.active = active; }
    
    public void updateHeartbeat() { 
        this.lastHeartbeat = Instant.now(); 
    }
    
    public boolean isStale(int secondsThreshold) {
        return ChronoUnit.SECONDS.between(lastHeartbeat, Instant.now()) > secondsThreshold;
    }
    
    @Override
    public String toString() {
        return id + " (" + ip + ":" + port + ")";
    }
}