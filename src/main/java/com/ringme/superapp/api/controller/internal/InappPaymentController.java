package com.ringme.superapp.api.controller.internal;

import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.service.payment.InappPaymentService;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PlainDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.servlet.http.HttpServletRequest;

@Log4j2
@RestController
@RequestMapping("/inapp")
public class InappPaymentController {
    @Autowired
    InappPaymentService service;

    @PostMapping(value = "/charging-service/request")
    public ResponseEntity<?> requestPayment(@RequestBody PlainDto plain, HttpServletRequest httpServletRequest) {
        log.info("plain|{}", plain);
        return ResponseEntity.ok().body(service.requestPaymentHandler(plain, httpServletRequest));
    }

    // submit otp
    @PostMapping("/charging-service")
    public ResponseEntity<?> submit(@RequestBody ConfirmOtpDto dataForm, HttpServletRequest httpServletRequest) {
        log.info("dataForm|{}", dataForm);
        return ResponseEntity.ok().body(service.submitPaymentHandler(dataForm, httpServletRequest));
    }

    @GetMapping("/get-packages-by-msisdn")
    public ResponseEntity<?> getPackagesByMsisdn(@RequestParam("msisdn") String msisdn,
                                                 @RequestParam("page") @Min(0) int page,
                                                 @RequestParam("size") @Min(1) @Max(50) int size) {
        log.info("Msisdn|" + msisdn + "|Page|" + page + "|Size|" + size);
        return ResponseEntity.ok(new ResponseDto("200", "Success", service.getPackagesByMsisdn(page, size, msisdn)));
    }
}
