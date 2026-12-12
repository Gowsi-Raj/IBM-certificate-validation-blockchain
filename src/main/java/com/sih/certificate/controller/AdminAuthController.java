package com.sih.certificate.controller;

import com.sih.certificate.model.DeleteRequest;
import com.sih.certificate.repository.AuditLogRepository;
import com.sih.certificate.repository.CertificateRepository;
import com.sih.certificate.repository.DeleteRequestRepository;
import com.sih.certificate.repository.MiningLogRepository;
import com.sih.certificate.service.CertificateService;
import jakarta.servlet.http.HttpSession;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;

@Controller
@RequestMapping("/admin")
public class AdminAuthController {

    private final CertificateService certificateService;
    private final CertificateRepository certificateRepository;
    private final AuditLogRepository auditLogRepository;
    private final DeleteRequestRepository deleteRequestRepository;
    private final MiningLogRepository miningLogRepository;

    public AdminAuthController(CertificateService certificateService,
                               CertificateRepository certificateRepository,
                               AuditLogRepository auditLogRepository,
                               DeleteRequestRepository deleteRequestRepository,
                               MiningLogRepository miningLogRepository) {
        this.certificateService = certificateService;
        this.certificateRepository = certificateRepository;
        this.auditLogRepository = auditLogRepository;
        this.deleteRequestRepository = deleteRequestRepository;
        this.miningLogRepository = miningLogRepository;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        if (error != null) model.addAttribute("error", "Invalid credentials, please try again.");
        return "admin-login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session) {
        if ("admin".equals(username) && "admin123".equals(password)) {
            session.setAttribute("admin", true);
            session.setAttribute("adminUser", "admin");
            return "redirect:/admin/dashboard";
        }
        return "redirect:/admin/login?error=1";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (session.getAttribute("admin") == null) return "redirect:/admin/login";

        var certs = certificateRepository.findAll();
        model.addAttribute("certificates", certs);

        java.util.Map<String, String> latestReqStatusByCertId = new java.util.HashMap<>();
        java.util.Map<String, String> latestReqDecisionNoteByCertId = new java.util.HashMap<>();
        java.util.Map<String, Boolean> latestReqConsumedByCertId = new java.util.HashMap<>();

        for (var c : certs) {
            deleteRequestRepository
                    .findFirstByCertificateIdOrderByCreatedAtMsDesc(c.getId())
                    .ifPresent(r -> {
                        latestReqStatusByCertId.put(c.getId(), r.getStatus());
                        latestReqDecisionNoteByCertId.put(c.getId(), r.getDecisionNote() == null ? "" : r.getDecisionNote());
                        latestReqConsumedByCertId.put(c.getId(), r.getConsumed() != null && r.getConsumed());
                    });
        }

        model.addAttribute("latestReqStatusByCertId", latestReqStatusByCertId);
        model.addAttribute("latestReqDecisionNoteByCertId", latestReqDecisionNoteByCertId);
        model.addAttribute("latestReqConsumedByCertId", latestReqConsumedByCertId);

        return "admin-dashboard";
    }

    @PostMapping("/certificates/create")
    public String createCertificate(@RequestParam(required = false) String studentId,
                                    @RequestParam(required = false) String courseId,
                                    @RequestParam String studentName,
                                    @RequestParam String courseName,
                                    @RequestParam String institutionName,
                                    @RequestParam String issueDate,
                                    @RequestParam(required = false) String cgpa,
                                    @RequestParam(required = false) Integer miningDifficulty,
                                    @RequestParam(required = false) String minerReward,
                                    HttpSession session,
                                    RedirectAttributes ra) {

        if (session.getAttribute("admin") == null) return "redirect:/admin/login";

        try {
            // minerId is not taken from admin anymore
            certificateService.createCertificate(
                    studentId,
                    courseId,
                    studentName,
                    courseName,
                    institutionName,
                    issueDate,
                    cgpa,
                    "",
                    miningDifficulty,
                    minerReward
            );
            ra.addFlashAttribute("msg", "Certificate queued for mining ✅");
        } catch (Exception e) {
            e.printStackTrace();
            ra.addFlashAttribute("err", "Create failed: " + e.getMessage());
        }

        return "redirect:/admin/dashboard";
    }

    @PostMapping("/certificates/{id}/delete-request")
    public String requestDelete(@PathVariable String id,
                                @RequestParam String reason,
                                HttpSession session,
                                RedirectAttributes ra) {

        if (session.getAttribute("admin") == null) return "redirect:/admin/login";

        if (reason == null || reason.trim().length() < 5) {
            ra.addFlashAttribute("err", "Reason is required (min 5 characters).");
            return "redirect:/admin/dashboard";
        }

        var latestOpt = deleteRequestRepository.findFirstByCertificateIdOrderByCreatedAtMsDesc(id);
        if (latestOpt.isPresent() && "PENDING".equalsIgnoreCase(latestOpt.get().getStatus())) {
            ra.addFlashAttribute("err", "A delete request is already pending for this certificate.");
            return "redirect:/admin/dashboard";
        }

        var certOpt = certificateRepository.findById(id);
        if (certOpt.isEmpty()) {
            ra.addFlashAttribute("err", "Certificate not found.");
            return "redirect:/admin/dashboard";
        }

        DeleteRequest req = new DeleteRequest();
        req.setCertificateId(id);
        req.setCertificateHash(certOpt.get().getCertificateHash());
        req.setRequestedBy((String) session.getAttribute("adminUser"));
        req.setReason(reason.trim());
        req.setStatus("PENDING");
        req.setCreatedAtMs(System.currentTimeMillis());
        req.setCreatedAtIso(OffsetDateTime.now().toString());
        req.setConsumed(false);
        req.setConsumedAtMs(0L);
        req.setConsumedAtIso("");

        deleteRequestRepository.save(req);

        ra.addFlashAttribute("msg", "Delete request sent to Super Admin ✅");
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/certificates/{id}/delete")
    public String deleteCertificate(@PathVariable String id,
                                    HttpSession session,
                                    RedirectAttributes ra) {

        if (session.getAttribute("admin") == null) return "redirect:/admin/login";

        var latestOpt = deleteRequestRepository.findFirstByCertificateIdOrderByCreatedAtMsDesc(id);

        if (latestOpt.isEmpty()) {
            ra.addFlashAttribute("err", "Super Admin approval required. Send a delete request first.");
            return "redirect:/admin/dashboard";
        }

        DeleteRequest latest = latestOpt.get();
        String status = latest.getStatus() == null ? "" : latest.getStatus();

        if (!"APPROVED".equalsIgnoreCase(status)) {
            ra.addFlashAttribute("err", "Delete not allowed. Latest request status is: " + status + ". Send a new request.");
            return "redirect:/admin/dashboard";
        }

        boolean consumed = latest.getConsumed() != null && latest.getConsumed();
        if (consumed) {
            ra.addFlashAttribute("err", "This approval was already used. Send a new delete request.");
            return "redirect:/admin/dashboard";
        }

        try {
            certificateService.deleteCertificateById(id);
            latest.setConsumed(true);
            latest.setConsumedAtMs(System.currentTimeMillis());
            latest.setConsumedAtIso(OffsetDateTime.now().toString());
            deleteRequestRepository.save(latest);
            ra.addFlashAttribute("msg", "Deleted successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            ra.addFlashAttribute("err", "Delete failed: " + e.getMessage());
        }

        return "redirect:/admin/dashboard";
    }

    // ✅ AUDIT LOG PDF
    @GetMapping("/logs.pdf")
    public ResponseEntity<byte[]> downloadLogsPdf(HttpSession session) throws Exception {
        if (session.getAttribute("admin") == null) {
            return ResponseEntity.status(302).header("Location", "/admin/login").build();
        }

        var logs = auditLogRepository.findAllByOrderByTimestampMsDesc();

        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            PDRectangle size = PDRectangle.A4;
            float margin = 36;
            float yStart = size.getHeight() - margin;
            float y = yStart;

            float leading = 12;
            int fontSizeTitle = 13;
            int fontSize = 9;

            PDPage page = new PDPage(size);
            doc.addPage(page);

            PDPageContentStream cs = new PDPageContentStream(doc, page);

            cs.setFont(PDType1Font.HELVETICA_BOLD, fontSizeTitle);
            cs.beginText();
            cs.newLineAtOffset(margin, y);
            cs.showText("Certificate Audit Logs");
            cs.endText();

            y -= 18;
            cs.setFont(PDType1Font.COURIER, fontSize);

            String header =
                    pad("TIME(ISO)", 26) + " " +
                    pad("ACTION", 14) + " " +
                    pad("SID", 14) + " " +
                    pad("SNAME", 18) + " " +
                    pad("CID", 14) + " " +
                    pad("COURSE", 18) + " " +
                    pad("INST", 18) + " " +
                    pad("HASH", 14) + " " +
                    pad("NOTE", 24);

            y = writeLine(cs, header, margin, y, leading);
            String sep = repeat("-", 26+1+14+1+14+1+18+1+14+1+18+1+18+1+14+1+24);
            y = writeLine(cs, sep, margin, y, leading);

            for (var l : logs) {
                if (y < margin + 40) {
                    cs.close();
                    page = new PDPage(size);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    cs.setFont(PDType1Font.COURIER, fontSize);
                    y = yStart;
                    y = writeLine(cs, header, margin, y, leading);
                    y = writeLine(cs, sep, margin, y, leading);
                }

                String time = safe(l.getTimestampIso());
                String action = safe(l.getAction());
                String sid = safe(l.getStudentId());
                String sname = safe(l.getStudentName());
                String cid = safe(l.getCourseId());
                String cname = safe(l.getCourseName());
                String inst = safe(l.getInstitutionName());
                String hash = safe(l.getCertificateHash());
                if (hash.length() > 12) hash = hash.substring(0, 12) + "..";
                String note = safe(l.getNote());

                String row =
                        pad(time, 26) + " " +
                        pad(action, 14) + " " +
                        pad(sid, 14) + " " +
                        pad(sname, 18) + " " +
                        pad(cid, 14) + " " +
                        pad(cname, 18) + " " +
                        pad(inst, 18) + " " +
                        pad(hash, 14) + " " +
                        pad(note, 24);

                y = writeLine(cs, row, margin, y, leading);
            }

            cs.close();
            doc.save(baos);

            String filename = "audit-logs-" + OffsetDateTime.now().toString().replace(":", "-") + ".pdf";

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(baos.toByteArray());
        }
    }

    // ✅ MINING LOG PDF
    @GetMapping("/mining-logs.pdf")
    public ResponseEntity<byte[]> downloadMiningLogsPdf(HttpSession session) throws Exception {
        if (session.getAttribute("admin") == null) {
            return ResponseEntity.status(302).header("Location", "/admin/login").build();
        }

        var logs = miningLogRepository.findAllByOrderByTimestampMsDesc();

        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            PDRectangle size = PDRectangle.A4;
            float margin = 36;
            float yStart = size.getHeight() - margin;
            float y = yStart;

            float leading = 12;
            int fontSizeTitle = 13;
            int fontSize = 8;

            PDPage page = new PDPage(size);
            doc.addPage(page);

            PDPageContentStream cs = new PDPageContentStream(doc, page);

            cs.setFont(PDType1Font.HELVETICA_BOLD, fontSizeTitle);
            cs.beginText();
            cs.newLineAtOffset(margin, y);
            cs.showText("Mining Logs");
            cs.endText();

            y -= 18;
            cs.setFont(PDType1Font.COURIER, fontSize);

            String header =
                    pad("TIME", 24) + " " +
                    pad("MINER", 10) + " " +
                    pad("DIFF", 5) + " " +
                    pad("REWARD", 10) + " " +
                    pad("NONCE", 10) + " " +
                    pad("BLOCK#", 7) + " " +
                    pad("CERT_HASH", 14) + " " +
                    pad("BLOCK_HASH", 14) + " " +
                    pad("NOTE", 18);

            y = writeLine(cs, header, margin, y, leading);
            String sep = repeat("-", 24+1+10+1+5+1+10+1+10+1+7+1+14+1+14+1+18);
            y = writeLine(cs, sep, margin, y, leading);

            for (var l : logs) {
                if (y < margin + 40) {
                    cs.close();
                    page = new PDPage(size);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    cs.setFont(PDType1Font.COURIER, fontSize);
                    y = yStart;
                    y = writeLine(cs, header, margin, y, leading);
                    y = writeLine(cs, sep, margin, y, leading);
                }

                String certHash = safe(l.getCertificateHash());
                if (certHash.length() > 12) certHash = certHash.substring(0, 12) + "..";

                String blockHash = safe(l.getBlockHash());
                if (blockHash.length() > 12) blockHash = blockHash.substring(0, 12) + "..";

                String row =
                        pad(safe(l.getTimestampIso()), 24) + " " +
                        pad(safe(l.getMinerId()), 10) + " " +
                        pad(String.valueOf(l.getMiningDifficulty()), 5) + " " +
                        pad(safe(l.getMinerReward()), 10) + " " +
                        pad(String.valueOf(l.getMiningNonce()), 10) + " " +
                        pad(String.valueOf(l.getBlockNumber()), 7) + " " +
                        pad(certHash, 14) + " " +
                        pad(blockHash, 14) + " " +
                        pad(safe(l.getNote()), 18);

                y = writeLine(cs, row, margin, y, leading);
            }

            cs.close();
            doc.save(baos);

            String filename = "mining-logs-" + OffsetDateTime.now().toString().replace(":", "-") + ".pdf";

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(baos.toByteArray());
        }
    }

    private static float writeLine(PDPageContentStream cs, String text, float x, float y, float leading) throws Exception {
        cs.beginText();
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - leading;
    }

    private static String pad(String s, int len) {
        s = (s == null) ? "" : s;
        s = s.replace("\n", " ").replace("\r", " ").replace("\t", " ").trim();
        if (s.length() > len) return s.substring(0, len - 1) + "…";
        return s + " ".repeat(Math.max(0, len - s.length()));
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    private static String safe(String s) { return s == null ? "" : s; }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}