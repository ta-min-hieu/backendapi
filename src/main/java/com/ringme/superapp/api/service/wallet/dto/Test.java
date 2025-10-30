package com.ringme.superapp.api.service.wallet.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.util.Base64;
import com.google.gson.Gson;
import org.apache.commons.codec.binary.Hex;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

public class Test {
    private static Logger logger = LogManager.getLogger(Test.class);

    private static final String sKey = "b0d7d736a39f0321026432df3ef48424039119ec";

    public static void main(String[] args) {

        //String json = "{\"fromMsisdn\":\"67076089332\",\"fromRoleId\":4,\"toMsisdn\":\"67075231101\",\"toRoleId\":4,\"content\":\"alo\",\"pin\":120996,\"otp\":\"616020\",\"amount\":100}";
        System.out.println("-----------payment----------------------------");

//        PaymentRequest pr = PaymentRequest.builder()
//                .fromMsisdn("67076089332")
//                .fromRoleId("4")
//                .toMsisdn("67075231101")
//                .toRoleId("4")
//                .content("test")
//                .otp("616020")
//                .pin("120996")
//                .amount("1000")
//                .build();
//
//
//        String json = new Gson().toJson(pr);
//        System.out.println(json);
//        String authCode = GetHmac(json, sKey);
//        System.out.println("Sign:" + authCode);
//        System.out.println("---------------------------------------");
//
//
//
//        System.out.println("-----------topup----------------------------");
//
//        PaymentTopUp pt = PaymentTopUp.builder()
//                .msisdn("67076089332")
//                .amount("1000")
//                .roleId("4")
//                .otp("211040")
//                .pin("120996")
//                .build();
//
//        String json1 = new Gson().toJson(pt);
//        System.out.println(json1);
//        String authCode1 = GetHmac(json1 , sKey);
//        System.out.println("Sign:" + authCode1);
//        System.out.println("---------------------------------------");
//
//        System.out.println("-----------history----------------------------");
//
//        RequestHistory rh = RequestHistory.builder()
//                .msisdn("67076089332")
//                .roleId("1")
//                .fromDate("2021-10-20 10:50")
//                .toDate("2021-10-23 10:50")
//                .page("1")
//                .status("-1")
//                .pageSize("")
//                .build();
//
//        String json2 = new Gson().toJson(rh);
//        System.out.println(json2);
//        String authCode2 = GetHmac(json2 , sKey);
//        System.out.println("Sign:" + authCode2);
//        System.out.println("---------------------------------------");
//        System.out.println("---------------------------------------");
//
//        System.out.println("-----------account info----------------------------");
//
//        RequestAccountInfo rai = RequestAccountInfo
//                .builder()
//                .msisdn("75269411")
//                .roleId("4")
//                .build();
//
//
//        String json3 = new Gson().toJson(rai);
//        System.out.println(json3);
//        String authCode3 = GetHmac(json3 , sKey);
//        System.out.println("Sign:" + authCode3);
//        System.out.println("---------------------------------------");
        SendOTP sendOTP = SendOTP.builder()
                .msisdn("67075966342")
                .roleId("4")
                .build();
        String json = new Gson().toJson(sendOTP);
        String key = GetHmac(json,"b0d7d736a39f0321026432df3ef48424039119ec");
        System.out.println("MACCC|"+key);

    }

    public static String GetHmac(String content, String key) {
        try {
            byte[] data = content.getBytes("UTF8");
            Mac mac = Mac.getInstance("HMACSHA512");
            mac.init(new SecretKeySpec(key.getBytes("UTF8"), "HMACSHA512"));
            char[] signature = Hex.encodeHex(mac.doFinal(data));
            return bytesToHex(mac.doFinal(data));
        } catch (UnsupportedEncodingException | NoSuchAlgorithmException | InvalidKeyException | IllegalStateException exception) {
            exception.getMessage();
        }
        return null;
    }

    public static String bytesToHex(byte[] bytes) {
        final char[] hexArray = "0123456789ABCDEF".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }


    private Map<String, Object> getToken2() {
        RestTemplate restTemplate2 = new RestTemplate();
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setObjectMapper(new ObjectMapper());
        restTemplate2.getMessageConverters().add(converter);
        restTemplate2.getMessageConverters().add(new StringHttpMessageConverter());

        HttpHeaders headers = createHeaders("kakoak-client", "kakoak-secret");
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Connection", "close");

        MultiValueMap<String, String> requestBody = new LinkedMultiValueMap<>();
        requestBody.add("username", "kakoak");
        requestBody.add("password", "b0d7d736a39f0321026432df3ef48424039119ec");
        requestBody.add("grant_type", "password");

        HttpEntity formEntity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> ret = restTemplate2.exchange("http://192.168.1.88:8263/merchant/oauth/token", HttpMethod.POST, formEntity, Map.class);
        Map<String, Object> map = ret.getBody();
        logger.info("getToken: {}", new Gson().toJson(map));
        return map;


    }

    public static HttpHeaders createHeaders(final String username, final String password) {
        return new HttpHeaders() {{
            String auth = username + ":" + password;
            byte[] encodedAuth = Base64.encodeBase64(
                    auth.getBytes(StandardCharsets.US_ASCII));
            String authHeader = "Basic " + new String(encodedAuth);
            set("Authorization", authHeader);
        }};
    }

}
