package com.sih.certificate.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "mining_logs")
public class MiningLog {

    @Id
    private String id;

    private String certificateId;
    private String certificateHash;

    private String minerId;
    private Integer miningDifficulty;
    private String minerReward;
    private Long miningNonce;
    private String minedHash;

    private Long blockNumber;
    private String previousBlockHash;
    private String blockHash;

    private long timestampMs;
    private String timestampIso;

    private String note;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCertificateId() { return certificateId; }
    public void setCertificateId(String certificateId) { this.certificateId = certificateId; }

    public String getCertificateHash() { return certificateHash; }
    public void setCertificateHash(String certificateHash) { this.certificateHash = certificateHash; }

    public String getMinerId() { return minerId; }
    public void setMinerId(String minerId) { this.minerId = minerId; }

    public Integer getMiningDifficulty() { return miningDifficulty; }
    public void setMiningDifficulty(Integer miningDifficulty) { this.miningDifficulty = miningDifficulty; }

    public String getMinerReward() { return minerReward; }
    public void setMinerReward(String minerReward) { this.minerReward = minerReward; }

    public Long getMiningNonce() { return miningNonce; }
    public void setMiningNonce(Long miningNonce) { this.miningNonce = miningNonce; }

    public String getMinedHash() { return minedHash; }
    public void setMinedHash(String minedHash) { this.minedHash = minedHash; }

    public Long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }

    public String getPreviousBlockHash() { return previousBlockHash; }
    public void setPreviousBlockHash(String previousBlockHash) { this.previousBlockHash = previousBlockHash; }

    public String getBlockHash() { return blockHash; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }

    public long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(long timestampMs) { this.timestampMs = timestampMs; }

    public String getTimestampIso() { return timestampIso; }
    public void setTimestampIso(String timestampIso) { this.timestampIso = timestampIso; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}