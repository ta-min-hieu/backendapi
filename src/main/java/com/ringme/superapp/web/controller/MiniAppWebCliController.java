package com.ringme.superapp.web.controller;

import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.layout.LayoutMiniApp;
import com.ringme.superapp.api.service.HomeService;
import com.ringme.superapp.api.service.payment.MiniAppWebService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Log4j2
@Controller
@RequestMapping("/mini-app-web-cli")
public class MiniAppWebCliController {
    @Autowired
    MiniAppWebService service;
    @Autowired
    HomeService homeService;

    @GetMapping(value = "/index")
    public String index(
            Model model,
            @RequestParam(required = false) String msisdn
    ) {
        Map<String, Object> result;
        if (msisdn != null && !msisdn.isEmpty() && homeService.isMiniAppReviewer(msisdn))
            result = homeService.getMiniAppsByConditions(Arrays.asList("1", "2"), Arrays.asList("1", "2", "3"), null, 0, 100);
        else
            result = homeService.getMiniAppsByConditions(Arrays.asList("2"), Arrays.asList("1", "2", "3"), null, 0, 100);

        List<LayoutMiniApp> miniApps = (List<LayoutMiniApp>) result.get("data");
        log.info("miniApps: {}", miniApps);

        List<LayoutMiniApp> featureApps = miniApps.stream()
                .filter(app -> (app.getType() == 1 || app.getType() == 3) && app.getIsMiniAppWeb() != null && app.getIsMiniAppWeb() == 1)
                .collect(Collectors.toList());

        List<LayoutMiniApp> gamezones = miniApps.stream()
                .filter(app -> app.getType() == 2 && app.getIsMiniAppWeb() != null && app.getIsMiniAppWeb() == 1)
                .collect(Collectors.toList());

        model.addAttribute("featureApps", featureApps);
        model.addAttribute("gamezones", gamezones);

        return "mini-app-web/index";
    }

    @PostMapping(value = "/login")
    public ResponseEntity<?> login(
            @RequestParam("username") String username,
            @RequestParam("password") String password)
    {
        log.info("username: {}", username);
        return ResponseEntity.ok(service.login(username, password));
    }

    @PostMapping(value = {"/register", "/update-profile"})
    public ResponseEntity<?> register(
            @ModelAttribute User user,
            @RequestParam(required = false) String avatarUpload,
            @RequestParam(required = false) String otp) {
        log.info("user: {}, otp: {}", user, otp);

        return ResponseEntity.ok(service.store(user, avatarUpload, otp));
    }

    @PostMapping(value = "/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @RequestParam("username") String username,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("otp") String otp) {

        return ResponseEntity.ok(service.forgotPassword(username, newPassword, otp));
    }
}
