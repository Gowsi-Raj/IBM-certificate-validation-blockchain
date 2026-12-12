package com.sih.certificate.service;

import com.sih.certificate.dto.MiningResult;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;

@Service
public class MiningService {

    public MiningResult mine(String certificateHash,
                             String minerId,
                             Integer difficulty,
                             String reward,
                             long nextBlockNumber,
                             String previousBlockHash) {

        String resolvedMiner = safe(minerId).isBlank() ? "miner" : safe(minerId);
        int resolvedDifficulty = difficulty == null ? 4 : Math.max(1, Math.min(difficulty, 5));
        String resolvedReward = safe(reward).isBlank() ? "0.01 ETH" : safe(reward);
        String prev = safe(previousBlockHash).isBlank() ? "GENESIS" : safe(previousBlockHash);

        String target = "0".repeat(resolvedDifficulty);

        long nonce = 0L;
        String minedHash;

        while (true) {
            String payload = certificateHash + "|" + resolvedMiner + "|" + nonce;
            minedHash = sha256Hex(payload);
            if (minedHash.startsWith(target)) {
                break;
            }
            nonce++;
        }

        String blockPayload = nextBlockNumber + "|" + prev + "|" + certificateHash + "|" + minedHash + "|" + resolvedMiner + "|" + nonce;
        String blockHash = sha256Hex(blockPayload);

        MiningResult r = new MiningResult();
        r.setMinerId(resolvedMiner);
        r.setDifficulty(resolvedDifficulty);
        r.setReward(resolvedReward);
        r.setNonce(nonce);
        r.setMinedHash(minedHash);
        r.setTimestampIso(OffsetDateTime.now().toString());
        r.setBlockNumber(nextBlockNumber);
        r.setPreviousBlockHash(prev);
        r.setBlockHash(blockHash);
        return r;
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private String sha256Hex(String in) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(in.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : out) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}