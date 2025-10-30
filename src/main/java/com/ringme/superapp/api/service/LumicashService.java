package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mysql.LumicashDao;
import com.ringme.superapp.api.dao.mysql.entity.LumicashConfig;
import com.ringme.superapp.api.dao.mysql.entity.LumicashUser;
import com.ringme.superapp.api.utils.ErrorExeption;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.ReengUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.client.support.BasicAuthenticationInterceptor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Log4j2
public class LumicashService {
    @Autowired
    Configuration4Burundi configuration4Burundi;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private LumicashDao lumicashDao;
    @Autowired
    private LumitelSelfCareService lumitelSelfCareService;
    @Autowired
    private LumitelSelfcareCallAPI lumitelSelfcareCallAPI;
    @Autowired
    private ErrorUtils errorUtils;
    // Deprecated: https://stackoverflow.com/questions/6840803/why-is-javas-simpledateformat-not-thread-safe
    // Recommend: https://www.joda.org/joda-time/userguide.html
    //private final SimpleDateFormat sdf = new SimpleDateFormat("yyMMddHHmmssSSS");
    private List<LumicashConfig> listConfig;
    @Autowired
    private LogKpiService logKpiService;

    public RestTemplate restTemplateWithTimeout() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(30_000);  // 10 giây cho kết nối
        factory.setReadTimeout(30_000);     // 10 giây cho phản hồi

        return new RestTemplate(factory);
    }

    @PostConstruct
    public void init() {
        loadConfig();
    }

    public void loadConfig() {
        listConfig = lumicashDao.getLumicashConfig();
        log.info("Lumicash Config|" + new Gson().toJson(listConfig));
    }

    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");

    public JsonObject getOtp(String msisdn) {
        JsonObject response_result = new JsonObject();
        try {
            long timestamp = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate = restTemplateWithTimeout();
            restTemplate.getInterceptors().add(new BasicAuthenticationInterceptor(configuration4Burundi.getLumicash_user(), configuration4Burundi.getLumicash_pass()));

            // json body
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("Partner", configuration4Burundi.getLumicash_partner());
            jsonObject.addProperty("Mobile", ReengUtils.formatPhonenumber(msisdn));
            //
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("msisdn: " + msisdn + ", request: " + entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_get_otp(), entity, String.class);
            log.info("msisdn: " + msisdn + ", response: " + response);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            String message = errorUtils.getErrorDesc("C", "500_W", "en");
            log.info("msisdn: " + msisdn + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseCode", "500");
            response_result.addProperty("ResponseMessage", message);
            return response_result;
        } catch (ResourceAccessException e) {
            String message = errorUtils.getErrorDesc("C", "504_W", "en");
            log.info("msisdn: " + msisdn + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseCode", "504");
            response_result.addProperty("ResponseMessage", message);
            log.error("getOtp|Msisdn|" + msisdn + "|Timeout");
            return response_result;
        } catch (Exception e) {
            String message = errorUtils.getErrorDesc("R", 999, "en");
            log.info("msisdn: " + msisdn + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseCode", "999");
            response_result.addProperty("ResponseMessage", message);
        }
        return null;
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn != null) {
            if (msisdn.startsWith("257")) {
            } else if (msisdn.startsWith("+")) {
                msisdn = msisdn.replace("+", "");
            } else if (msisdn.length() < 11) {
                msisdn = "257" + msisdn;
            }
            return msisdn;
        }
        return msisdn;
    }

    public JsonObject linkAccount(String msisdn, String otp, int type, String lang) {
        JsonObject response_result = new JsonObject();
        try {
            long timestamp = System.currentTimeMillis();
            LocalDateTime ldt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
            String strCurrentTime = ldt.format(fmt);
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String idNumber = getIdNumber(msisdn, lang);
            if (idNumber == null) {
                return null;
            }
            String token = jwtGenerate(msisdn, idNumber, otp, msisdn, timestamp);
            headers.set("Authorization", "Bearer " + token);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("requestId", configuration4Burundi.getLumicash_partner_ppp() + strCurrentTime);
            jsonObject.addProperty("partnerCode", configuration4Burundi.getLumicash_partner());
            if (type == 1) {
                jsonObject.addProperty("requestType", configuration4Burundi.getLumicash_request_type());
                jsonObject.addProperty("serviceCode", configuration4Burundi.getLumicash_service_code_link());
            } else {
                jsonObject.addProperty("requestType", "2");
                jsonObject.addProperty("serviceCode", "DELINK_ACCOUNT");
            }
            jsonObject.addProperty("userName", msisdn);
            jsonObject.addProperty("expiredDate", convertToJsonDateFormat(new Date()));
            jsonObject.addProperty("phoneNumber", msisdn);
            //
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("msisdn: " + msisdn + ", otp: " + ", request: " + entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_link_account(), entity, String.class);
            log.info("msisdn:" + msisdn + ", otp: " + ", response: " + response);

            // save info
            JsonObject result = new Gson().fromJson(response.getBody(), JsonObject.class);
            String responseCode = result.get("ResponseCode").getAsString();
            LumicashUser lumicashUser = new LumicashUser();
            lumicashUser.setMsisdn(msisdn);
            if (responseCode.equals("01")) {
                if (type == 1) {
                    String token_ = result.get("Token").getAsString();
                    Claims claims = jwtDecode(token_);
                    log.info("msisdn: " + msisdn + ", otp: " + "claim: " + claims);
                    if (claims != null) {
                        String secretKey = (String) claims.get("token");
                        String iat = claims.get("iat").toString();
                        String exp = claims.get("exp").toString();
                        String username = claims.get("accountName").toString();
                        lumicashUser.setUsername(username);
                        lumicashUser.setToken(secretKey);
                        lumicashUser.setExp(exp);
                        lumicashUser.setIat(iat);
                        lumicashUser.setIdNumber(idNumber);
                        lumicashUser.setActived(1);
                        updateLumicashUser(lumicashUser);
                        lumicashDao.getLumicashUserRemoveCache(msisdn);
                    }
                } else {
                    lumicashUser.setActived(0);
                    updateLumicashUser(lumicashUser);
                    lumicashDao.getLumicashUserRemoveCache(msisdn);
                }
            }

            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            String message = errorUtils.getErrorDesc("C", "500_W", lang);
            log.error("msisdn:" + msisdn + ", otp: " + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseMessage", message);
            return response_result;
        } catch (ResourceAccessException e) {
            String message = errorUtils.getErrorDesc("C", "504_W", lang);
            log.error("msisdn:" + msisdn + ", otp: " + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseCode", "504");
            response_result.addProperty("ResponseMessage", message);
            return response_result;
        } catch (Exception e) {
            String message = errorUtils.getErrorDesc("R", 999, lang);
            log.error("msisdn:" + msisdn + ", otp: " + ", exception: " + message, e);
            response_result = new JsonObject();
            response_result.addProperty("ResponseCode", "999");
            response_result.addProperty("ResponseMessage", message);
            return response_result;
        }
    }

    public String getIdNumber(String msisdn, String lang) {
        try {
            String result = lumitelSelfcareCallAPI.getSubInfo(msisdn, lang);
            JsonObject subInfo = JsonParser.parseString(result).getAsJsonObject();
            if (subInfo != null) {
                JsonObject data = subInfo.get("data").getAsJsonObject();
                String idNo = data.get("idNo").getAsString();
                log.info("getIdNumber|Msisdn|" + msisdn + "|IdNo|" + idNo);
                return idNo;
            }
        } catch (Exception e) {
            log.error("getIdNumber|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
//        catch (ErrorExeption e) {
//            log.error("getIdNumber|Msisdn|" + msisdn + "|Exception|" + e.getSuccess() + "|" + e.getErrorCode() + "|" + e.getMessage());
//        }
        return null;
    }

    public JsonObject getAccount(String msisdn, String lang) {
        JsonObject result = new JsonObject();
        try {
            long timestamp = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate = restTemplateWithTimeout();
            restTemplate.getInterceptors().add(new BasicAuthenticationInterceptor(configuration4Burundi.getLumicash_user(), configuration4Burundi.getLumicash_pass()));
            // json body
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("toAccPhone", ReengUtils.formatPhonenumber(msisdn));
            //
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("msisdn" + msisdn + ", request: " + entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_get_account(), entity, String.class);
            long proc = System.currentTimeMillis() - timestamp;
            log.info("msisdn" + msisdn + ", response: " + response + ", ExecuteTime: " + proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", lang));
            log.error("msisdn" + msisdn + "|Internal error", e);
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", lang));
            log.error("msisdn" + msisdn + "|Timeout", e);
            return result;
        } catch (Exception e) {
            log.error("msisdn" + msisdn + "|Exception|" + e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", 999, lang));
            return result;
        }
    }

    public JsonObject getBalance(String msisdn) {
        JsonObject result = new JsonObject();
        try {
            long timestamp = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            restTemplate = restTemplateWithTimeout();
            restTemplate.getInterceptors().add(new BasicAuthenticationInterceptor(configuration4Burundi.getLumicash_user(), configuration4Burundi.getLumicash_pass()));
            headers.setContentType(MediaType.APPLICATION_JSON);

            // json body
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("Mobile", ReengUtils.formatPhonenumber(msisdn));

            String signature = ReengUtils.encryptMD5(configuration4Burundi.getLumicash_key() + msisdn);
            jsonObject.addProperty("Signature", signature);
            jsonObject.addProperty("RequestType", "1");
            //
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("getBalance|Msisdn|" + msisdn + "|Request|" + entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_check_balance(), entity, String.class);
            log.info("getBalance|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - timestamp;
            log.info("getBalance|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", "Wallet Service is internal error, please try again later.");
            log.error("getBalance|Msisdn|" + msisdn + "|Internal error");
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", "Wallet Service is timeout, please try again later.");
            log.error("getBalance|Msisdn|" + msisdn + "|Timeout");
            return result;
        } catch (Exception e) {
            log.error("getBalance|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getMiniStatement(String msisdn) {
        JsonObject result = new JsonObject();
        try {
            long timestamp = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            restTemplate = restTemplateWithTimeout();
            restTemplate.getInterceptors().add(new BasicAuthenticationInterceptor(configuration4Burundi.getLumicash_user(), configuration4Burundi.getLumicash_pass()));
            headers.setContentType(MediaType.APPLICATION_JSON);
            //
            HttpEntity<String> entity = new HttpEntity<String>(headers);
            log.info("getMiniStatement|Msisdn|" + msisdn + "|Request|" + entity);
            String url = configuration4Burundi.getLumicash_url_check_ministatement() + "/" + msisdn;
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getMiniStatement|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - timestamp;
            log.info("getMiniStatement|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", "en"));
            log.error("getMiniStatement|Msisdn|" + msisdn + "|Internal error");
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", "en"));
            log.error("getMiniStatement|Msisdn|" + msisdn + "|Timeout");
            return result;
        } catch (Exception e) {
            log.error("getMiniStatement|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", 999, "en"));
            return result;
        }
    }

    private String jwtGenerate(String msisdn, String idNumber, String otp, String username, long nowInMillis) {
        try {
            Date now = new Date(nowInMillis);
            log.info("jwtGenerate|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|Otp|" + otp + "|Username|" + username + "|Time|" + now);
            Integer timeToLive = 100 * 60 * 60; // 6 phút = 360000 mili giây
            String user = configuration4Burundi.getLumicash_user();
            String key = configuration4Burundi.getLumicash_key();
            String keyString = ReengUtils.encryptMD5(user + key);

            byte[] secret = Base64.getEncoder().encode(keyString.getBytes());

            String jwt = Jwts.builder()
                    .setHeaderParam("alg", "").setHeaderParam("typ", "JWT")
                    .setSubject("AccountInfor")
                    .claim("phoneNumber", msisdn)
                    .claim("idNumber", idNumber)
                    .claim("otpCode", otp)  //OTP trên hệ thống test mặc định 123456
                    .claim("userName", username)
                    .setIssuedAt(now)
                    .setExpiration(new Date(nowInMillis + timeToLive))
                    .signWith(Keys.hmacShaKeyFor(secret))
                    .compact();
            return jwt;
        } catch (Exception e) {
            log.error("jwtGenerate|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|Otp|" + otp + "|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return "";
    }

    private String jwtGenerate(String msisdn, String idNumber, String otp, String username, long nowInMillis, String keyString) {
        try {
            log.info("jwtGenerate|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|Otp|" + otp + "|Username|" + username + "|Time|" + nowInMillis + "|KeyString|" + keyString);
            Date now = new Date(nowInMillis);
            Integer timeToLive = 100 * 60 * 60; // 6 phút = 360000 mili giây

            byte[] secret = Base64.getEncoder().encode(keyString.getBytes());

            String jwt = Jwts.builder()
                    .setHeaderParam("alg", "").setHeaderParam("typ", "JWT")
                    .setSubject("AccountInfor")
                    .claim("phoneNumber", msisdn)
                    .claim("idNumber", idNumber)
                    .claim("otpCode", otp)  //OTP trên hệ thống test mặc định 123456
                    .claim("userName", username)
                    .setIssuedAt(now)
                    .setExpiration(new Date(nowInMillis + timeToLive))
                    .signWith(Keys.hmacShaKeyFor(secret))
                    .compact();
            return jwt;
        } catch (Exception e) {
            log.error("jwtGenerate|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|Otp|" + otp + "|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return "";
    }

    public static String checkNullPaymentRequestApi(String partnerCode, String serviceCode, String fromPhone, String requestId, String description, String date) {
        String createdDate = convertStrDateFromRequestToFormatyyyyMMddHHmmss(date);
        log.info("checkNullPaymentRequestApi|PartnerCode|" + partnerCode + "|ServiceCode|" + serviceCode + "|FromPhone|" + fromPhone + "|RequestId|" + requestId + "|Desc|" + description + "|Date|" + createdDate);
        return partnerCode + serviceCode + fromPhone + requestId + createdDate + description;
    }

    public static String convertStrDateFromRequestToFormatyyyyMMddHHmmss(String dateStr) {
        // Sử dụng regex để trích xuất timestamp và timezone offset từ chuỗi
        Pattern pattern = Pattern.compile("/Date\\((\\d+)([+-]\\d{4})\\)/");
        Matcher matcher = pattern.matcher(dateStr);

        if (matcher.find()) {
            String timestampStr = matcher.group(1);
            String timezoneOffset = matcher.group(2);

            long timestamp = Long.parseLong(timestampStr);
            Date date = new Date(timestamp);

            // Định dạng SimpleDateFormat theo yyyyMMddHHmmss
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
            // Đặt múi giờ dựa trên offset
            TimeZone timeZone = TimeZone.getTimeZone("GMT" + timezoneOffset);
            sdf.setTimeZone(timeZone);

            return sdf.format(date);
        } else {
            throw new IllegalArgumentException("Invalid date format");
        }
    }

    public Claims jwtDecode(String token) {
        String user = configuration4Burundi.getLumicash_user();
        String key = configuration4Burundi.getLumicash_key();
        String keyString = ReengUtils.encryptMD5(user + key);
        log.info("jwtDecode|User|" + user + "|Key|" + key + "|Token|");
        byte[] secret = Base64.getEncoder().encode(keyString.getBytes());
        Claims result = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(secret))
                .build()
                .parseClaimsJws(token)
                .getBody();
        return result;
    }

    public static void main(String[] args) {
        String mackey = "f445849e456fd1062fd2d67f0b1e3b8e";
        long timestamp = 1725952652728L;
        String createdDate = convertToJsonDateFormat(new Date(timestamp));
        String checkForm1 = checkNullPaymentRequestApi("SUPERAPP", "PAYMENT_1_STEP", "25768723954", "SAP_240910091349474", "reg_MI_D_1999_TAX", createdDate);
        String checkValidate1 = mackey + checkForm1;
        String signature = ReengUtils.encryptMD5(checkValidate1);
        System.out.println("------|" + signature);
    }

    public JsonObject paymentOneStep(String requestId, String fromMsisdn, String toMsisdn, String amount, String transType, String
            desc, String otp, String lang) {
        JsonObject result;
        long timestamp = System.currentTimeMillis();
        try {
            LocalDateTime ldt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
            String strCurrentTime = ldt.format(fmt);
            fromMsisdn = formatMsisdn(fromMsisdn);
            toMsisdn = formatMsisdn(toMsisdn);
            LumicashUser lumicashUser = lumicashDao.getLumicashUser(fromMsisdn);
            String partnerCode = configuration4Burundi.getLumicash_partner();
            String serviceCode = configuration4Burundi.getLumicash_service_code_pay_1_step();
            String createdDate = convertToJsonDateFormat(new Date(timestamp));
            if (lumicashUser == null) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("ResponseCode", "02");
                jsonObject.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "02_LA", lang));
                jsonObject.addProperty("TransDate", createdDate);
                jsonObject.addProperty("RequestId", requestId);
                jsonObject.addProperty("TransactionId", strCurrentTime);
                jsonObject.addProperty("TransFee", "0.0");
                jsonObject.addProperty("TransAmount", amount);
                jsonObject.addProperty("PaymentCode", "");
                return jsonObject;
            }
            log.info("paymentOneStep|FromMsisdn|" + fromMsisdn + "|ToMsisdn|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|START|" + timestamp);
            String checkForm1 = checkNullPaymentRequestApi(partnerCode, serviceCode, fromMsisdn, requestId, desc, createdDate);
            String macKey = configuration4Burundi.getLumicash_key();
            String checkValidate1 = macKey + checkForm1;
            String signature = ReengUtils.encryptMD5(checkValidate1);
            log.info("paymentOneStep|Md5_String|" + checkValidate1 + "|Signature|" + signature);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            log.info("paymentOneStep|Msisdn|" + fromMsisdn + "|LumicashUser|" + lumicashUser);
            String token = jwtGenerate(fromMsisdn, lumicashUser.getIdNumber(), otp, fromMsisdn, timestamp, lumicashUser.getToken());
            log.info("paymentOneStep|Token|" + token);
            headers.set("Authorization", "Bearer " + token);
            JsonObject request = new JsonObject();
            request.addProperty("RequestId", requestId);
            request.addProperty("PartnerCode", partnerCode);
            request.addProperty("ServiceCode", serviceCode);
            request.addProperty("FromPhoneNumber", fromMsisdn);
            request.addProperty("Amount", amount);
            request.addProperty("CreatedDate", createdDate);
            request.addProperty("Description", desc);
            request.addProperty("Signature", signature);
            request.addProperty("TransType", transType);
            if (transType.equals("1")) {
//                request.add("ToPhoneNumber", null);
            } else if (transType.equals("2")) {
                request.addProperty("ToPhoneNumber", toMsisdn);
            }
            HttpEntity<String> entity = new HttpEntity<String>(request.toString(), headers);
            log.info("paymentOneStep|FromMsisdn|" + fromMsisdn + "|ToMsisdn|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Request|" + entity);

            log.info("paymentOneStep| RequestId: " + requestId + "PartnerCode: " + partnerCode
                    + "ServiceCode: " + serviceCode + "FromPhoneNumber: " + fromMsisdn
                    + "Amount: " + amount + "CreatedDate: " + createdDate + "Description: " + createdDate
                    + "Description: " + desc + "Signature: " + signature + "TransType: " + transType);

            // Log cURL command
            String curlCommand = generateCurlCommand(configuration4Burundi.getLumicash_url_link_payment_1_step(), headers, request.toString());
            log.info("CURL: " + curlCommand);

            restTemplate = restTemplateWithTimeout();
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_link_payment_1_step(), entity, String.class);
            log.info("Response: " + response.getBody());
            log.info("paymentOneStep|FromMsisdn|" + fromMsisdn + "|ToMsisdn|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Response|" + response.getBody());
            long proc = System.currentTimeMillis() - timestamp;
            log.info("paymentOneStep|FromMsisdn|" + fromMsisdn + "|ToMsisdn|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|ExecuteTime|" + proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", lang));
            log.error("paymentOneStep|From Msisdn|" + fromMsisdn + "|To Msisdn|" + toMsisdn + "|Internal error");
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", lang));
            log.error("paymentOneStep|From Msisdn|" + fromMsisdn + "|To Msisdn|" + toMsisdn + "|Timeout");
            return result;
        } catch (Exception e) {
            log.error("paymentOneStep|From|" + fromMsisdn + "|To|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Desc|" + desc + "|Exception|" + e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", "999", lang));
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, timestamp, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - timestamp), "Lumicash_Payment_R999_" + message, requestId);
            return result;
        }
    }
    public JsonObject paymentOneStepV3(String logtx, String requestId, String fromMsisdn, String toMsisdn, String amount, String transType, String
            desc, String otp, String lang) {
        JsonObject result;
        long timestamp = System.currentTimeMillis();
        try {
            LocalDateTime ldt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
            String strCurrentTime = ldt.format(fmt);
            fromMsisdn = formatMsisdn(fromMsisdn);
            toMsisdn = formatMsisdn(toMsisdn);
            LumicashUser lumicashUser = lumicashDao.getLumicashUser(fromMsisdn);
            String partnerCode = configuration4Burundi.getLumicash_partner();
            String serviceCode = configuration4Burundi.getLumicash_service_code_pay_1_step();
            String createdDate = convertToJsonDateFormat(new Date(timestamp));
            if (lumicashUser == null) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("ResponseCode", "02");
                jsonObject.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "02_LA", lang));
                jsonObject.addProperty("TransDate", createdDate);
                jsonObject.addProperty("RequestId", requestId);
                jsonObject.addProperty("TransactionId", strCurrentTime);
                jsonObject.addProperty("TransFee", "0.0");
                jsonObject.addProperty("TransAmount", amount);
                jsonObject.addProperty("PaymentCode", "");
                return jsonObject;
            }
//            log.info("paymentOneStep|FromMsisdn|" + fromMsisdn + "|ToMsisdn|" + toMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|START|" + timestamp);
            String checkForm1 = checkNullPaymentRequestApi(partnerCode, serviceCode, fromMsisdn, requestId, desc, createdDate);
            String macKey = configuration4Burundi.getLumicash_key();
            String checkValidate1 = macKey + checkForm1;
            String signature = ReengUtils.encryptMD5(checkValidate1);
            log.info("tx: {}, md5_string: {} , Ssgnature: {}", logtx, checkValidate1, signature);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String token = jwtGenerate(fromMsisdn, lumicashUser.getIdNumber(), otp, fromMsisdn, timestamp, lumicashUser.getToken());
            log.info("tx: {}, LumicashUser: {}, Token: {}", logtx, lumicashUser, token);
            headers.set("Authorization", "Bearer " + token);
            JsonObject request = new JsonObject();
            request.addProperty("RequestId", requestId);
            request.addProperty("PartnerCode", partnerCode);
            request.addProperty("ServiceCode", serviceCode);
            request.addProperty("FromPhoneNumber", fromMsisdn);
            request.addProperty("Amount", amount);
            request.addProperty("CreatedDate", createdDate);
            request.addProperty("Description", desc);
            request.addProperty("Signature", signature);
            request.addProperty("TransType", transType);
            if (transType.equals("1")) {
//                request.add("ToPhoneNumber", null);
            } else if (transType.equals("2")) {
                request.addProperty("ToPhoneNumber", toMsisdn);
            }
            HttpEntity<String> entity = new HttpEntity<String>(request.toString(), headers);
            log.info("tx: {}, Request_Entity: {}", logtx, entity);

            // Log cURL command
            String curlCommand = generateCurlCommand(configuration4Burundi.getLumicash_url_link_payment_1_step(), headers, request.toString());
            log.info("tx: {}, CURL: {}", logtx, curlCommand);

            restTemplate = restTemplateWithTimeout();
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_link_payment_1_step(), entity, String.class);
            long proc = System.currentTimeMillis() - timestamp;
            log.info("tx: {}, Response: {}, ExecuteTime: {}", logtx, response, proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", lang));
            log.error("tx: {}, Internal error", logtx, e);
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", lang));
            log.error("tx: {}, Timeout error", logtx, e);
            return result;
        } catch (Exception e) {
            log.error("tx: {}, Error: {}", logtx, e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", "999", lang));
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, timestamp, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - timestamp), "Lumicash_Payment_R999_" + message, requestId);
            return result;
        }
    }
    public JsonObject refundPaymentOneStep(String fromMsisdn, String amount, String transType, String
            desc, String otp, int actionType, String paymentCode, String transactionId, String lang, String transactionId_bccs) {
        JsonObject result = new JsonObject();
        long timestamp = System.currentTimeMillis();
        try {
            LocalDateTime ldt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
            String strCurrentTime = ldt.format(fmt);
            log.info("refundPaymentOneStep|FromMsisdn|" + fromMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|START");
            String requestId = configuration4Burundi.getLumicash_partner_ppp() + "_" + strCurrentTime;
            String partnerCode = configuration4Burundi.getLumicash_partner();
            String serviceCode = configuration4Burundi.getLumicash_service_code_pay_1_step();
            String createdDate = convertToJsonDateFormat(new Date(timestamp));
            String checkForm1 = checkNullPaymentApproveApi(partnerCode, serviceCode, requestId, paymentCode, desc, createdDate);
            String macKey = configuration4Burundi.getLumicash_key();
            String checkValidate1 = macKey + checkForm1;
            String signature = ReengUtils.encryptMD5(checkValidate1);
            log.info("refundPaymentOneStep|Md5_String|" + checkValidate1 + "|Signature|" + signature);
            fromMsisdn = formatMsisdn(fromMsisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            LumicashUser lumicashUser = lumicashDao.getLumicashUser(fromMsisdn);
            String token = jwtGenerate(fromMsisdn, lumicashUser.getIdNumber(), otp, fromMsisdn, timestamp, lumicashUser.getToken());
            log.info("refundPaymentOneStep|Token|" + token);
            headers.set("Authorization", "Bearer " + token);
            JsonObject request = new JsonObject();
            request.addProperty("RequestId", requestId);
            request.addProperty("PartnerCode", partnerCode);
            request.addProperty("ServiceCode", serviceCode);
            request.addProperty("PaymentCode", paymentCode);
            request.addProperty("FromPhoneNumber", fromMsisdn);
            request.addProperty("ActionType", actionType);
            request.addProperty("TransactionId", transactionId);
            request.addProperty("CreatedDate", createdDate);
            request.addProperty("Description", desc);
            request.addProperty("Signature", signature);
            request.addProperty("TransType", transType);

            HttpEntity<String> entity = new HttpEntity<String>(request.toString(), headers);
            log.info("refundPaymentOneStep|FromMsisdn|" + fromMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Request|" + entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_link_refund_payment_1_step(), entity, String.class);
            log.info("refundPaymentOneStep|FromMsisdn|" + fromMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Response|" + response.getBody());
            long proc = System.currentTimeMillis() - timestamp;
            log.info("refundPaymentOneStep|FromMsisdn|" + fromMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|ExecuteTime|" + proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", lang));
            log.error("refundPaymentOneStep|From Msisdn|" + fromMsisdn + "|Amount|" + amount + "|Internal error");
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", lang));
            log.error("refundPaymentOneStep|From Msisdn|" + fromMsisdn + "|Amount|" + amount + "|Timeout");
            return result;
        } catch (Exception e) {
            log.error("refundPaymentOneStep|From|" + fromMsisdn + "|Amount|" + amount + "|TransType|" + transType + "|Desc|" + desc + "|Exception|" + e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", "999_W", lang));
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, timestamp, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - timestamp), "REFUND_R999_" + message, transactionId_bccs);
            return result;
        }
    }
    public JsonObject refundPaymentOneStepV3(String logtx, String fromMsisdn, String amount, String transType, String
            desc, String otp, int actionType, String paymentCode, String transactionId, String lang, String transactionId_bccs) {
        JsonObject result = new JsonObject();
        long timestamp = System.currentTimeMillis();
        try {
            LocalDateTime ldt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
            String strCurrentTime = ldt.format(fmt);
            String requestId = configuration4Burundi.getLumicash_partner_ppp() + "_" + strCurrentTime;
            String partnerCode = configuration4Burundi.getLumicash_partner();
            String serviceCode = configuration4Burundi.getLumicash_service_code_pay_1_step();
            String createdDate = convertToJsonDateFormat(new Date(timestamp));
            String checkForm1 = checkNullPaymentApproveApi(partnerCode, serviceCode, requestId, paymentCode, desc, createdDate);
            String macKey = configuration4Burundi.getLumicash_key();
            String checkValidate1 = macKey + checkForm1;
            String signature = ReengUtils.encryptMD5(checkValidate1);
            fromMsisdn = formatMsisdn(fromMsisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            LumicashUser lumicashUser = lumicashDao.getLumicashUser(fromMsisdn);
            String token = jwtGenerate(fromMsisdn, lumicashUser.getIdNumber(), otp, fromMsisdn, timestamp, lumicashUser.getToken());
            //log.info("tx: {}, md5_str: {}, signature: {}, token: {}", logtx, checkValidate1, signature, token);
            headers.set("Authorization", "Bearer " + token);
            JsonObject request = new JsonObject();
            request.addProperty("RequestId", requestId);
            request.addProperty("PartnerCode", partnerCode);
            request.addProperty("ServiceCode", serviceCode);
            request.addProperty("PaymentCode", paymentCode);
            request.addProperty("FromPhoneNumber", fromMsisdn);
            request.addProperty("ActionType", actionType);
            request.addProperty("TransactionId", transactionId);
            request.addProperty("CreatedDate", createdDate);
            request.addProperty("Description", desc);
            request.addProperty("Signature", signature);
            request.addProperty("TransType", transType);

            HttpEntity<String> entity = new HttpEntity<String>(request.toString(), headers);
            log.info("tx: {}, Request_Entity: {}", logtx, entity);
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getLumicash_url_link_refund_payment_1_step(), entity, String.class);
            long proc = System.currentTimeMillis() - timestamp;
            log.info("tx: {}, Response: {}, ExecuteTime: {}", logtx, response, proc);
            return new Gson().fromJson(response.getBody(), JsonObject.class);
        } catch (HttpServerErrorException.InternalServerError e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "500");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "500_W", lang));
            log.error("tx: {}, Internal error", logtx, e);
            return result;
        } catch (ResourceAccessException e) {
            result = new JsonObject();
            result.addProperty("ResponseCode", "504");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("C", "504_W", lang));
            log.error("tx: {}, Timeout error", logtx, e);
            return result;
        } catch (Exception e) {
            log.error("tx: {}, error: {}", logtx, e.getMessage(), e);
            result = new JsonObject();
            result.addProperty("ResponseCode", "999");
            result.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", "999_W", lang));
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, timestamp, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - timestamp), "REFUND_R999_" + message, transactionId_bccs);
            return result;
        }
    }
    private String checkNullPaymentApproveApi(String partnerCode, String serviceCode, String requestId, String paymentCode, String desc, String date) {
        String createdDate = convertStrDateFromRequestToFormatyyyyMMddHHmmss(date);
        log.info("checkNullPaymentRequestApi|PartnerCode|" + partnerCode + "|ServiceCode|" + serviceCode + "|RequestId|" + requestId + "|PaymentCode|" + paymentCode + "|Desc|" + desc + "|Date|" + createdDate);
        return partnerCode + serviceCode + requestId + paymentCode + createdDate + desc;
    }

    public static String convertToJsonDateFormat(Date date) {
        // Step 1: Get the timestamp in milliseconds
        long timestamp = date.getTime();

        // Step 2: Format the offset
        SimpleDateFormat sdf = new SimpleDateFormat("Z"); // "+0200" format
        String offset = sdf.format(date);

        // Step 3: Combine timestamp and offset into the desired format
        String jsonDate = String.format("/Date(%d%s)/", timestamp, offset);

        return jsonDate;
    }

    public int updateLumicashUser(LumicashUser lumicashUser) {
        lumicashDao.updateLumicashUser(lumicashUser);
        log.info("updateLumicashUser|rc24h::link-acc:" + lumicashUser.getMsisdn() + "|" + lumicashUser.getActived());
        return lumicashUser.getActived();
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'link-acc:'+#msisdn")
    public int checkLinkAccount(String msisdn) {
        return lumicashDao.checkLinkAccount(msisdn);
    }

    public String getIdNumberLumicashUser(String msisdn) {
        try {
            LumicashUser lumicashUser = lumicashDao.getLumicashUser(msisdn);

            if (lumicashUser == null) {
                return "";
            }

            return lumicashUser.getIdNumber();
        } catch (Exception e) {
            log.info("Exception: ", e);
        }
        return "";
    }

    public List<LumicashConfig> getListConfig() {
        return listConfig;
    }

    @CachePut(cacheManager = "rc", cacheNames = "rc24h", key = "'link-acc:'+#msisdn")
    public int testCachePut(String msisdn, int value) {
        return value;
    }

    private String generateCurlCommand(String url, HttpHeaders headers, String body) {
        StringBuilder curl = new StringBuilder("curl -X POST '");
        curl.append(url).append("' \\\n");

        for (Map.Entry<String, List<String>> header : headers.entrySet()) {
            for (String value : header.getValue()) {
                curl.append(" -H '").append(header.getKey()).append(": ").append(value).append("' \\\n");
            }
        }

        if (StringUtils.isNotBlank(body)) {
            curl.append(" -d '").append(body.replace("'", "\\'")).append("'");
        }

        return curl.toString();
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'lumicash-acc:'+#msisdn")
    public LumicashUser saveAccount(JsonObject getAccount, String msisdn) {
        try {
            String data = getAccount.get("ResponseMessage").getAsString();
            JsonObject lumicash_user = JsonParser.parseString(data).getAsJsonObject();
            String accountId = lumicash_user.get("accountId").getAsString();
            String accountName = lumicash_user.get("accountName").getAsString();
            String accountCode = lumicash_user.get("accountCode").getAsString();
            String roleId = lumicash_user.get("roleId").getAsString();
            LumicashUser lumicashUser = new LumicashUser();
            lumicashUser.setAccountId(accountId);
            lumicashUser.setAccountName(accountName);
            lumicashUser.setAccountCode(accountCode);
            lumicashUser.setRoleId(roleId);
            lumicashUser.setMsisdn(msisdn);
            String idNumber = getIdNumber(msisdn, "rn");
            if (idNumber != null) {
                lumicashUser.setIdNumber(idNumber);
            } else {
                return null;
            }
            lumicashDao.updateLumicashUserInfo(lumicashUser);
            return lumicashUser;
        } catch (Exception e) {
            log.error("saveAccount|Data|" + getAccount + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    @Caching(evict = {@CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'lumicash-acc:'+#msisdn"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'link-acc:'+#msisdn"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'cash-info:'+#msisdn")})

    public void updateIdNumberLumicash(String msisdn, String idNumber) {
        lumicashDao.updateIdNumberLumicash(msisdn, idNumber);
    }
}
