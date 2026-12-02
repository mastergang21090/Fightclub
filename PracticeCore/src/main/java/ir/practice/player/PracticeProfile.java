package ir.practice.player;

import java.util.UUID;

public final class PracticeProfile {
    private final UUID uuid;
    private PlayerState state = PlayerState.LOBBY;
    private String queuedKitId;
    private long queueJoinTime;
    private UUID matchId;
    private int wins;
    private int losses;
    private long lastFireballUse;

    public PracticeProfile(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() {
        return uuid;
    }

    public PlayerState getState() {
        return state;
    }

    public void setState(PlayerState state) {
        this.state = state;
    }

    public String getQueuedKitId() {
        return queuedKitId;
    }

    public void setQueuedKitId(String queuedKitId) {
        this.queuedKitId = queuedKitId;
        this.queueJoinTime = queuedKitId != null ? System.currentTimeMillis() : 0L;
    }

    public long getQueueJoinTime() {
        return queueJoinTime;
    }

    public UUID getMatchId() {
        return matchId;
    }

    public void setMatchId(UUID matchId) {
        this.matchId = matchId;
    }

    public int getWins() {
        return wins;
    }

    public void incrementWins() {
        this.wins++;
    }

    public int getLosses() {
        return losses;
    }

    public void incrementLosses() {
        this.losses++;
    }

    public long getLastFireballUse() {
        return lastFireballUse;
    }

    public void setLastFireballUse(long lastFireballUse) {
        this.lastFireballUse = lastFireballUse;
    }
}
