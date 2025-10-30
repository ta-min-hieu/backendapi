package com.ringme.superapp.api.controller.nologin;

import com.ringme.superapp.api.service.lumicare.LumicareService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Log4j2
@RestController
@RequestMapping("/without-bearer/lumicare")
public class LumicareController {
    @Autowired
    LumicareService service;

    @PostMapping("/login-lumicare-by-lumitel-acc")
    public ResponseEntity<?> loginLumicareByLumitelAcc(@RequestParam String msisdn,
                                                       @RequestParam long timestamp,
                                                       @RequestParam String security) {
        return ResponseEntity.ok().body(service.loginLumicareByLumitelAcc(msisdn, timestamp, security));
    }

    @PostMapping("/login-my-lumitel-by-lumicare-acc")
    public ResponseEntity<?> loginMyLumitelByLumicareAcc(
            @RequestParam String msisdn,
            @RequestParam long timestamp,
            @RequestParam String security,

            @RequestParam("platform") String client_type, //
            @RequestParam("os_version") String os_version, //
            @RequestParam("device") String device_name, //
            @RequestParam("revision") String revision, //
            @RequestParam("version") String app_version, //
            @RequestParam("countryCode") String countryCode) {
        return ResponseEntity.ok().body(service.loginMyLumitelByLumicareAcc(msisdn, timestamp, security, client_type, os_version, device_name, revision, app_version, countryCode));
    }
}
