package com.sih.certificate.service;

import com.google.zxing.WriterException;
import com.sih.certificate.QRCodeUtil;
import com.sih.certificate.dto.MiningResult;
import com.sih.certificate.dto.VerifyResponse;
import com.sih.certificate.model.AuditLog;
import com.sih.certificate.model.Certificate;
import com.sih.certificate.model.MiningBlock;
import com.sih.certificate.model.MiningLog;
import com.sih.certificate.repository.AuditLogRepository;
import com.sih.certificate.repository.CertificateRepository;
import com.sih.certificate.repository.MiningBlockRepository;
import com.sih.certificate.repository.MiningLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CertificateService {

    private final CertificateRepository repo;
    private final BlockchainService blockchainService;
    private final QRCodeUtil qrCodeUtil;
    private final AuditLogRepository auditLogRepository;
    private final MiningService miningService;
    private final MiningLogRepository miningLogRepository;
    private final MiningBlockRepository miningBlockRepository;

    @Value("${app.public-base-url:http://localhost:8081}")
    private String publicBaseUrl;

    public CertificateService(CertificateRepository repo,
                              BlockchainService blockchainService,
                              QRCodeUtil qrCodeUtil,
                              AuditLogRepository auditLogRepository,
                              MiningService miningService,
                              MiningLogRepository miningLogRepository,
                              MiningBlockRepository miningBlockRepository) {
        this.repo = repo;
        this.blockchainService = blockchainService;
        this.qrCodeUtil = qrCodeUtil;
        this.auditLogRepository = auditLogRepository;
        this.miningService = miningService;
        this.miningLogRepository = miningLogRepository;
        this.miningBlockRepository = miningBlockRepository;
    }

    public Certificate createCertificate(String studentName,
                                         String courseName,
                                         String institutionName,
                                         String issueDate) throws IOException, WriterException {
        Certificate cert = new Certificate();
        cert.setStudentName(studentName);
        cert.setCourseName(courseName);
        cert.setInstitutionName(institutionName);

        if (issueDate != null && !issueDate.isBlank()) {
            cert.setIssueDate(LocalDate.parse(issueDate.trim()));
        }

        return createCertificate(cert);
    }

    public Certificate createCertificate(String studentId,
                                         String courseId,
                                         String studentName,
                                         String courseName,
                                         String institutionName,
                                         String issueDate) throws IOException, WriterException {
        Certificate cert = new Certificate();
        cert.setStudentId(safe(studentId));
        cert.setCourseId(safe(courseId));
        cert.setStudentName(studentName);
        cert.setCourseName(courseName);
        cert.setInstitutionName(institutionName);

        if (issueDate != null && !issueDate.isBlank()) {
            cert.setIssueDate(LocalDate.parse(issueDate.trim()));
        }

        return createCertificate(cert);
    }

    public Certificate createCertificate(String studentId,
                                         String courseId,
                                         String studentName,
                                         String courseName,
                                         String institutionName,
                                         String issueDate,
                                         String cgpa) throws IOException, WriterException {
        Certificate cert = new Certificate();
        cert.setStudentId(safe(studentId));
        cert.setCourseId(safe(courseId));
        cert.setStudentName(studentName);
        cert.setCourseName(courseName);
        cert.setInstitutionName(institutionName);
        cert.setCgpa(safe(cgpa));

        if (issueDate != null && !issueDate.isBlank()) {
            cert.setIssueDate(LocalDate.parse(issueDate.trim()));
        }

        return createCertificate(cert);
    }

    // Admin queues for mining
    public Certificate createCertificate(String studentId,
                                         String courseId,
                                         String studentName,
                                         String courseName,
                                         String institutionName,
                                         String issueDate,
                                         String cgpa,
                                         String minerId,
                                         Integer miningDifficulty,
                                         String minerReward) throws IOException, WriterException {

        Certificate cert = new Certificate();
        cert.setStudentId(safe(studentId));
        cert.setCourseId(safe(courseId));
        cert.setStudentName(studentName);
        cert.setCourseName(courseName);
        cert.setInstitutionName(institutionName);
        cert.setCgpa(safe(cgpa));

        cert.setMinerId(safe(minerId));
        cert.setMiningDifficulty(miningDifficulty);
        cert.setMinerReward(safe(minerReward));

        if (issueDate != null && !issueDate.isBlank()) {
            cert.setIssueDate(LocalDate.parse(issueDate.trim()));
        }

        return createCertificate(cert);
    }

    // ✅ MAIN VALIDATION LOGIC ADDED HERE
    public Certificate createCertificate(Certificate cert) throws IOException, WriterException {

        cert.setStudentId(makeStudentId(cert.getStudentId(), cert.getStudentName()));
        cert.setCourseId(makeCourseId(cert.getCourseId(), cert.getCourseName()));
        cert.setStudentName(safe(cert.getStudentName()));

        validateStudentIdentityRules(cert);

        String canonical = canonical(
                cert.getStudentId(),
                cert.getCourseId(),
                cert.getStudentName(),
                cert.getCourseName(),
                cert.getInstitutionName(),
                cert.getIssueDate(),
                cert.getCgpa()
        );

        String hash = sha256Hex(canonical);
        cert.setCertificateHash(hash);

        Optional<Certificate> byHash = repo.findByCertificateHash(hash);
        if (byHash.isPresent()) {
            throw new RuntimeException("Same certificate already exists.");
        }

        cert.setActive(false);
        cert.setStatus("PENDING_MINING");
        cert.setCreatedAtIso(OffsetDateTime.now().toString());
        cert.setQrFilename(null);

        Certificate saved = repo.save(cert);
        writeLog("QUEUED_FOR_MINING", saved, "Certificate queued for miner verification");
        return saved;
    }

    // Separate miner finalization
    public Certificate mineCertificate(String certificateId, String minerId) throws IOException, WriterException {

        Certificate cert = repo.findById(certificateId)
                .orElseThrow(() -> new RuntimeException("Certificate not found"));

        if (!"PENDING_MINING".equalsIgnoreCase(safe(cert.getStatus()))) {
            throw new RuntimeException("Certificate is not pending for mining");
        }

        long nextBlockNumber = miningBlockRepository.findFirstByOrderByBlockNumberDesc()
                .map(b -> b.getBlockNumber() + 1)
                .orElse(1L);

        String previousBlockHash = miningBlockRepository.findFirstByOrderByBlockNumberDesc()
                .map(MiningBlock::getBlockHash)
                .orElse("GENESIS");

        MiningResult miningResult = miningService.mine(
                cert.getCertificateHash(),
                safe(minerId),
                cert.getMiningDifficulty(),
                cert.getMinerReward(),
                nextBlockNumber,
                previousBlockHash
        );

        cert.setMinerId(miningResult.getMinerId());
        cert.setMiningDifficulty(miningResult.getDifficulty());
        cert.setMinerReward(miningResult.getReward());
        cert.setMiningNonce(miningResult.getNonce());
        cert.setMinedHash(miningResult.getMinedHash());
        cert.setMiningTimestampIso(miningResult.getTimestampIso());
        cert.setBlockNumber(miningResult.getBlockNumber());
        cert.setPreviousBlockHash(miningResult.getPreviousBlockHash());
        cert.setBlockHash(miningResult.getBlockHash());

        cert.setActive(true);
        cert.setStatus("ACTIVE");

        try {
            blockchainService.issueCertificateHash(cert.getCertificateHash());
        } catch (Exception e) {
            e.printStackTrace();
        }

        String verifyUrl = trimTrailingSlash(publicBaseUrl) + "/verify/" + cert.getCertificateHash();
        cert.setQrFilename(qrCodeUtil.generateQrToFile(verifyUrl, cert.getCertificateHash()));

        Certificate saved = repo.save(cert);

        MiningBlock block = new MiningBlock();
        block.setBlockNumber(miningResult.getBlockNumber());
        block.setPreviousBlockHash(miningResult.getPreviousBlockHash());
        block.setBlockHash(miningResult.getBlockHash());
        block.setCertificateId(saved.getId());
        block.setCertificateHash(saved.getCertificateHash());
        block.setMinerId(miningResult.getMinerId());
        block.setDifficulty(miningResult.getDifficulty());
        block.setReward(miningResult.getReward());
        block.setNonce(miningResult.getNonce());
        block.setTimestampMs(System.currentTimeMillis());
        block.setTimestampIso(OffsetDateTime.now().toString());
        miningBlockRepository.save(block);

        writeMiningLog(saved, "Certificate mined and block created");
        writeLog("MINED", saved, "Certificate mined and activated");
        return saved;
    }

    public VerifyResponse verifyByHash(String hash) {

        VerifyResponse resp = new VerifyResponse();
        resp.setValid(false);
        resp.setTampered(false);
        resp.setOnChain(false);
        resp.setTimestamp(0L);
        resp.setCertificate(null);

        if (hash == null || hash.isBlank()) {
            resp.setMessage("Hash is required");
            return resp;
        }

        String clean = hash.trim();

        Optional<Certificate> opt = repo.findByCertificateHash(clean);
        if (opt.isEmpty()) {
            resp.setMessage("Certificate not found");

            AuditLog l = new AuditLog();
            l.setTimestampMs(System.currentTimeMillis());
            l.setTimestampIso(OffsetDateTime.now().toString());
            l.setAction("VERIFY_MISSING_DB");
            l.setCertificateHash(clean);
            l.setNote("Verify attempted but not found in DB");
            auditLogRepository.save(l);

            return resp;
        }

        Certificate cert = opt.get();
        resp.setCertificate(cert);

        String canonical = canonical(
                makeStudentId(cert.getStudentId(), cert.getStudentName()),
                makeCourseId(cert.getCourseId(), cert.getCourseName()),
                cert.getStudentName(),
                cert.getCourseName(),
                cert.getInstitutionName(),
                cert.getIssueDate(),
                cert.getCgpa()
        );

        String recomputed = sha256Hex(canonical);

        if (cert.getCertificateHash() == null || !recomputed.equalsIgnoreCase(cert.getCertificateHash())) {
            resp.setTampered(true);
            resp.setMessage("⚠️ Certificate data has been TAMPERED (hash mismatch)");
            writeLog("TAMPERED", cert, "Hash mismatch on verification");
            return resp;
        }

        boolean active = (cert.getActive() == null) ? true : cert.getActive();
        String status = (cert.getStatus() == null) ? "ACTIVE" : cert.getStatus();
        if (!active || !"ACTIVE".equalsIgnoreCase(status)) {
            resp.setMessage("⚠️ Certificate exists but is NOT ACTIVE (pending/replaced/revoked).");
            return resp;
        }

        try {
            BlockchainService.VerifyResult vr = blockchainService.verifyCertificateHash(clean);
            resp.setOnChain(vr.exists());
            resp.setTimestamp(vr.timestamp());
        } catch (Exception e) {
            resp.setMessage("❌ Blockchain verification failed: " + e.getMessage());
            return resp;
        }

        if (resp.isOnChain()) {
            resp.setValid(true);
            resp.setMessage("✅ Certificate is VALID (DB + hash match + blockchain confirmed)");
        } else {
            resp.setMessage("❌ Hash not found on blockchain (not issued / invalid)");
        }

        return resp;
    }

    public void deleteCertificateById(String id) {
        if (id == null || id.isBlank()) return;
        repo.findById(id).ifPresent(c -> writeLog("DELETED", c, "Deleted by admin"));
        repo.deleteById(id);
    }

    // ✅ NEW: your rule implementation
    private void validateStudentIdentityRules(Certificate newCert) {
        String newStudentId = safe(newCert.getStudentId());
        String newStudentName = safe(newCert.getStudentName());
        String newCourseId = safe(newCert.getCourseId());

        if (newStudentId.isBlank()) {
            return;
        }

        List<Certificate> sameStudentIdRecords = repo.findByStudentId(newStudentId);

        for (Certificate old : sameStudentIdRecords) {
            String oldName = safe(old.getStudentName());
            String oldCourseId = safe(old.getCourseId());

            // Rule 1: same studentId cannot belong to different studentName
            if (!oldName.equalsIgnoreCase(newStudentName)) {
                throw new RuntimeException(
                        "Student ID " + newStudentId + " already exists for student name '" + oldName +
                        "'. Delete existing records first if you want to assign this student ID to a different name."
                );
            }

            // Rule 2: same studentId + same studentName + same courseId cannot repeat
            if (oldName.equalsIgnoreCase(newStudentName) && oldCourseId.equalsIgnoreCase(newCourseId)) {
                throw new RuntimeException(
                        "Certificate already exists for Student ID " + newStudentId +
                        ", Student Name '" + newStudentName + "', Course ID '" + newCourseId +
                        "'. Same course cannot be entered again."
                );
            }
        }
    }

    private void writeLog(String action, Certificate c, String note) {
        try {
            AuditLog l = new AuditLog();
            l.setTimestampMs(System.currentTimeMillis());
            l.setTimestampIso(OffsetDateTime.now().toString());
            l.setAction(action);

            if (c != null) {
                l.setCertificateId(c.getId());
                l.setStudentId(c.getStudentId());
                l.setCourseId(c.getCourseId());
                l.setStudentName(c.getStudentName());
                l.setCourseName(c.getCourseName());
                l.setInstitutionName(c.getInstitutionName());
                l.setIssueDate(c.getIssueDate() == null ? "" : c.getIssueDate().toString());
                l.setCertificateHash(c.getCertificateHash());
            }

            l.setNote(note);
            auditLogRepository.save(l);
        } catch (Exception ignored) {
        }
    }

    private void writeMiningLog(Certificate c, String note) {
        try {
            MiningLog log = new MiningLog();
            log.setCertificateId(c.getId());
            log.setCertificateHash(c.getCertificateHash());
            log.setMinerId(c.getMinerId());
            log.setMiningDifficulty(c.getMiningDifficulty());
            log.setMinerReward(c.getMinerReward());
            log.setMiningNonce(c.getMiningNonce());
            log.setMinedHash(c.getMinedHash());
            log.setBlockNumber(c.getBlockNumber());
            log.setPreviousBlockHash(c.getPreviousBlockHash());
            log.setBlockHash(c.getBlockHash());
            log.setTimestampMs(System.currentTimeMillis());
            log.setTimestampIso(OffsetDateTime.now().toString());
            log.setNote(note);
            miningLogRepository.save(log);
        } catch (Exception ignored) {
        }
    }

    private String makeStudentId(String id, String name) {
        String clean = safe(id);
        if (!clean.isBlank()) return clean;
        return "SID-" + sha256Hex(safe(name)).substring(0, 10);
    }

    private String makeCourseId(String id, String course) {
        String clean = safe(id);
        if (!clean.isBlank()) return clean;
        return "CID-" + sha256Hex(safe(course)).substring(0, 10);
    }

    private String canonical(String sid, String cid, String s, String c, String i, LocalDate d, String cgpa) {
        return (safe(sid) + "|" + safe(cid) + "|" + safe(s) + "|" + safe(c) + "|" + safe(i) + "|" + (d == null ? "" : d) + "|" + safe(cgpa))
                .trim()
                .toLowerCase();
    }

    private String safe(String s) { return s == null ? "" : s.trim(); }

    private String trimTrailingSlash(String s) {
        if (s == null) return "";
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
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