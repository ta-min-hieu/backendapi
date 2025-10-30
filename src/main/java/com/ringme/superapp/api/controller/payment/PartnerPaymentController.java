package com.ringme.superapp.api.controller.payment;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.service.payment.PaymentLogService;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import lombok.extern.log4j.Log4j2;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.NotNull;

@RestController
@Log4j2
public class PartnerPaymentController {
    @Autowired
    MiniAppService miniAppService;

    @Autowired
    PaymentLogService logRequestPaymentService;

    @GetMapping(value = "/charging-service/partner-check-transaction")
    @ResponseBody
    public ResponseEntity<?> checkTransaction(
            @RequestParam("pid") @NotNull int partnerId,
            @RequestParam("data") @NotNull String encryptedData) {
        JsonObject jsonObject = new JsonObject();
        try {
            Long start = System.currentTimeMillis();
            log.info("partnerId: {}; data: {}; start: {};", partnerId, encryptedData, start);

            /**
             * Giải mã data theo partner token
             */
            Partner partner = miniAppService.getPartnerById(partnerId);
            if (partner == null) {
                log.error("No partner {} exists!", partnerId);

                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("message", "No partner exists!");
                jsonObject.addProperty("data", "");
                ResponseEntity.ok().body(jsonObject);
            }

            String plainData = RSAEncryptUtil.decryptAES(encryptedData, partner.getToken());

            log.info("partnerId: {}, plainData: {}", partnerId, plainData);

            //Dữ liệu sau giải mã
            JSONObject jsonObject1 = new JSONObject(plainData);
//            String userId = jsonObject1.getString("uid");
//            Integer miniAppId = jsonObject1.getInt("sid");
            String partnerTransaction = jsonObject1.getString("tid");
//            String timestamp = jsonObject1.getString("t");


            /**
             * Kiểm tra giao dịch này đã thực hiện chưa
             */
            PaymentLog paymentLog = logRequestPaymentService.findByPartnerTx(partnerId, partnerTransaction);
            if (paymentLog == null) {
                log.error("partnerId: {}, Tx: {} - Transaction does not exist yet!", partnerId, partnerTransaction);

                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("message", "Transaction does not exist yet!");
                jsonObject.addProperty("data", "");
                ResponseEntity.ok().body(jsonObject1);
            }

            JsonObject object = new JsonObject();
            object.addProperty("uid", paymentLog.getUserId());
            object.addProperty("sid", paymentLog.getMiniAppId());
            object.addProperty("tid", paymentLog.getPartnerTransaction());
            object.addProperty("st", paymentLog.getStatus()); //101 Processing! - 200 success - 404 err
            object.addProperty("des", paymentLog.getNote());

            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", object);

            return ResponseEntity.ok().body(jsonObject1);
        } catch (Exception e) {
            log.info("Exception: {}, {}", partnerId, encryptedData, e);
            jsonObject.addProperty("code", 201);
            jsonObject.addProperty("message", e.toString());
            jsonObject.addProperty("data", "");
            return ResponseEntity.ok().body(jsonObject);
        }
    }

}
