package com.ringme.superapp.web.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MiniAppRewardHistory;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.payment.PaymentLogDao;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.lumicash.Request;
import com.ringme.superapp.api.dto.lumicash.Response;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.validator.PaymentValidator;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.xml.bind.DatatypeConverter;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import static com.ringme.superapp.api.common.Helper.convertDouble2BigDecimal2f;

@Service
@Log4j2
public class LumicashPaymentGatewayServiceImpl implements LumicashPaymentGatewayService {
    @Autowired
    RestTemplate restTemplate;
    @Autowired
    Configuration4Burundi config;
    @Autowired
    MiniAppService miniAppService;
    @Autowired
    PaymentLogDao paymentLogDao;
    @Autowired
    PaymentValidator validator;
    @Autowired
    Gson gson;

    @Override
    public ResponseDto handlePayOnBehalfOfPartner(MiniappRewardDto reward) {
        Partner partner = null;
        MiniApp miniApp = null;
        MiniAppRewardHistory miniAppRewardHistory = null;

        try {
            int partnerId = reward.getPartnerId();
            int appId = reward.getAppId();
            String transactionId = reward.getTransactionId();

            partner = miniAppService.getPartnerById(partnerId);
            miniApp = miniAppService.getMiniAppById(appId);
            miniAppRewardHistory = paymentLogDao.getMiniappRewardHistoryByPartnerTx(partnerId, transactionId);

            if (!validator.validatePartnerIsActive(partner)) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("Partner is not active reward|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("502", "Partner is not active");
            }

            if (!validator.validateMiniAppIsApprove(miniApp)) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("Partner is not active reward|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("507", "Miniapp is inactive");
            }

            if (!validator.validateMiniAppIsRewarded(miniApp)) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("MiniApp is not rewarded|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("512", "MiniApp is not rewarded");
            }

            if (!validator.validateMiniappPrepaidAmount(miniApp, reward)) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("Partner is not active reward|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("510", "Insufficient prepaid amount");
            }

            if (miniAppRewardHistory != null) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("Transaction id already exists reward|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("511", "Transaction id already exists");
            }

            if (!miniAppService.validatePartnerSignature(reward.getDesMobile(), partner, String.valueOf(appId), transactionId, "", "", reward.getTransAmount(), reward.getTimestamp(), reward.getSignature())) {
                paymentLogDao.save(new MiniAppRewardHistory(reward));
                log.error("Signature invalid reward|{}|partner|{}|miniapp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return ResponseDto.builder().code("401").message("Signature invalid").build();
            }

            Request request = new Request(reward, miniApp);
            Response response = payOnBehalfOfPartner(request, miniApp.getWalletUser(), miniApp.getWalletPass(), miniApp.getWalletMackey());

            if(response != null && response.getResponseCode().equals("01")) {
                paymentLogDao.save(new MiniAppRewardHistory(reward, request, response));
                miniAppService.deductAmountByAppId(reward.getTransactionId(), reward.getAppId(), reward.getTransAmountDouble());
                log.info("SUCCESS reward|{}|partner{}|miniApp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("200", "Success", response);
            } else {
                paymentLogDao.save(new MiniAppRewardHistory(reward, request, response));
                log.error("FAIL reward|{}|partner{}|miniApp|{}|miniAppRewardHistory|{}", reward, partner, miniApp, miniAppRewardHistory);
                return new ResponseDto("400", "Failed", response);
            }

        } catch (Exception e) {
            log.error("reward|{}|partner{}|miniApp|{}|miniAppRewardHistory|{}|ERROR|{}", reward, partner, miniApp, miniAppRewardHistory, e.getMessage(), e);
        }
        return new ResponseDto("500", "System error");
    }

    @Override
    public Response payOnBehalfOfPartner(Request request, String walletUser, String walletPassword, String wallerMacKey) {
        long start = System.currentTimeMillis();
        HttpEntity<Request> requestEntity = null;
        ResponseEntity<String> response = null;

        try {
            request.setRequestDate(Helper.getLumicashTimestamp("yyyyMMddHHmmssSSS"));
            request.setRequestId(request.getPartnerCode() + Helper.getLumicashTimestamp("yyMMddHHmmssSSS"));
            request.setSignature(handleSignature(wallerMacKey, request));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBasicAuth(walletUser, walletPassword);

            requestEntity = new HttpEntity<>(request, headers);

            response = restTemplate.postForEntity(config.getLumicashUrlLinkPayonbehalf(), requestEntity, String.class);

            log.info("SUCCESS request|{}|requestEntity|{}|Response|{}", request, requestEntity, response);

            if(response.getBody() == null)
                return null;

            return gson.fromJson(response.getBody(), Response.class);
        } catch (Exception e) {
            log.error("Exe: {} |request|{}|requestEntity|{}|Response|{}| Exception: {}", System.currentTimeMillis() - start, request, requestEntity, response, e.getMessage(), e);
        }
        return null;
    }

    private String handleSignature(String key, Request request) {
        String rawText = getRawText(request);
        log.info("rawText|" + rawText);
        String inforRequest = key + rawText;
        log.info("inforRequest|" + inforRequest);

        MessageDigest md = null;
        try {
            md = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        md.update(inforRequest.getBytes());
        byte[] digest = md.digest();
        String myHash = DatatypeConverter.printHexBinary(digest).toLowerCase();
        log.info("myHash|" + myHash);
        return myHash;
    }

    public String getRawText(Request request) {
        String amount = String.valueOf(convertDouble2BigDecimal2f(request.getTransAmount()));
        return request.getRequestDate() + amount + request.getPartnerCode() + request.getDesMobile() + request.getRequestId();
    }
}
