package com.sih.certificate.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "delete_requests")
public class DeleteRequest {

    @Id
    private String id;

    private String certificateId;
    private String certificateHash;

    private String requestedBy;   // admin
    private String reason;        // admin reason

    // PENDING | APPROVED | REJECTED
    private String status;

    private long createdAtMs;
    private String createdAtIso;

    private String reviewedBy;    // superadmin
    private long reviewedAtMs;
    private String reviewedAtIso;

    private String decisionNote;  // optional note from superadmin

    // ✅ NEW: once admin uses APPROVED to delete, mark as consumed
    private Boolean consumed;
    private long consumedAtMs;
    private String consumedAtIso;

    public DeleteRequest() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCertificateId() { return certificateId; }
    public void setCertificateId(String certificateId) { this.certificateId = certificateId; }

    public String getCertificateHash() { return certificateHash; }
    public void setCertificateHash(String certificateHash) { this.certificateHash = certificateHash; }

    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAtMs() { return createdAtMs; }
    public void setCreatedAtMs(long createdAtMs) { this.createdAtMs = createdAtMs; }

    public String getCreatedAtIso() { return createdAtIso; }
    public void setCreatedAtIso(String createdAtIso) { this.createdAtIso = createdAtIso; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    public long getReviewedAtMs() { return reviewedAtMs; }
    public void setReviewedAtMs(long reviewedAtMs) { this.reviewedAtMs = reviewedAtMs; }

    public String getReviewedAtIso() { return reviewedAtIso; }
    public void setReviewedAtIso(String reviewedAtIso) { this.reviewedAtIso = reviewedAtIso; }

    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }

    public Boolean getConsumed() { return consumed; }
    public void setConsumed(Boolean consumed) { this.consumed = consumed; }

    public long getConsumedAtMs() { return consumedAtMs; }
    public void setConsumedAtMs(long consumedAtMs) { this.consumedAtMs = consumedAtMs; }

    public String getConsumedAtIso() { return consumedAtIso; }
    public void setConsumedAtIso(String consumedAtIso) { this.consumedAtIso = consumedAtIso; }
}