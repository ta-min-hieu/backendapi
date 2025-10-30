package com.ringme.superapp.api.service.merchant;

import com.google.api.client.util.Base64;
import com.google.gson.Gson;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import org.apache.directory.api.util.Hex;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

@Service
public class MerchantService {
    private static final Logger logger = LogManager.getLogger(MerchantService.class);

    public static Integer ACTION_TYPE_MONEY = 1;
    public static Integer ACTION_TYPE_DATA = 2;

    @Autowired
    private Configuration4Kakoak configTimor;
    private String BAUTH_USER_NAME = "game-vqmm-client";
    private String BAUTH_PASSWORD = "game-vqmm-secret";
    private String USER_NAME = "game_vqmm";
    private String PASSWORD = "b0d7d736a39f0321026432df3ef48424039119ec";
    private String GRANT_TYPE = "password";

    private String accessToken;
    @Autowired
    private RestTemplate restTemplate;

    public boolean payTopup(int actionType, String msisdn, String amount) {
        try {
            refreshToken();

            TopUpRequest topupRequest = TopUpRequest.builder()
                    .actionType(actionType)
                    .msisdn(msisdn)
                    .amount(amount)
                    .build();
            String json = new Gson().toJson(topupRequest);
            String signature = GetHmac(json, PASSWORD);

            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.setContentType(MediaType.APPLICATION_JSON);
            requestHeaders.set("Authorization", "Bearer " + accessToken);
            requestHeaders.set("Signature", signature);

            logger.info("payTopup Request: {}, {}", json, signature);
            HttpEntity<TopUpRequest> requestEntity = new HttpEntity<>(topupRequest, requestHeaders);
            // MERCHANT_API_PAY_TOPUP to MOSAN_API_TOPUP
            logger.info("payTopup URI: " + configTimor.get_MERCHANT_URL_PAY_TOPUP());
            ResponseEntity<String> resEnt = restTemplate.exchange(configTimor.get_MERCHANT_URL_PAY_TOPUP(), HttpMethod.POST, requestEntity, String.class);
            logger.info("");
            if (resEnt.getStatusCode() == HttpStatus.OK) {

                String response = resEnt.getBody();
                logger.info("payTopup Response: {}", response);
                TopUpResponse retMap = new ObjectMapper().readValue(response, TopUpResponse.class);
                logger.info("CDR: {}|{}|{}|{}|{}|{}|{}", msisdn, actionType, amount,
                        retMap.getResponseCode(), retMap.getMessage(), retMap.getErrorCode(), retMap.getTransId());
                return retMap.getResponseCode() != null
                        && (retMap.getResponseCode().intValue() == 200 || retMap.getResponseCode().intValue() == 201);

            } else {
                logger.info("payTopup Request: {}, httpCode={}", json, resEnt.getStatusCode());
            }
        } catch (Exception e) {
            logger.error("payTopup ERROR: " + msisdn + "|actionType|" + actionType + "|amount|" + amount + e.getMessage(), e);
        }
        return false;
    }

    public boolean payTopupData(int validDay, String msisdn, String amount) {
        try {
            refreshToken();
            AddDataRequest addDataRequest = AddDataRequest.builder()
                    .phoneNumber(msisdn)
                    .numDay(validDay)
                    .numData(amount)
                    .build();
            String json = new Gson().toJson(addDataRequest);
            String signature = GetHmac(json, PASSWORD);

            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.setContentType(MediaType.APPLICATION_JSON);
            requestHeaders.set("Authorization", "Bearer " + accessToken);
            requestHeaders.set("Signature", signature);

            logger.info("payTopupData Request: {}, {}", json, signature);
            HttpEntity<AddDataRequest> requestEntity = new HttpEntity<>(addDataRequest, requestHeaders);
            // MERCHANT_API_PAY_TOPUP to MOSAN_API_TOPUP
            logger.info("payTopupData URI: " + configTimor.get_VAS_API_ADD_DATA());
            ResponseEntity<String> resEnt = restTemplate.exchange(configTimor.get_VAS_API_ADD_DATA(), HttpMethod.POST, requestEntity, String.class);
            logger.info("payTopupData|Response|" + resEnt.getBody());
//            logger.info("");
            if (resEnt.getStatusCode() == HttpStatus.OK) {

                String response = resEnt.getBody();
                logger.info("payTopupData Response: {}", response);
                TopUpResponse retMap = new ObjectMapper().readValue(response, TopUpResponse.class);
                logger.info("CDR: {}|{}|{}|{}|{}|{}|{}", msisdn, validDay, amount,
                        retMap.getResponseCode(), retMap.getMessage(), retMap.getErrorCode(), retMap.getTransId());
                return retMap.getResponseCode() != null
                        && (retMap.getResponseCode().intValue() == 200 || retMap.getResponseCode().intValue() == 201);

            } else {
                logger.info("payTopupData Request: {}, httpCode={}", json, resEnt.getStatusCode());
            }
        } catch (Exception e) {
            logger.error("payTopupData ERROR: " + msisdn + "|amount|" + amount + "|Valid day|" + validDay + e.getMessage(), e);
        }
        return false;
    }

    public void refreshToken() {
        Map ret = getToken();
        accessToken = (String) ret.get("access_token");
    }

    private Map<String, Object> getToken() {
        HttpHeaders headers = createHeaders(BAUTH_USER_NAME, BAUTH_PASSWORD);
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Connection", "close");

        MultiValueMap<String, String> requestBody = new LinkedMultiValueMap<>();
        requestBody.add("username", USER_NAME);
        requestBody.add("password", PASSWORD);
        requestBody.add("grant_type", GRANT_TYPE);

        HttpEntity formEntity = new HttpEntity<>(requestBody, headers);
        // update MERCHANT_API_TOKEN to MOSAN_API_GET_TOKEN
        logger.info("payTopup URI: " + configTimor.get_MERCHANT_URL_TOKEN());
        ResponseEntity<Map> ret = restTemplate.exchange(configTimor.get_MERCHANT_URL_TOKEN(), HttpMethod.POST, formEntity, Map.class);
        Map<String, Object> map = ret.getBody();
        logger.info("getToken: {}", new Gson().toJson(map));
        return map;
    }

    private HttpHeaders createHeaders(final String username, final String password) {
        return new HttpHeaders() {{
            String auth = username + ":" + password;
            byte[] encodedAuth = Base64.encodeBase64(
                    auth.getBytes(StandardCharsets.US_ASCII));
            String authHeader = "Basic " + new String(encodedAuth);
            set("Authorization", authHeader);
        }};
    }

    private String GetHmac(String content, String key) {
        try {
            byte[] data = content.getBytes(StandardCharsets.UTF_8);
            Mac mac = Mac.getInstance("HMACSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HMACSHA512"));
            char[] signature = Hex.encodeHex(mac.doFinal(data));
            return bytesToHex(mac.doFinal(data));
        } catch (NoSuchAlgorithmException | InvalidKeyException | IllegalStateException exception) {
            exception.getMessage();
        }
        return null;
    }

    private String bytesToHex(byte[] bytes) {
        final char[] hexArray = "0123456789ABCDEF".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }

}
