package com.ringme.superapp.api.service.payment;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dto.DataRs;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Date;

@Service
@Log4j2
public class PaymentAsyncService {
    @Autowired
    PaymentLogService paymentLogService;
    @Autowired
    @Qualifier("miniAppPaymentResTemplate")
    RestTemplate restTemplate;

    @Async
    public void callApiNotifyThePartnerOfTheTransactionResultsHandler(PaymentLog paymentLog, Partner partner, MiniApp miniApp) {
        String partnerTx = paymentLog.getPartnerTransaction();
        String lumitelTx = paymentLog.getLumitelTransaction();

        log.info("Call partner: {} with partnerTx: {}, lumiteTx: {}", partner.getId(), partnerTx, lumitelTx);
        try {
            ResponseEntity<String> response = null;
            HttpEntity<DataRs> request = null;
            try {
                String partnerToken = getPartnerTokenPaymentResultJsonData(paymentLog, partner);
                String callbackUrl = miniApp.getCallbackUrl();

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                DataRs dataRs = new DataRs();
                dataRs.setPartnerToken(partnerToken);

                request = new HttpEntity<>(dataRs, headers);

                paymentLog.setCallPartnerAt(new Date());

                response = restTemplate.postForEntity(callbackUrl, request, String.class);
                paymentLog.setCallPartnerStatus(1);
                log.info("Success paymentLog: {}, miniApp: {}, partner: {}, request: {}, Response: {}", paymentLog, miniApp, partner, request, response);
            } catch (Exception e) {
                log.error("Error when calling callback URL partnerTx: {}, lumitelTx: {}, paymentLog: {}, miniapp: {}, partner: {}, request: {}, Response: {}|{}", partnerTx, lumitelTx, paymentLog, miniApp, partner, request, response, e.getMessage(), e);
                paymentLog.setCallPartnerStatus(-1);
            }
            paymentLogService.updateCallApiPartnerStatus(paymentLog);
        } catch (Exception e) {
            log.error("ERROR paymentLog|{}|partner|{}|{}", paymentLog, partner, e.getMessage(), e);
        }
    }

    private String getPartnerTokenPaymentResultJsonData(PaymentLog paymentLog, Partner partner) throws Exception {
        JsonObject jsonData = new JsonObject();

        jsonData.addProperty("transaction", paymentLog.getPartnerTransaction());
        jsonData.addProperty("type", paymentLog.getPaymentType());
        jsonData.addProperty("saUser", paymentLog.getUserPhone());
        jsonData.addProperty("package", paymentLog.getPackageCode());
        jsonData.addProperty("appId", paymentLog.getMiniAppId());
        jsonData.addProperty("amount", paymentLog.getAmount());
        jsonData.addProperty("status", paymentLog.getPaymentStatus());
        jsonData.addProperty("time", System.currentTimeMillis() - paymentLog.getStartTime());
        jsonData.addProperty("detail", paymentLog.getErrorCode());

        log.info("paymentLog|{}|partner|{}|jsonData|{}", paymentLog, partner, jsonData);
        return RSAEncryptUtil.encryptAES(jsonData.toString(), partner.getToken());
    }
}
