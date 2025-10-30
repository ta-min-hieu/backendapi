package com.ringme.superapp.api.controller;

import com.ringme.superapp.api.dto.Response;
import com.ringme.superapp.api.service.AccountLinkService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Log4j2
@RequestMapping("/account-link")
@RestController
public class AccountLinkController {
    @Autowired
    AccountLinkService service;

    @GetMapping("/get-account-links-by-username")
    public ResponseEntity<?> getAccountLinksByUsername() {
        return ResponseEntity.ok().body(new Response(200, "Success", service.getAccountLinksByUsername()));
    }

    @GetMapping("/get-account-links-by-linked-username")
    public ResponseEntity<?> getAccountLinksByLinkedUsername() {
        return ResponseEntity.ok().body(new Response(200, "Success", service.getAccountLinksByLinkedUsername()));
    }

    @PostMapping("/change-account-linked")
    public ResponseEntity<?> changeAccountLinked(@RequestParam String linkedUsername) {
        return ResponseEntity.ok().body(service.changeAccountLinked(linkedUsername));
    }

    @PostMapping("/remove-account-link-of-username")
    public ResponseEntity<?> removeAccountLinkOfUsername(@RequestParam String linkedUsername) {
        return ResponseEntity.ok().body(service.removeAccountLinkOfUsername(linkedUsername));
    }

    @PostMapping("/remove-account-link-of-linked-username")
    public ResponseEntity<?> removeAccountLinkOfLinkedUsername(@RequestParam String username) {
        return ResponseEntity.ok().body(service.removeAccountLinkOfLinkedUsername(username));
    }

    @PostMapping("/get-otp-to-add-account-link")
    public ResponseEntity<?> getOtpToAddAccountLink(@RequestParam String linkedUsername) {
        return ResponseEntity.ok().body(service.getOtpToAddAccountLink(linkedUsername));
    }

    @PostMapping("/add-account-link")
    public ResponseEntity<?> addAccountLink(@RequestParam String linkedUsername,
                                            @RequestParam String otp) {
        return ResponseEntity.ok().body(service.addAccountLink(linkedUsername, otp));
    }
}
