package com.ringme.superapp.api.controller.payment;

import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.payment.MiniAppWebService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

@Log4j2
@RestController
@RequestMapping("/mini-app-web")
public class MiniAppWebController {
    @Autowired
    MiniAppWebService service;
    @Autowired
    AuthenticationService authService;

    @PostMapping(value = "/open-mini-app")
    public ResponseEntity<?> openMiniApp(
            HttpServletRequest httpServletRequest,
            @RequestParam("miniAppId") Integer miniappId,
            @RequestParam("partnerId") Integer partnerId
            ) {
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);

        return ResponseEntity.ok(service.openMiniApp(msisdn, miniappId, partnerId));
    }
}
