package com.ringme.superapp.api.controller;

import com.google.gson.*;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.UserInfo;
import com.ringme.superapp.api.dto.vas.*;
import com.ringme.superapp.api.dto.vas.Package;
import com.ringme.superapp.api.helper.RingmeAuthenticationUser;
import com.ringme.superapp.api.service.*;
import com.ringme.superapp.api.utils.ErrorExeption;
import com.ringme.superapp.api.utils.ErrorUtils;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/selfcare/lumitel")
@Log4j2
public class BurundiSelfCareController {
    @Autowired
    private LumitelSelfCareService selfCareService;
    @Autowired
    private LumitelSelfcareCallAPI lumitelSelfcareCallAPI;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private Configuration4Burundi configuration4Burundi;
    @Autowired
    private AuthenticationService authService;
    @Autowired
    private RedisService redisService;
    @Value("${superapp.jwt.secret.key}")
    String jwtKey;
    @Autowired
    private LogKpiService logKpiService;
    @Autowired
    Gson gson;
    @Autowired
    private UserInfoService userInfoService;

    @GetMapping("/sub/info")
    @ResponseBody
    public ResponseEntity<?> getSubInfo(@RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                        HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            log.info("getSubInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
            JsonObject data = JsonParser.parseString(lumitelSelfcareCallAPI.getSubInfo(msisdn, lang)).getAsJsonObject();
            if (data != null) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.add("data", data);
            } else {
                jsonObject.addProperty("code", 999);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", 999, lang));
                jsonObject.add("data", null);
            }
        } catch (Exception e) {
            log.error("getSubInfo|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
        }
//        catch (ErrorExeption e) {
//            log.error("getSubInfo|Msisdn|" + msisdn + "|ErrorExeption|" + e.getSuccess() + "|" + e.getErrorCode() + "|" + e.getMessage());
//            return ResponseEntity.ok(e.getJsonObject());
//        }
        long proc = System.currentTimeMillis() - start;
        log.info("getSubInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/customer")
    @ResponseBody
    public ResponseEntity<?> getAccountInfo(HttpServletRequest request,
                                            @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        log.info("getAccountInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
        JsonObject jsonObject = new JsonObject();
        try {
            jsonObject = selfCareService.getTelAccountInfo(msisdn, lang);
            String success = jsonObject.get("success").getAsString();

            //
            if (success.equals("true")) {
                User userInfo = userInfoService.getUserInfo(msisdn);
                JsonObject data = jsonObject.get("data").getAsJsonObject();
                //
                JsonObject subscriberInfo = data.get("subscriberInfo").getAsJsonObject();
                JsonObject data_new = new JsonObject();
                data_new.addProperty("gender", subscriberInfo.get("gender").getAsString());
                data_new.addProperty("telecom_service", subscriberInfo.get("serviceType").getAsString());
                data_new.addProperty("sub_id", subscriberInfo.get("subId").getAsInt());
                data_new.addProperty("area_code", "");
                data_new.addProperty("actived_date", subscriberInfo.get("staDatetime").getAsString());
                data_new.addProperty("full_address", subscriberInfo.get("address").getAsString());
                data_new.addProperty("product_code", subscriberInfo.get("productCode").getAsString());
                data_new.addProperty("province_code", "");
                data_new.addProperty("act_status", subscriberInfo.get("statusId").getAsString());
                data_new.addProperty("precinct_code", "");
                data_new.addProperty("act_status_bit", subscriberInfo.get("actStatus").getAsString());
                data_new.addProperty("service_type", subscriberInfo.get("subType").getAsString());
//                data_new.addProperty("full_name", subscriberInfo.get("custName").getAsString());
                data_new.addProperty("full_name", userInfo.getName());
                data_new.addProperty("id_no", subscriberInfo.get("idNo").getAsString());
                data_new.addProperty("district_code", "");
                data_new.addProperty("status", subscriberInfo.get("status").getAsString());
                JsonArray accounts = data.get("accounts").getAsJsonArray();
                JsonArray balances = new JsonArray();
                for (int i = 0; i < accounts.size(); i++) {
                    JsonObject j = accounts.get(i).getAsJsonObject();
                    JsonObject account = new JsonObject();
                    if (!j.get("balance").isJsonNull()) {
                        account.addProperty("balance", j.get("balance").getAsString());
                    }
                    if (!j.get("accId").isJsonNull()) {
                        account.addProperty("id", j.get("accId").getAsString());
                    }
                    if (!j.get("accName").isJsonNull()) {
                        account.addProperty("name", j.get("accName").getAsString());
                    }
                    if (!j.get("unitLabel").isJsonNull()) {
                        account.addProperty("unit", j.get("unitLabel").getAsString());
                    }
                    if (!j.get("expired").isJsonNull()) {
                        String expire = getddMMyyyy(j.get("expired").getAsString());
                        account.addProperty("expired_date", expire);
                    }
                    balances.add(account);
                }
                data_new.addProperty("msisdn", msisdn);
                data_new.add("balances", balances);
                data_new.addProperty("product_code", subscriberInfo.get("productCode").getAsString());
                data_new.add("packages", null);
                data_new.add("vasOther", new JsonArray());
                data_new.addProperty("id_type", subscriberInfo.get("idType").getAsString());
                data_new.addProperty("msisdn", msisdn);
                data_new.addProperty("cust_id", subscriberInfo.get("subId").getAsInt());
                data_new.addProperty("block_date", getddMMyyyy(data.get("oneWayBlockDate").getAsString()));
                data_new.addProperty("expired_date", getddMMyyyy(data.get("deactiveDate").getAsString()));
                JsonObject result = new JsonObject();
                result.addProperty("code", 200);
                result.addProperty("desc", "Successfully");
                result.addProperty("message", "Successfully");
                result.add("data", data_new);
                return ResponseEntity.ok(result);
            } else {

            }

        } catch (Exception e) {
            log.error("getAccountInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getAccountInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/info")
    @ResponseBody
    public ResponseEntity<?> getCustomerInfo(@RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                             HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        JsonObject response = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
        try {
            log.info("getCustomerInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
            JsonObject jsonObject = selfCareService.getTelAccountInfo(msisdn, lang);
            if (jsonObject != null) {
                //
                if (jsonObject.has("data")) {
                    JsonObject data = jsonObject.get("data").getAsJsonObject();
                    JsonArray accounts = data.get("accounts").getAsJsonArray();
                    JsonArray jsonElements = new JsonArray();
                    for (int i = 0; i < accounts.size(); i++) {
                        JsonObject j = accounts.get(i).getAsJsonObject();
                        JsonObject account = new JsonObject();
                        String balance_amount = j.get("balance").getAsString();
                        if (balance_amount != null) {
                            double balance = Double.parseDouble(balance_amount);
                            if (balance < 0) {
                                balance = 0;
                                log.warn("getCustomerInfo|Msisdn|" + msisdn + "|Balance < 0");
                            }
                            String formattedBalance = String.format("%.2f", balance);
                            account.addProperty("balance", formattedBalance);
                        }
                        if (j.get("accId") != null && !j.get("accId").isJsonNull()) {
                            account.addProperty("balanceTypeId", j.get("accId").getAsString());
                        } else {
                            account.addProperty("balanceTypeId", "");
                        }
                        if (j.get("accName") != null && !j.get("accName").isJsonNull()) {
                            account.addProperty("balanceName", j.get("accName").getAsString());
                        } else {
                            account.addProperty("balanceName", "");
                        }
                        if (j.get("unitLabel") != null && !j.get("unitLabel").isJsonNull()) {
                            account.addProperty("unit", j.get("unitLabel").getAsString());
                        } else {
                            account.addProperty("unit", "");
                        }
                        String expire = getddMMyyyy(j.get("expired").getAsString());
                        account.addProperty("expireTime", expire);
                        jsonElements.add(account);
                    }
                    JsonObject result = new JsonObject();
                    result.addProperty("code", 200);
                    result.addProperty("desc", "Get balance success");
                    result.addProperty("message", "Get balance success");
                    result.add("data", jsonElements);
                    String deactiveDate = "";
                    if (!data.get("deactiveDate").isJsonNull() && data.get("deactiveDate") != null) {
                        deactiveDate = data.get("deactiveDate").getAsString();
                        result.addProperty("deactiveDate", getddMMyyyy(deactiveDate));
                    } else {
                        result.addProperty("deactiveDate", "");
                    }
                    double totalData = 0;
                    if (!data.get("totalData").isJsonNull() && data.get("totalData") != null) {
                        totalData = data.get("totalData").getAsDouble();
                        String formattedBalance = String.format("%.2f", totalData);
                        result.addProperty("totalData", formattedBalance);
                    } else {
                        result.addProperty("totalData", "0.0");
                    }
                    String dataUnit = "MB";
                    if (!data.get("dataUnit").isJsonNull() && data.get("dataUnit") != null) {
                        dataUnit = data.get("dataUnit").getAsString();
                        result.addProperty("dataUnit", dataUnit);
                    } else {
                        result.addProperty("dataUnit", dataUnit);
                    }
                    long proc = System.currentTimeMillis() - start;
                    log.info("getCustomerInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
                    return ResponseEntity.ok(result);
                }
            }

        } catch (Exception e) {
            log.error("getCustomerInfo|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            response.addProperty("code", 400);
            response.addProperty("desc", "error");
            response.add("data", null);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getCustomerInfo|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(response);
    }

    @PostMapping("/topup")
    @ResponseBody
    public ResponseEntity<?> topupByCard(@RequestParam("msisdn") String msisdn,
                                             @RequestParam("msisdn_receiver") String msisdn_receiver,
                                             @RequestParam("cardPin") String cardPin,
                                             @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                             HttpServletRequest httpServletRequest) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        log.info("REQ: msisdn: {}, cardPin: {}, msisdn_receiver: {}, lang: {}", msisdn, cardPin, msisdn_receiver, lang);
        String userFromHeader = authService.getUserNameFromHttpRequest(httpServletRequest);
        String username_check = formatMsisdn(msisdn);
        if (!userFromHeader.equals(username_check)) {
            log.warn("REQ msisdn: {}, cardPin: {}, Unauthenticated: userFromHeader: {}, username_check: {}", msisdn, cardPin, userFromHeader, username_check);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok(jsonObject);
        }
        try {
            JsonObject data = selfCareService.topupByCard(msisdn, msisdn_receiver, cardPin, lang);
            if (data != null) {
                long proc = System.currentTimeMillis() - start;
                log.info("End msisdn: {}, cardPin: {}, data: {}, ExecuteTime: {}", msisdn, cardPin, data, proc);
                return ResponseEntity.ok(data);
            } else {
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonObject());
                long proc = System.currentTimeMillis() - start;
                log.info("End msisdn: {}, cardPin: {}, data: is_null, ExecuteTime: {}", msisdn, cardPin, proc);

            }
        } catch (Exception e) {
            log.info("End msisdn: {}, cardPin: {}, Error: {}", msisdn, cardPin, e.getMessage(), e);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis() - start;
        }
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/topup/lumicash")
    @ResponseBody
    public ResponseEntity<?> topupByLumicash(@RequestParam("msisdn") String msisdn,
                                           @RequestParam("msisdn_receiver") String msisdn_receiver,
                                           @RequestParam("amount") int amount,
                                           @RequestParam("otp") String otp,
                                           @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                           HttpServletRequest httpServletRequest) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String tx = msisdn + "-" + otp + "-" + start;
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();

        log.info("REQ tx: {}, msisdn: {}, msisdn_receiver: {}, amount: {}, otp: {}, lang: {}, appName: {}", tx, msisdn, msisdn_receiver, amount, otp, lang, appName);
        if(!"lumicare".equalsIgnoreCase(appName)) {
            log.error("END tx: {}, not support", tx);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok(jsonObject);
        }
        String userFromHeader = authService.getUserNameFromHttpRequest(httpServletRequest);
        String username_check = formatMsisdn(msisdn);

        if (!userFromHeader.equals(username_check)) {
            log.error("END tx: {}, UnAuthorized Error!, userFromHeader: {}, username_check: {}", tx, userFromHeader, username_check);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok(jsonObject);
        }
        try {
            JsonObject data = selfCareService.topupByLumicash(tx, msisdn, msisdn_receiver, amount, lang, otp);
            if (data != null) {
                long proc = System.currentTimeMillis() - start;
                log.info("END tx: {}, data: {}, ExecuteTime: {}", tx, data, proc);
                return ResponseEntity.ok().body(data);
            } else {
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonObject());
                long proc = System.currentTimeMillis() - start;
                log.warn("END tx: {}, data: is_null, ExecuteTime: {}", tx, proc);
            }
        } catch (Exception e) {
            log.error("END tx: {}, Exception: {}", tx, e.getMessage(), e);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_R999_" + message, UUID.randomUUID().toString());
        }
        return ResponseEntity.ok(jsonObject);
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("257")) {
            msisdn = "+" + msisdn;
        } else if (msisdn.length() == 8) {
            msisdn = "+257" + msisdn;
        }
        return msisdn;
    }

    @PostMapping("/topup/lumicash/confirm")
    @ResponseBody
    public ResponseEntity<?> topupLumicashConfirm(HttpServletRequest request,
                                                  @RequestParam("msisdn_receiver") String msisdn_receiver,
                                                  @RequestParam("transactionId") String transactionId,
                                                  @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);

        log.info("topupLumicashConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn + "|Lang|" + lang + "|START");
        JsonObject data = selfCareService.rechargeConfirm(transactionId, msisdn, lang, msisdn_receiver);
        if (data != null) {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", data);
            long proc = System.currentTimeMillis() - start;
            log.info("topupLumicashConfirm|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis() - start;
            log.info("topupLumicashConfirm|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

//    @PostMapping("/topup/lumicash/V2")
//    @ResponseBody
//    public ResponseEntity<?> topupLumicashV2(@RequestParam("msisdn") String msisdn,

    /// /                                             @RequestParam("calling") String calling,
//                                             @RequestParam("amount") int amount,
//                                             @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
//        JsonObject jsonObject = new JsonObject();
//        long start = System.currentTimeMillis();
//
//        log.info("topupLumicashV2|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
//        JsonObject data = selfCareService.topupLumicashV2(msisdn, amount, lang);
//        if (data != null) {
//            jsonObject.addProperty("code", 200);
//            jsonObject.addProperty("desc", "success");
//            jsonObject.add("data", data);
//            long proc = System.currentTimeMillis() - start;
//            log.info("topupLumicashV2|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
//            return ResponseEntity.ok().body(jsonObject);
//        } else {
//            jsonObject.addProperty("code", 999);
//            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
//            jsonObject.add("data", new JsonObject());
//            long proc = System.currentTimeMillis() - start;
//            log.info("topupLumicashV2|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
//            return ResponseEntity.ok().body(jsonObject);
//        }
//    }
    @GetMapping("/tel-service/vas")
    @ResponseBody
    public ResponseEntity<?> getTelServiceVas(HttpServletRequest request,
                                              @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
//        log.info("getTelServiceVas|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
//        String token = selfCareService.getAccessToken();
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();
        JsonObject data = null;
        try {
            data = JsonParser.parseString(lumitelSelfcareCallAPI.getVasList(lang, msisdn, appName)).getAsJsonObject();
            log.info("msisdn: {}, appName: {}, data: {}", msisdn, appName, data);
        } catch (ErrorExeption e) {
            log.error("msisdn: " + msisdn + "lang: " + lang + ", error!!! ", e);
            return ResponseEntity.ok(e.getJsonObject());
        }

        if (data != null) {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", data);
            long proc = System.currentTimeMillis() - start;
            log.info("msisdn: " + msisdn + "lang: " + lang + ", ExecuteTime: " + proc);
        } else {
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "error");
            jsonObject.add("data", null);
            long proc = System.currentTimeMillis() - start;
            log.info("msisdn: " + msisdn + "lang: " + lang + ", without data, ExecuteTime: " + proc);
        }
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/vas/info")
    @ResponseBody
    public ResponseEntity<?> getVasDetail(HttpServletRequest request,
                                          @RequestParam("serviceId") String serviceId,
                                          @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            VasDetailResponse vasResponse = gson.fromJson(selfCareService.getVasDetail(lang, serviceId, msisdn), VasDetailResponse.class);
            if(vasResponse != null) {
                if(vasResponse.isSuccess()) {
                    PackageElement packageElement = new PackageElement(vasResponse.getData());
                    log.info("msisdn: {}, serviceId: {}, lang: {}, ExecuteTime: {}, packageElement: {}", msisdn, serviceId, lang, System.currentTimeMillis() - start, packageElement);
                    return ResponseEntity.ok(new RingmeVasDetailResponse<>(200, errorUtils.getErrorDesc("success.get.vas.detail", lang), errorUtils.getErrorDesc("success.get.vas.detail", lang), packageElement));
                } else {
                    String errorCode = vasResponse.getErrorCode();
                    log.info("msisdn: {}, serviceId: {}, lang: {}, errorCode: {}, ExecuteTime: {}", msisdn, serviceId, lang, errorCode, System.currentTimeMillis() - start);
                    return ResponseEntity.ok(new RingmeVasDetailResponse<>(201, errorUtils.getErrorDesc("C", errorCode + "_S", lang), errorUtils.getErrorDesc("C", errorCode + "_S", lang), new JsonObject()));
                }
            } else {
                log.info("msisdn: {}, serviceId: {}, lang: {}, result is null, ExecuteTime: {}", msisdn, serviceId, lang, System.currentTimeMillis() - start);
                return ResponseEntity.ok(new RingmeVasDetailResponse<>(201, errorUtils.getErrorDesc("C", "201_S", lang), errorUtils.getErrorDesc("C", "201_S", lang), new JsonObject()));
            }
        } catch (Exception e) {
            log.error("msisdn: {}, serviceId: {}, lang: {}, error: {}", msisdn, serviceId, lang, e.getMessage(), e);
            return ResponseEntity.ok(new RingmeVasDetailResponse<>(999, errorUtils.getErrorDesc("R", 999, lang), null, null));
        }
    }

    @GetMapping("/data")
    @ResponseBody
    public ResponseEntity<?> getTelServiceData(HttpServletRequest request,
                                               @RequestParam("vasType") String vasType,
                                               @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        RingmeVasResponse response;
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();

        try {

            log.info("Msisdn: {}, VasType: {}, Lang: {}, appName: {}", msisdn, vasType, lang, appName);
            if (vasType.equals("1"))
                response = selfCareService.getListVasOrData(lang, msisdn, "data", appName);
            else
                response = selfCareService.getListVasOrData(lang, msisdn, "vas", appName);
                //log.info("msisdn: {}, appName: {}, response: {}", msisdn, appName, response);
//            if (response == null) {
//                log.error();
//                response = new RingmeVasResponse<>(999, errorUtils.getErrorDesc("R", 999, lang), errorUtils.getErrorDesc("R", 999, lang), null);
//            }
        } catch (Exception e) {
            response = new RingmeVasResponse<>(999, errorUtils.getErrorDesc("R", 999, lang), errorUtils.getErrorDesc("R", 999, lang), null);
            log.error("getTelServiceData|Msisdn|" + msisdn + "|VasType|" + vasType + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getTelServiceData|Msisdn|" + msisdn + "|VasType|" + vasType + "|Lang|" + lang + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(response);
    }

    @PostMapping("/vas/reg")
    @ResponseBody
    public ResponseEntity<?> registerVasV1(@RequestParam("msisdn") String msisdn,
                                           @RequestParam("msisdn_receiver") String msisdn_receiver,
                                           @RequestParam("serviceCode") String serviceCode,
                                           @RequestParam("packageCode") String packageCode,
                                           @RequestParam("autoRenew") String autoRenew,
                                           @RequestParam("paymentMethod") String paymentMethod,
                                           @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                           @RequestParam(value = "otp", required = false, defaultValue = "") String otp,
                                           HttpServletRequest httpServletRequest) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String tx = msisdn + "-" + paymentMethod + "-" + start;
        log.info("REQ tx: {}, msisdn: {}, msisdn_receiver: {}, serviceCode: {}, packageCode: {}, autoRenew: {}, paymentMethod: {}, otp: {}, lang: {}"
                , tx, msisdn, msisdn_receiver, serviceCode, packageCode, autoRenew, paymentMethod, otp, lang);
        String usernameSplit = authService.getUserNameFromHttpRequest(httpServletRequest);
        String username_check = formatMsisdn(msisdn);
        if (!usernameSplit.equals(username_check)) {
            log.info("END tx: {}, UnAuthorized usernameSplit: {}, username_check: {}", tx, usernameSplit, username_check);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok(jsonObject);
        }
        try {
            JsonObject data = selfCareService.registerPackageV1(tx, msisdn, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver, otp);
            if (data != null) {
                long proc = System.currentTimeMillis() - start;
                log.info("END tx: {}, data: {}, ExecuteTime: {}", tx, data, proc);
                return ResponseEntity.ok().body(data);
            } else {
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonObject());
                long proc = System.currentTimeMillis() - start;
                log.info("END tx: {}, data: is_null, ExecuteTime: {}", tx, proc);
                return ResponseEntity.ok().body(jsonObject);
            }
        } catch (Exception e) {
            log.error("END tx: {}, Error: {}", tx, e.getMessage(), e);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/vas/reg/v2")
    @ResponseBody
    public ResponseEntity<?> registerVasV2(@RequestParam("msisdn") String msisdn,
                                           @RequestParam("msisdn_receiver") String msisdn_receiver,
                                           @RequestParam(value = "serviceType", required = false) String serviceType,
                                           @RequestParam("serviceCode") String serviceCode,
                                           @RequestParam("packageCode") String packageCode,
                                           @RequestParam("autoRenew") String autoRenew,
                                           @RequestParam("paymentMethod") String paymentMethod,
                                           @RequestParam(value = "otp", required = false, defaultValue = "") String otp,
                                           @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                           HttpServletRequest httpServletRequest) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String tx = msisdn + "-" + paymentMethod + "-" + start;

        try {
            log.info("REQ tx: {}, msisdn: {}, msisdn_receiver: {}, serviceCode: {}, packageCode: {}, serviceType: {} autoRenew: {}, paymentMethod: {}, otp: {}, lang: {}"
                    , tx, msisdn, msisdn_receiver, serviceCode, packageCode, serviceType, autoRenew, paymentMethod, otp, lang);

            String usernameSplit = authService.getUserNameFromHttpRequest(httpServletRequest);
            String username_check = formatMsisdn(msisdn);
            if (!usernameSplit.equals(username_check)) {
                log.error("END FAILED tx: {}, UnAuthorized usernameSplit: {}, username_check: {}", tx, usernameSplit, username_check);
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonObject());
                return ResponseEntity.ok(jsonObject);
            }

            JsonObject data = selfCareService.registerPackageV2(tx, msisdn, serviceType, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver, otp);
            if (data != null) {
                log.info("END tx: {}", tx);
                return ResponseEntity.ok().body(data);
            } else {
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonObject());

                log.error("END tx: " + tx + "|Data is null|");

                return ResponseEntity.ok().body(jsonObject);
            }
        } catch (Exception e) {
            log.error("END tx: " + tx + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/vas/reg/confirm")
    @ResponseBody
    public ResponseEntity<?> registerVasConfirm(HttpServletRequest request,
                                                @RequestParam("transactionId") String transactionId,
                                                @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                                @RequestParam("otp") String otp) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            log.info("REQ tx: {}, msisdn: {}, otp: {}, lang: {}", transactionId, msisdn, otp, lang);
            String key = "otp:" + transactionId;
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isNotEmpty(redisResult)) {
                int nof = Integer.parseInt(redisResult);
                if (nof > 10) {
                    jsonObject.addProperty("success", false);
                    jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "201_C", lang));
                    jsonObject.addProperty("errorCode", "EXCEEDED_CONFIRM");
                    jsonObject.add("data", new JsonObject());
                    log.warn("tx: {}, msisdn: {}, Over 10 times input otp: {}", transactionId, msisdn, nof);
                    long proc = System.currentTimeMillis();
                    // logkpi register vas
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "EXCEED", transactionId);
                    logKpiService.pushLogRegVasTelco(transactionId, "false", "Exceed 10 otp");
                    return ResponseEntity.ok().body(jsonObject);
                }
            }
            jsonObject = selfCareService.regVasConfirmOTPV3(transactionId, transactionId, msisdn, lang, otp);
            String errorCode = jsonObject.get("errorCode").getAsString();
            if ("|INTERNAL_ERROR|TIME_OUT|".contains(errorCode)) {
                long proc = System.currentTimeMillis();
                // logkpi register vas
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Confirm_" + errorCode, transactionId);
                logKpiService.pushLogRegVasTelco(transactionId, "false", errorCode);
            } else if (errorCode.equalsIgnoreCase("INVALID_OTP")) {
                // check number of failed otp
                long number_of_failed = redisService.getRedisUICluster().opsForValue().increment(key);
                if (number_of_failed == 1) {
                    redisService.getRedisUICluster().expire(key, 30, TimeUnit.MINUTES);
                }
                long proc = System.currentTimeMillis();
                // logkpi register vas
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Confirm_" + errorCode, transactionId);
                logKpiService.pushLogRegVasTelco(transactionId, "false", errorCode);
            } else {
                long proc = System.currentTimeMillis();
                // logkpi register vas
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Confirm_" + errorCode, transactionId);
                if (errorCode.equalsIgnoreCase("OK")) {
                    logKpiService.pushLogRegVasTelco(transactionId, "true", errorCode);
                } else {
                    logKpiService.pushLogRegVasTelco(transactionId, "false", errorCode);
                }
            }
            long proc = System.currentTimeMillis() - start;
            log.info("END tx: {}, msisdn: {}, ExecuteTime: {}", transactionId, msisdn, proc);
        } catch (Exception e) {
            log.info("END tx: {}, msisdn: {}, ERROR: {}", transactionId, msisdn, e.getMessage(), e);
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Confirm_R999_" + message, transactionId);
            logKpiService.pushLogRegVasTelco(transactionId, "false", "Exception");
            return ResponseEntity.ok().body(jsonObject);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/packageforyou")
    @ResponseBody
    public ResponseEntity<?> getPackageForYou(@RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                              @RequestParam(required = false, value = "timestamp") Long timestamp,
                                              @RequestParam(required = false, value = "security") String security,
                                              @RequestParam(required = false, value = "clientType") String clientType,
                                              @RequestParam(required = false, value = "revision") String revision,
                                              HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();
        log.info("msisdn: {}, clientType: {}, lang: {}, revision: {}, appName: {}", msisdn, clientType, lang, revision, appName);
        JsonArray jsonArray = new JsonArray();
        if ("lumicare".equalsIgnoreCase(appName)) {
            JsonObject data = selfCareService.getPackageForYou(msisdn, lang);

            if (data != null) {
                JsonObject data1 = data.get("data").getAsJsonObject();
                if (!data1.get("dataList").isJsonNull() && data1.get("dataList") != null) {
                    JsonArray dataList = data1.get("dataList").getAsJsonArray();
                    for (int i = 0; i < dataList.size(); i++) {
                        JsonObject pack = dataList.get(i).getAsJsonObject();
                        JsonObject package_element = new JsonObject();
                        package_element.addProperty("groupid", "");
                        package_element.addProperty("vasType", pack.get("serviceCode").getAsString());
                        package_element.addProperty("productName", pack.get("shortName").getAsString());
                        package_element.addProperty("vasCode", pack.get("code").getAsString());
                        package_element.addProperty("description", pack.get("description").getAsString());
                        package_element.addProperty("fee", pack.get("price").getAsString());
                        package_element.addProperty("validityUnit", "");
                        package_element.addProperty("priority", "1");
                        package_element.addProperty("promotion", "1");
                        package_element.addProperty("shortCode", pack.get("id").getAsString());
                        package_element.addProperty("sortDesc", pack.get("description").getAsString());
                        String url = pack.get("url").getAsString();
                        if (org.apache.commons.lang.StringUtils.isNotEmpty(url) && !url.startsWith("http")) {
                            url = configuration4Burundi.getVas_icon_domain() + url;
                        }
                        package_element.addProperty("pathImageShow", url);
                        package_element.addProperty("isRegistered", false);
                        if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
                            JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
                            package_element.add("discountInfo", discountInfo);
                        } else {
                            package_element.add("discountInfo", new JsonObject());
                        }
                        jsonArray.add(package_element);
                    }
                }
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("success.pkg.for.you", lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("success.pkg.for.you", lang));
            jsonObject.add("data", jsonArray);
        } else  {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("success.pkg.for.you", lang));
            jsonObject.addProperty("message", errorUtils.getErrorDesc("success.pkg.for.you", lang));
            jsonObject.add("data", jsonArray);
        }

        long proc = System.currentTimeMillis() - start;
        log.info("getPackageForYou|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);

        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/packageforyou-v2")
    @ResponseBody
    public ResponseEntity<?> getPackageForYouV2(@RequestHeader("revision") String revision,
                                                @RequestHeader("clientType") String clientType,
                                                @RequestHeader("Accept-language") String lang,
                                                HttpServletRequest request,
                                                @RequestParam("page") Integer page,
                                                @RequestParam("size") Integer size) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        log.info("revision: {} | clientType: {} | Accept-language: {} | msisdn: {} | page: {} | size: {}", revision, clientType, lang, msisdn, page, size);
        try {
            JsonObject data = selfCareService.getPackageForYou(msisdn, lang);
            if (data != null) {
                JsonObject data1 = data.get("data").getAsJsonObject();
                JsonArray jsonArray = new JsonArray();
                if (!data1.get("dataList").isJsonNull() && data1.get("dataList") != null) {
                    JsonArray dataList = data1.get("dataList").getAsJsonArray();
                    for (int i = 0; i < dataList.size(); i++) {
                        JsonObject pack = dataList.get(i).getAsJsonObject();
                        JsonObject package_element = new JsonObject();
                        package_element.addProperty("id", safeGetAsString(pack, "id"));
                        package_element.addProperty("title", safeGetAsString(pack, "shortName"));
                        String url = safeGetAsString(pack, "url");
                        if (org.apache.commons.lang.StringUtils.isNotEmpty(url) && !url.startsWith("http")) {
                            url = configuration4Burundi.getVas_icon_domain() + url;
                        }
                        package_element.addProperty("image", url);
                        package_element.addProperty("content", safeGetAsString(pack, "description"));
                        package_element.addProperty("fee", safeGetAsString(pack, "price"));
                        package_element.addProperty("vasCode", safeGetAsString(pack, "code"));
                        package_element.addProperty("vasType", safeGetAsString(pack, "serviceCode"));
                        package_element.addProperty("validityUnit", "");
                        if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
                            JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
                            package_element.add("discountInfo", discountInfo);
                        } else {
                            package_element.add("discountInfo", new JsonObject());
                        }

                        jsonArray.add(package_element);
                    }
                }
                if (!data1.get("vasList").isJsonNull() && data1.get("vasList") != null) {
                    JsonArray vasList = data1.get("vasList").getAsJsonArray();
                    for (int i = 0; i < vasList.size(); i++) {
                        JsonObject pack = vasList.get(i).getAsJsonObject();
                        JsonObject package_element = new JsonObject();
                        package_element.addProperty("id", safeGetAsString(pack, "id"));
                        package_element.addProperty("title", safeGetAsString(pack, "title"));
                        package_element.addProperty("image", safeGetAsString(pack, "iconUrl"));
                        package_element.addProperty("content", safeGetAsString(pack, "shortContent"));
                        String fee = "";
                        String validityUnit = "";
                        if (pack.get("packages") != null && !pack.get("packages").isJsonNull()) {
                            JsonArray packages = pack.get("packages").getAsJsonArray();

                            JsonObject package_ = packages.get(0).getAsJsonObject();
                            fee = safeGetAsString(package_, "price");
                            validityUnit = safeGetAsString(pack, "validityUnit");
                            if (validityUnit.equalsIgnoreCase("Month")) {
                                validityUnit = "MONTHLY";
                            }
                        }
                        package_element.addProperty("fee", fee);
                        package_element.addProperty("vasCode", safeGetAsString(pack, "code"));
                        package_element.addProperty("vasType", safeGetAsString(pack, "groupType"));
                        package_element.addProperty("validityUnit", validityUnit);
                        if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
                            JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
                            package_element.add("discountInfo", discountInfo);
                        } else {
                            package_element.add("discountInfo", new JsonObject());
                        }

                        jsonArray.add(package_element);
                    }
                }
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("success.pkg.for.you", lang));
                jsonObject.add("data", jsonArray);
            } else {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("success.pkg.for.you", lang));
                jsonObject.add("data", new JsonArray());
            }

            long proc = System.currentTimeMillis() - start;
            log.info("msisdn: {} | lang: {} | data: {} | Exe: {}", msisdn, lang, data, proc);
        } catch (Exception e) {
            log.error("msisdn: {} | lang: {} | Exception: {}", msisdn, lang, e.getMessage(), e);
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("success.pkg.for.you", lang));
            jsonObject.add("data", new JsonArray());
        }

        return ResponseEntity.ok().body(jsonObject);
    }

    public String safeGetAsString(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        if (element != null && !element.isJsonNull()) {
            return element.getAsString();
        }
        return "";
    }

    @GetMapping("/getTelServiceOffer")
    @ResponseBody
    public ResponseEntity<?> getTelServiceOffer(HttpServletRequest request,
                                                @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        log.info("getTelServiceOffer|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();
        if("lumicare".equalsIgnoreCase(appName)) {
        JsonObject data = selfCareService.getTelServiceOffer(msisdn, lang);
            if (data != null) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.add("data", data);
            } else {
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("desc", "error");
                jsonObject.add("data", null);
            }
        } else {
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", null);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getTelServiceOffer|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/wsGetNearestStores")
    @ResponseBody
    public ResponseEntity<?> getTelCommonShop(@RequestParam("msisdn") String msisdn,
                                              @RequestParam(value = "latitude", required = false, defaultValue = "0.0") String latitude,
                                              @RequestParam(value = "longtitude", required = false, defaultValue = "0.0") String longtitude,
                                              @RequestParam("radius") int raduis,
                                              @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            log.info("getTelServiceOffer|Msisdn|" + msisdn + "|Lat|" + latitude + "|Long|" + longtitude + "|START");
            JsonObject data = selfCareService.getTelCommonShop(msisdn, lang, latitude, longtitude, raduis);
            if (data != null) {
                JsonArray result = new JsonArray();
                JsonArray data1 = data.get("data").getAsJsonArray();
                for (int i = 0; i < data1.size(); i++) {
                    JsonObject object = data1.get(i).getAsJsonObject();
                    JsonObject shop = new JsonObject();
                    shop.addProperty("name", object.get("name").getAsString());
                    shop.addProperty("center", object.get("name").getAsString());
                    shop.addProperty("address", object.get("addr").getAsString());
                    shop.addProperty("hotline", object.get("isdn").getAsString());
                    shop.addProperty("latitude", object.get("latitude").getAsString());
                    shop.addProperty("longitude", object.get("longitude").getAsString());
                    shop.addProperty("open_time", object.get("openTime").getAsString());
                    result.add(shop);
                }
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.add("data", result);
            } else {
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("desc", "error");
                jsonObject.add("data", null);
            }
        } catch (Exception e) {
            log.error("getTelServiceOffer|Msisdn|" + msisdn + "|Lat|" + latitude + "|Long|" + longtitude + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonArray());
        }

        long proc = System.currentTimeMillis() - start;
        log.info("getTelServiceOffer|Msisdn|" + msisdn + "|Lat|" + latitude + "|Long|" + longtitude + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(jsonObject);
    }

    private String getExpire(String expired) {
        DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");

        // Định dạng đầu ra
        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm:ss a");

        // Chuyển chuỗi thành đối tượng ZonedDateTime
        ZonedDateTime zonedDateTime = ZonedDateTime.parse(expired, inputFormatter);

        // Đổi múi giờ nếu cần thiết (ở đây là giữ nguyên múi giờ gốc)
        // ZonedDateTime zonedDateTimeInTargetZone = zonedDateTime.withZoneSameInstant(ZoneId.of("your/zone"));

        // Chuyển đổi và định dạng lại chuỗi thời gian
        String formattedDateTime = zonedDateTime.format(outputFormatter);
        return formattedDateTime;
    }

    private String getddMMyyyy(String expired) {
        DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");

        // Định dạng đầu ra
        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        // Chuyển chuỗi thành đối tượng ZonedDateTime
        ZonedDateTime zonedDateTime = ZonedDateTime.parse(expired, inputFormatter);

        // Đổi múi giờ nếu cần thiết (ở đây là giữ nguyên múi giờ gốc)
        // ZonedDateTime zonedDateTimeInTargetZone = zonedDateTime.withZoneSameInstant(ZoneId.of("your/zone"));

        // Chuyển đổi và định dạng lại chuỗi thời gian
        String formattedDateTime = zonedDateTime.format(outputFormatter);
        return formattedDateTime;
    }

    @GetMapping("/get/usage")
    @ResponseBody
    public ResponseEntity<?> getListUsage(HttpServletRequest request,
                                          @RequestParam("fromDate") long fromDate,
                                          @RequestParam("toDate") long toDate,
                                          @RequestParam("page") int page,
                                          @RequestParam("type") String type,
                                          @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        log.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate
                + "|Type|" + type + "|Page|" + page + "|START");
        try {
            Date from = new Date(fromDate);
            Date to = new Date(toDate);
            String fromDate_ = new SimpleDateFormat("dd/MM/yyyy").format(from);
            String toDate_ = new SimpleDateFormat("dd/MM/yyyy").format(to);

            jsonObject = selfCareService.getListUsage(msisdn, fromDate_, toDate_, page, type, lang);
            if (jsonObject.has("data") && !jsonObject.get("data").isJsonNull()) {
                JsonObject data = jsonObject.get("data").getAsJsonObject();
                JsonArray results = data.get("results").getAsJsonArray();
                for (int i = 0; i < results.size(); i++) {
                    String formattedDate = getFormattedDate(results.get(i).getAsJsonObject());
                    results.get(i).getAsJsonObject().addProperty("startTime", formattedDate);
                }
            }
            long proc = System.currentTimeMillis() - start;
            log.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate
                    + "|Type|" + type + "|Page|" + page + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate + "|Type|" + type + "|Page|" + page + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    private String getFormattedDate(JsonObject asJsonObject) {
        try {
            String input = asJsonObject.get("startTime").getAsString();

            // Parse chuỗi thành OffsetDateTime
            OffsetDateTime dateTime = OffsetDateTime.parse(input);

            // Format lại theo yêu cầu
            return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            log.error("getFormattedDate|Data|" + asJsonObject + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    @GetMapping("/freetalk")
    @ResponseBody
    public ResponseEntity<?> getAllVasRegistered(HttpServletRequest request,
                                                 @RequestParam("serviceType") String serviceType,
                                                 @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        log.info("Msisdn|" + msisdn + "|ServiceType|" + serviceType + "|Lang|" + lang + "|START");

        if(serviceType == null || !serviceType.equalsIgnoreCase("DATA")) {
            jsonObject.addProperty("success", true);
            jsonObject.addProperty("message", "success");
            jsonObject.addProperty("errorCode", "OK");
            jsonObject.add("data", new JsonArray());
            return ResponseEntity.ok(jsonObject);
        }

        try {
            jsonObject = selfCareService.getVasRegistered(msisdn, lang, serviceType);
            if (jsonObject == null) {
                jsonObject = new JsonObject();
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
                jsonObject.add("data", new JsonArray());
            }
            long proc = System.currentTimeMillis() - start;
            log.info("getAllVasRegistered|Msisdn|" + msisdn + "|ServiceType|" + serviceType + "|Lang|" + lang + "|ExecuteTime|" + proc);
            return ResponseEntity.ok(jsonObject);
        } catch (Exception e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonArray());
            log.error("getAllVasRegistered|Msisdn|" + msisdn + "|ServiceType|" + serviceType + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
        }
        jsonObject.addProperty("success", true);
        jsonObject.addProperty("message", "success");
        jsonObject.addProperty("errorCode", "OK");
        jsonObject.add("data", new JsonArray());
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/vas/unreg")
    @ResponseBody
    public ResponseEntity<?> unregisterVas(HttpServletRequest request,
                                           @RequestParam("serviceType") String serviceType,
                                           @RequestParam("serviceCode") String serviceCode,
                                           @RequestParam("packageCode") String packageCode,
                                           @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String tx = msisdn + "-" + serviceType + "-" + start;
        try {

            log.info("REQ tx: {}, Msisdn: {}, serviceType: {}, ServiceCode:{}, PackageCode: {}|START", tx, msisdn, serviceType, serviceCode, packageCode);
            JsonObject data = selfCareService.telServiceUnregister(tx, msisdn, serviceType, serviceCode, packageCode, lang);
            if (data != null) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.add("data", data);
                long proc = System.currentTimeMillis() - start;
                log.info("END success|tx: " +  tx + "|Msisdn|" + msisdn + "|Service|" + serviceCode + "|Package|" + packageCode + "|ExecuteTime|" + proc);
                return ResponseEntity.ok().body(jsonObject);
            } else {
                jsonObject.addProperty("code", 999);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.add("data", null);
                long proc = System.currentTimeMillis() - start;
                log.error("END|FAILED|tx: " + tx + "Msisdn|" + msisdn + "|Service|" + serviceCode + "|Package|" + packageCode + "|ExecuteTime|" + proc);
                return ResponseEntity.ok().body(jsonObject);
            }
        } catch (Exception e) {
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", null);
            log.error( "END|FAILED|tx: " + tx + "|Msisdn|" + msisdn + "|Service|" + serviceCode + "|Package|" + packageCode + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/tel-service/getData")
    @ResponseBody
    public ResponseEntity<?> getDataList(@RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                         HttpServletRequest request) {
//        String token = selfCareService.getAccessToken();
        JsonObject jsonObject = null;
        String appName = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication()).getAppName();

        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            jsonObject = JsonParser.parseString(Objects.requireNonNull(lumitelSelfcareCallAPI.getDataList(lang, msisdn, appName))).getAsJsonObject();
        } catch (ErrorExeption e) {
            throw new RuntimeException(e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/data/info")
    @ResponseBody
    public ResponseEntity<?> getDataDetail(HttpServletRequest request,
                                           @RequestParam("packageCode") String serviceId,
                                           @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject;
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            log.info("getDataDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|START");
            jsonObject = selfCareService.getDataDetail(lang, serviceId, msisdn);
            if (jsonObject != null) {
                String success = jsonObject.get("success").getAsString();
                if (success.equals("true")) {
                    JsonObject data = jsonObject.get("data").getAsJsonObject();
                    String groupId = data.get("groupId").getAsString();
                    String validityUnit = data.get("groupNameStr").getAsString().split(" ")[0].toUpperCase(Locale.ROOT);
                    JsonArray jsonArray = data.get("packages").getAsJsonArray();
                    if (jsonArray.size() > 0) {
                        JsonObject pack = jsonArray.get(0).getAsJsonObject();
                        String url = pack.get("url").getAsString();
                        JsonObject package_element = new JsonObject();
                        package_element.addProperty("groupid", groupId);
                        package_element.addProperty("vasType", pack.get("serviceCode").getAsString());
                        package_element.addProperty("productName", pack.get("shortName").getAsString());
                        package_element.addProperty("vasCode", pack.get("code").getAsString());
                        package_element.addProperty("description", pack.get("description").getAsString());
                        package_element.addProperty("fee", pack.get("price").getAsString());
                        package_element.addProperty("validityUnit", validityUnit);
                        package_element.addProperty("priority", "1");
                        package_element.addProperty("promotion", "1");
                        package_element.addProperty("shortCode", pack.get("id").getAsString());
                        package_element.addProperty("sortDesc", pack.get("description").getAsString());
                        package_element.addProperty("url", configuration4Burundi.getVas_icon_domain() + url);
                        package_element.addProperty("pathImageShow", configuration4Burundi.getVas_icon_domain() + url);
                        if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
                            JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
                            package_element.add("discountInfo", discountInfo);
                        } else {
                            package_element.add("discountInfo", new JsonObject());
                        }
                        result.addProperty("code", 200);
                        result.addProperty("desc", errorUtils.getErrorDesc("success.get.vas.detail", lang));
                        result.addProperty("message", errorUtils.getErrorDesc("success.get.vas.detail", lang));
                        result.add("data", package_element);
                        return ResponseEntity.ok(result);
                    }
                }
                long proc = System.currentTimeMillis() - start;
                log.info("getDataDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|ExecuteTime|" + proc);
            } else {
                jsonObject = new JsonObject();
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", "201_S", lang));
                jsonObject.add("data", new JsonObject());
                long proc = System.currentTimeMillis() - start;
                log.info("getDataDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|ExecuteTime|" + proc);
            }
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            log.error("getDataDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/otp")
    @ResponseBody
    public ResponseEntity<?> getOtp(HttpServletRequest request,
                                    @RequestParam("transactionId") String transactionId,
                                    @RequestParam("transType") String transType,
                                    @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("getOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|transType|" + transType + "|Lang|" + lang + "|START");
            // check number of request otp
            long number_of_request = redisService.getRedisUICluster().opsForValue().increment(transactionId);
            if (number_of_request > 5) {
                redisService.getRedisUICluster().delete(transactionId);
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "201_OTP", lang));
                jsonObject.addProperty("errorCode", "EXCEED_OTP");
                jsonObject.add("data", new JsonObject());
                log.error("getOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Exceeded");
                return ResponseEntity.ok(jsonObject);
            }
            jsonObject = selfCareService.sendOtp(msisdn, transactionId, lang, transType);
            long proc = System.currentTimeMillis() - start;
            log.info("getOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|transType|" + transType + "|Lang|" + lang + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("getOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|transType|" + transType + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
        }
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/autorenew")
    @ResponseBody
    public ResponseEntity<?> onOffAutorenew(HttpServletRequest request,
                                            @RequestParam("serviceCode") String serviceCode,
                                            @RequestParam("packageCode") String packageCode,
                                            @RequestParam("serviceType") String serviceType,
                                            @RequestParam("autoRenew") int autoRenew,
                                            @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("onOffAutorenew|Msisdn|" + msisdn + "|serviceCode|" + serviceCode + "|packageCode|" + packageCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "lang" + lang + "|START");
            jsonObject = selfCareService.onOffAutorenew(msisdn, serviceCode, packageCode, serviceType, autoRenew, lang);
            long proc = System.currentTimeMillis() - start;
            log.info("onOffAutorenew|Msisdn|" + msisdn + "|serviceCode|" + serviceCode + "|packageCode|" + packageCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "lang" + lang + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("onOffAutorenew|Msisdn|" + msisdn + "|serviceCode|" + serviceCode + "|packageCode|" + packageCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "lang" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/vas/info/v2")
    @ResponseBody
    public ResponseEntity<?> getVasDetailV2(HttpServletRequest request,
                                            @RequestParam("serviceId") String serviceId,
                                            @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            log.info("getVasDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|START");
            jsonObject = selfCareService.getVasDetail(lang, serviceId, msisdn);
            if (jsonObject != null) {
                String success = jsonObject.get("success").getAsString();
                if (success.equals("true")) {
                    JsonObject pack = jsonObject.get("data").getAsJsonObject();
                    JsonObject package_element = new JsonObject();
                    package_element.addProperty("groupid", "2");
                    package_element.addProperty("vasType", pack.get("groupType").getAsString());
                    package_element.addProperty("productName", pack.get("title").getAsString());
                    package_element.addProperty("vasCode", pack.get("code").getAsString());
                    package_element.addProperty("description", pack.get("fullContent").getAsString());
                    String fee = "";
//                    boolean isRegistered = false;
                    package_element.addProperty("shortCode", pack.get("id").getAsString());
                    package_element.addProperty("sortDesc", pack.get("shortContent").getAsString());
                    package_element.addProperty("pathImageShow", (pack.has("iconUrl") && !pack.get("iconUrl").isJsonNull()) ? pack.get("iconUrl").getAsString() : "");
//                    package_element.addProperty("isRegistered", isRegistered);
                    if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
                        JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
                        package_element.add("discountInfo", discountInfo);
                    } else {
                        package_element.add("discountInfo", new JsonObject());
                    }
                    package_element.addProperty("regType", pack.get("regType").getAsString());
                    package_element.addProperty("priority", "1");
                    package_element.addProperty("promotion", "1");
                    JsonArray packages = pack.get("packages").getAsJsonArray();
                    JsonArray new_packages = new JsonArray();
                    for (int i = 0; i < packages.size(); i++) {
                        JsonObject package_ = packages.get(i).getAsJsonObject();
                        JsonObject new_package_ = new JsonObject();
                        boolean isRegistered = false;
                        if (package_.has("registered") && !package_.get("registered").isJsonNull()){
                            isRegistered = package_.get("registered").getAsBoolean();
                        }
                        new_package_.addProperty("productName", package_.get("title").getAsString());
                        new_package_.addProperty("vasCode", package_.get("code").getAsString());
                        new_package_.addProperty("isRegistered", isRegistered);
                        new_package_.addProperty("fee", package_.get("price").getAsString());
                        String extraInfo = "";
                        if (package_.has("extraInfo") && !package_.get("extraInfo").isJsonNull()) {
                            extraInfo = package_.get("extraInfo").getAsString();
                        }
                        new_package_.addProperty("extraInfo", extraInfo);
                        new_packages.add(new_package_);
                    }
                    package_element.add("packages", new_packages);
                    JsonObject result = new JsonObject();
                    result.addProperty("code", 200);
                    result.addProperty("desc", errorUtils.getErrorDesc("success.get.vas.detail", lang));
                    result.addProperty("message", errorUtils.getErrorDesc("success.get.vas.detail", lang));
                    result.add("data", package_element);
                    return ResponseEntity.ok(result);
                } else {
                    String errorCode = jsonObject.get("errorCode").getAsString();
                    jsonObject = new JsonObject();
                    jsonObject.addProperty("code", 201);
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", errorCode + "_S", lang));
                    jsonObject.addProperty("message", errorUtils.getErrorDesc("C", errorCode + "_S", lang));
                    jsonObject.add("data", new JsonObject());
                }
                long proc = System.currentTimeMillis() - start;
                log.info("getVasDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|ExecuteTime|" + proc);
            } else {
                jsonObject = new JsonObject();
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", "201_S", lang));
                jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "201_S", lang));
                jsonObject.add("data", new JsonObject());
                long proc = System.currentTimeMillis() - start;
                log.info("getVasDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|ExecuteTime|" + proc);
            }
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            log.error("getVasDetail|Msisdn|" + msisdn + "|Package|" + serviceId + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }
}

