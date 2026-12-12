package com.sih.certificate.dto;

public class MiningResult {

    private String minerId;
    private int difficulty;
    private String reward;
    private long nonce;
    private String minedHash;
    private String timestampIso;

    private long blockNumber;
    private String previousBlockHash;
    private String blockHash;

    public String getMinerId() { return minerId; }
    public void setMinerId(String minerId) { this.minerId = minerId; }

    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) { this.difficulty = difficulty; }

    public String getReward() { return reward; }
    public void setReward(String reward) { this.reward = reward; }

    public long getNonce() { return nonce; }
    public void setNonce(long nonce) { this.nonce = nonce; }

    public String getMinedHash() { return minedHash; }
    public void setMinedHash(String minedHash) { this.minedHash = minedHash; }

    public String getTimestampIso() { return timestampIso; }
    public void setTimestampIso(String timestampIso) { this.timestampIso = timestampIso; }

    public long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(long blockNumber) { this.blockNumber = blockNumber; }

    public String getPreviousBlockHash() { return previousBlockHash; }
    public void setPreviousBlockHash(String previousBlockHash) { this.previousBlockHash = previousBlockHash; }

    public String getBlockHash() { return blockHash; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
}