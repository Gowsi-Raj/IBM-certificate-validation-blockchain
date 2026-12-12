package com.sih.certificate.controller;

import com.sih.certificate.model.DeleteRequest;
import com.sih.certificate.repository.DeleteRequestRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.OffsetDateTime;

@Controller
@RequestMapping("/super-admin")
public class SuperAdminController {

    private final DeleteRequestRepository deleteRequestRepo;

    public SuperAdminController(DeleteRequestRepository deleteRequestRepo) {
        this.deleteRequestRepo = deleteRequestRepo;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        if (error != null) model.addAttribute("error", "Invalid credentials, please try again.");
        return "super-admin-login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session) {

        if ("superadmin".equals(username) && "superadmin123".equals(password)) {
            session.setAttribute("superAdmin", true);
            return "redirect:/super-admin/dashboard";
        }
        return "redirect:/super-admin/login?error=1";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (session.getAttribute("superAdmin") == null) return "redirect:/super-admin/login";

        var pending = deleteRequestRepo.findAllByStatusOrderByCreatedAtMsDesc("PENDING");
        model.addAttribute("pendingRequests", pending);
        model.addAttribute("pendingCount", pending.size());

        return "super-admin-dashboard";
    }

    @PostMapping("/requests/{id}/approve")
    public String approve(@PathVariable String id,
                          @RequestParam(required = false) String decisionNote,
                          HttpSession session,
                          RedirectAttributes ra) {

        if (session.getAttribute("superAdmin") == null) return "redirect:/super-admin/login";

        DeleteRequest req = deleteRequestRepo.findById(id).orElse(null);
        if (req == null) {
            ra.addFlashAttribute("err", "Request not found");
            return "redirect:/super-admin/dashboard";
        }

        req.setStatus("APPROVED");
        req.setReviewedBy("superadmin");
        req.setReviewedAtMs(System.currentTimeMillis());
        req.setReviewedAtIso(OffsetDateTime.now().toString());
        req.setDecisionNote(decisionNote == null ? "" : decisionNote.trim());
        deleteRequestRepo.save(req);

        ra.addFlashAttribute("msg", "Approved ✅ Admin can now delete the certificate.");
        return "redirect:/super-admin/dashboard";
    }

    @PostMapping("/requests/{id}/reject")
    public String reject(@PathVariable String id,
                         @RequestParam(required = false) String decisionNote,
                         HttpSession session,
                         RedirectAttributes ra) {

        if (session.getAttribute("superAdmin") == null) return "redirect:/super-admin/login";

        DeleteRequest req = deleteRequestRepo.findById(id).orElse(null);
        if (req == null) {
            ra.addFlashAttribute("err", "Request not found");
            return "redirect:/super-admin/dashboard";
        }

        req.setStatus("REJECTED");
        req.setReviewedBy("superadmin");
        req.setReviewedAtMs(System.currentTimeMillis());
        req.setReviewedAtIso(OffsetDateTime.now().toString());
        req.setDecisionNote(decisionNote == null ? "" : decisionNote.trim());
        deleteRequestRepo.save(req);

        ra.addFlashAttribute("msg", "Rejected ❌ Admin cannot delete this certificate.");
        return "redirect:/super-admin/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}