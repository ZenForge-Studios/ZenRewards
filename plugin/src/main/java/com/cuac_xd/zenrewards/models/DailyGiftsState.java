package com.cuac_xd.zenrewards.models;

import java.util.UUID;

public class DailyGiftsState {
    private final UUID uuid;
    private final int giftsClaimed;
    private final long lastClaimTime;
    private final long cycleStartTime;

    public DailyGiftsState(UUID uuid, int giftsClaimed, long lastClaimTime, long cycleStartTime) {
        this.uuid = uuid;
        this.giftsClaimed = giftsClaimed;
        this.lastClaimTime = lastClaimTime;
        this.cycleStartTime = cycleStartTime;
    }

    public UUID getUuid() { return uuid; }
    public int getGiftsClaimed() { return giftsClaimed; }
    public long getLastClaimTime() { return lastClaimTime; }
    public long getCycleStartTime() { return cycleStartTime; }
}
