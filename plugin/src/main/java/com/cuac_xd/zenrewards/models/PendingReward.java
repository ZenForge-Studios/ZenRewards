package com.cuac_xd.zenrewards.models;

import java.util.UUID;

public class PendingReward {
    private final int id;
    private final UUID uuid;
    private final String title;
    private final String command;
    private final long receivedAt;

    public PendingReward(int id, UUID uuid, String title, String command, long receivedAt) {
        this.id = id;
        this.uuid = uuid;
        this.title = title;
        this.command = command;
        this.receivedAt = receivedAt;
    }

    public int getId() { return id; }
    public UUID getUuid() { return uuid; }
    public String getTitle() { return title; }
    public String getCommand() { return command; }
    public long getReceivedAt() { return receivedAt; }
}
