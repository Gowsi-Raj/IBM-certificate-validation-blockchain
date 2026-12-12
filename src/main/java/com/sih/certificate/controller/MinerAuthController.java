package com.sih.certificate.controller;

import com.sih.certificate.model.Certificate;
import com.sih.certificate.repository.CertificateRepository;
import com.sih.certificate.repository.MiningBlockRepository;
import com.sih.certificate.service.CertificateService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.concurrent.ThreadLocalRandom;

@Controller
@RequestMapping("/miner")
public class MinerAuthController {

    private final CertificateRepository certificateRepository;
    private final CertificateService certificateService;

    // ✅ NEW
    private final MiningBlockRepository miningBlockRepository;

    public MinerAuthController(CertificateRepository certificateRepository,
                               CertificateService certificateService,
                               MiningBlockRepository miningBlockRepository) {
        this.certificateRepository = certificateRepository;
        this.certificateService = certificateService;
        this.miningBlockRepository = miningBlockRepository;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        if (error != null) {
            model.addAttribute("error", "Invalid miner credentials, please try again.");
        }
        return "miner-login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session) {

        if ("miner".equals(username) && "miner123".equals(password)) {
            session.setAttribute("miner", true);
            session.setAttribute("minerUser", username);
            return "redirect:/miner/dashboard";
        }

        return "redirect:/miner/login?error=1";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (session.getAttribute("miner") == null) return "redirect:/miner/login";

        model.addAttribute("pendingCertificates",
                certificateRepository.findByStatusOrderByCreatedAtIsoDesc("PENDING_MINING"));

        return "miner-dashboard";
    }

    // ✅ NEW: blocks page
    @GetMapping("/blocks")
    public String blocksPage(HttpSession session, Model model) {
        if (session.getAttribute("miner") == null) return "redirect:/miner/login";

        model.addAttribute("blocks", miningBlockRepository.findAll());
        return "miner-blocks";
    }

    @GetMapping("/challenge/{id}")
    public String showChallenge(@PathVariable String id,
                                HttpSession session,
                                Model model,
                                RedirectAttributes ra) {

        if (session.getAttribute("miner") == null) return "redirect:/miner/login";

        Certificate cert = certificateRepository.findById(id).orElse(null);
        if (cert == null) {
            ra.addFlashAttribute("err", "Certificate not found.");
            return "redirect:/miner/dashboard";
        }

        if (!"PENDING_MINING".equalsIgnoreCase(cert.getStatus())) {
            ra.addFlashAttribute("err", "This certificate is not pending for mining.");
            return "redirect:/miner/dashboard";
        }

        prepareNewArithmeticChallenge(session, cert, model);
        return "miner-puzzle";
    }

    @PostMapping("/challenge/{id}")
    public String verifyChallengeAndMine(@PathVariable String id,
                                         @RequestParam String answer,
                                         HttpSession session,
                                         RedirectAttributes ra,
                                         Model model) {

        if (session.getAttribute("miner") == null) return "redirect:/miner/login";

        Certificate cert = certificateRepository.findById(id).orElse(null);
        if (cert == null) {
            ra.addFlashAttribute("err", "Certificate not found.");
            return "redirect:/miner/dashboard";
        }

        String sessionCertId = (String) session.getAttribute("miningChallengeCertId");
        Integer expectedAnswer = (Integer) session.getAttribute("miningChallengeExpectedAnswer");
        Long expiresAtMs = (Long) session.getAttribute("miningChallengeExpiresAtMs");

        if (sessionCertId == null || expectedAnswer == null || expiresAtMs == null || !id.equals(sessionCertId)) {
            ra.addFlashAttribute("err", "Mining challenge expired. Please try again.");
            return "redirect:/miner/dashboard";
        }

        long now = System.currentTimeMillis();
        if (now > expiresAtMs) {
            prepareNewArithmeticChallenge(session, cert, model);
            model.addAttribute("error", "Time is over. New puzzle generated.");
            return "miner-puzzle";
        }

        int userAnswer;
        try {
            userAnswer = Integer.parseInt(answer == null ? "" : answer.trim());
        } catch (Exception e) {
            prepareNewArithmeticChallenge(session, cert, model);
            model.addAttribute("error", "Invalid answer. Please enter a number.");
            return "miner-puzzle";
        }

        if (userAnswer != expectedAnswer) {
            prepareNewArithmeticChallenge(session, cert, model);
            model.addAttribute("error", "Wrong answer. New puzzle generated.");
            return "miner-puzzle";
        }

        try {
            String minerUser = (String) session.getAttribute("minerUser");
            certificateService.mineCertificate(id, minerUser);

            session.removeAttribute("miningChallengeCertId");
            session.removeAttribute("miningChallengeExpectedAnswer");
            session.removeAttribute("miningChallengeExpiresAtMs");
            session.removeAttribute("miningChallengeQuestion");

            ra.addFlashAttribute("msg", "Puzzle solved and certificate mined successfully ✅");
        } catch (Exception e) {
            e.printStackTrace();
            ra.addFlashAttribute("err", "Mining failed: " + e.getMessage());
        }

        return "redirect:/miner/dashboard";
    }

    @PostMapping("/mine/{id}")
    public String mineCertificate(@PathVariable String id,
                                  HttpSession session,
                                  RedirectAttributes ra) {
        if (session.getAttribute("miner") == null) return "redirect:/miner/login";
        return "redirect:/miner/challenge/" + id;
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    private void prepareNewArithmeticChallenge(HttpSession session, Certificate cert, Model model) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        int a = random.nextInt(10, 50);
        int b = random.nextInt(10, 50);

        String[] ops = {"+", "-", "*"};
        String op = ops[random.nextInt(ops.length)];

        int result;
        switch (op) {
            case "-" -> {
                if (b > a) {
                    int temp = a;
                    a = b;
                    b = temp;
                }
                result = a - b;
            }
            case "*" -> {
                a = random.nextInt(2, 13);
                b = random.nextInt(2, 13);
                result = a * b;
            }
            default -> result = a + b;
        }

        String question = "Solve this arithmetic puzzle to authorize mining: " + a + " " + op + " " + b + " = ?";

        long durationSeconds = 30;
        long expiresAtMs = System.currentTimeMillis() + (durationSeconds * 1000);

        session.setAttribute("miningChallengeCertId", cert.getId());
        session.setAttribute("miningChallengeExpectedAnswer", result);
        session.setAttribute("miningChallengeExpiresAtMs", expiresAtMs);
        session.setAttribute("miningChallengeQuestion", question);

        model.addAttribute("certificate", cert);
        model.addAttribute("challengeText", question);
        model.addAttribute("expiresAtMs", expiresAtMs);
        model.addAttribute("durationSeconds", durationSeconds);
    }
}