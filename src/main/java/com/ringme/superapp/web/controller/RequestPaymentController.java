package com.ringme.superapp.web.controller;

import com.ringme.superapp.api.dto.lumicash.Request;
import com.ringme.superapp.api.dto.payment.CallPartnerDto;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PaymentRequestResultDto;
import com.ringme.superapp.web.service.LumicashPaymentGatewayService;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Log4j2
@Controller
public class RequestPaymentController {
    @Autowired
    PaymentRequestService service;
    @Autowired
    LumicashPaymentGatewayService lumicashPaymentGatewayService;

    // Partner gọi truyền data sang yu cầu xác thực thanh toán
    @GetMapping(value = "/charging-service")
    public String requestPayment(
            @RequestParam("pid") int partnerId,
            @RequestParam("data") String dt,
            Model model
    ) {
        log.info("pid|{}|data|{}", partnerId, dt);
        PaymentRequestResultDto obj = service.paymentRequestHandler(partnerId, dt);

        model.addAttribute("obj", obj);
        return obj.getViewReturnUrl();
    }

    // submit otp
    @PostMapping("/charging-service")
    public String submit(@ModelAttribute("model") ConfirmOtpDto dataForm,
                         Model model) {
        log.info("dataForm|{}", dataForm);
        PaymentRequestResultDto obj = service.submitHandler(dataForm);

        model.addAttribute("obj", obj);
        return obj.getViewReturnUrl();
    }

    @PostMapping(value = "/charging-service/check-transaction")
    public ResponseEntity<?> checkTransaction(@RequestParam("partnerId") int partnerId,
                                              @RequestParam("transaction") String transaction,
                                              @RequestParam("ts") long timestamp,
                                              @RequestParam("signature") String signature) {
        return ResponseEntity.ok().body(service.checkTransaction(partnerId, transaction, timestamp, signature));
    }

    @PostMapping(value = "/charging-service/call-partner")
    public ResponseEntity<?> checkTransaction(@RequestBody CallPartnerDto dto) {
        log.info("callPartner|{}", dto);
        return ResponseEntity.ok().body(service.callPartner(dto));
    }

    @PostMapping(value = "/charging-service/pay-on-behalf-of-partner")
    public ResponseEntity<?> payOnBeHalfOfPartner(@RequestBody MiniappRewardDto reward) {
        return ResponseEntity.ok().body(lumicashPaymentGatewayService.handlePayOnBehalfOfPartner(reward));
    }

    @PostMapping(value = "/charging-service/pay-on-behalf-of-partner-test")
    public ResponseEntity<?> payOnBeHalfOfPartnerTest(@RequestParam("DesMobile") String DesMobile,
                                                      @RequestParam("TransAmount") double TransAmount,
                                                      @RequestParam("Content") String Content,
                                                      @RequestParam("Description") String Description,
                                                      @RequestParam("PartnerCode") String PartnerCode,
                                                      @RequestParam("walletUser") String walletUser,
                                                      @RequestParam("walletPass") String walletPass,
                                                      @RequestParam("walletMackey") String walletMackey) {
        Request request = new Request();
        request.setPartnerCode(PartnerCode);
        request.setDesMobile(DesMobile);
        request.setTransAmount(TransAmount);
        request.setContent(Content);
        request.setDescription(Description);

        log.info("request|{}", request);
        return ResponseEntity.ok().body(lumicashPaymentGatewayService.payOnBehalfOfPartner(request, walletUser, walletPass, walletMackey));
    }
}
