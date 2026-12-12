package com.sih.certificate.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Document(collection = "certificates")
public class Certificate {

    @Id
    private String id;

    private String studentId;
    private String courseId;

    private String studentName;
    private String courseName;
    private String institutionName;

    private String cgpa;

    private LocalDate issueDate;

    private String certificateHash;
    private String qrFilename;

    private Boolean active;
    private String status;

    private String replacedByHash;
    private String createdAtIso;
    private String replacedAtIso;

    // ✅ MINER / BLOCK FIELDS
    private String minerId;
    private Integer miningDifficulty;
    private String minerReward;
    private Long miningNonce;
    private String minedHash;
    private String miningTimestampIso;

    private Long blockNumber;
    private String previousBlockHash;
    private String blockHash;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getInstitutionName() { return institutionName; }
    public void setInstitutionName(String institutionName) { this.institutionName = institutionName; }

    public String getCgpa() { return cgpa; }
    public void setCgpa(String cgpa) { this.cgpa = cgpa; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public String getCertificateHash() { return certificateHash; }
    public void setCertificateHash(String certificateHash) { this.certificateHash = certificateHash; }

    public String getQrFilename() { return qrFilename; }
    public void setQrFilename(String qrFilename) { this.qrFilename = qrFilename; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReplacedByHash() { return replacedByHash; }
    public void setReplacedByHash(String replacedByHash) { this.replacedByHash = replacedByHash; }

    public String getCreatedAtIso() { return createdAtIso; }
    public void setCreatedAtIso(String createdAtIso) { this.createdAtIso = createdAtIso; }

    public String getReplacedAtIso() { return replacedAtIso; }
    public void setReplacedAtIso(String replacedAtIso) { this.replacedAtIso = replacedAtIso; }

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

    public String getMiningTimestampIso() { return miningTimestampIso; }
    public void setMiningTimestampIso(String miningTimestampIso) { this.miningTimestampIso = miningTimestampIso; }

    public Long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }

    public String getPreviousBlockHash() { return previousBlockHash; }
    public void setPreviousBlockHash(String previousBlockHash) { this.previousBlockHash = previousBlockHash; }

    public String getBlockHash() { return blockHash; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
}