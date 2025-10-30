package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.dao.mysql.LumicashDao;
import com.ringme.superapp.api.dao.mysql.entity.LumicashUser;
import com.ringme.superapp.api.enums.OTPKey;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.LumicashService;
import com.ringme.superapp.api.service.OtpService;
import com.ringme.superapp.api.utils.ErrorUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/lumicash")
@Log4j2
public class LumicashController {
    @Autowired
    private LumicashService lumicashService;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private LumicashDao lumicashDao;
    @Autowired
    AuthenticationService authService;
    @Autowired
    OtpService otpService;

    @PostMapping("/otp")
    @ResponseBody
    public ResponseEntity<?> getOTP(HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);

        if(otpService.countNumberOfOtp(OTPKey.LUMICASH_GET_OTP) > 5) {
            log.warn("Get a lot of otp| msisdn={}", msisdn);
            jsonObject.addProperty("ResponseCode", "555");
            jsonObject.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", 999, "end"));
            return ResponseEntity.ok(jsonObject);
        }

        try {
            jsonObject = lumicashService.getOtp(msisdn);
            return ResponseEntity.ok(jsonObject);
        } catch (Exception e) {
            log.error("getOTP|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("ResponseCode", "999");
            jsonObject.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", 999, "end"));
            return ResponseEntity.ok(jsonObject);
        }
    }

    @PostMapping("/linkAccount")
    @ResponseBody
    public ResponseEntity<?> linkAccount(HttpServletRequest request,
                                         @RequestParam("otp") String otp,
                                         @RequestParam(value = "type", required = false, defaultValue = "1") int type,
                                         @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                         @RequestParam(required = false, value = "timestamp") Long timestamp,
                                         @RequestParam(required = false, value = "security") String security,
                                         @RequestHeader java.util.Map<String, String> headers) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);

        if(otpService.countNumberOfOtp(OTPKey.LUMICASH_lINK_ACCOUNT) > 5) {
            log.warn("Link account a lot of otp| msisdn={}", msisdn);
            jsonObject.addProperty("ResponseCode", "555");
            jsonObject.addProperty("ResponseMessage", errorUtils.getErrorDesc("R", 999, "end"));
            return ResponseEntity.ok(jsonObject);
        }

        try {
            String type_error = "_LA";
            if (type == 2) {
                type_error = "_DA";
            }
            log.info("REQ msisdn: " + msisdn + ", otp: " + otp + ",  type:" + type + ", lang:" + language);
            msisdn = msisdn.replaceFirst("\\+", "");
            int is_link = lumicashService.checkLinkAccount(msisdn);
            log.info("msisdn: " + msisdn + ", is_link: " + is_link);
            if (is_link == 1 && type == 1) {
                String message = errorUtils.getErrorDesc("C", "04_LA", language);
                log.info("END msisdn: " + msisdn + ", otp: " + otp + ", is_link: " + is_link + ", message: " + message);
                jsonObject.addProperty("code", 202);
                jsonObject.addProperty("desc", message);
                return ResponseEntity.ok(jsonObject);
            }
            if (is_link == 0 && type == 2) {
                String message = errorUtils.getErrorDesc("C", "08_LA", language);
                log.info("END msisdn: " + msisdn + ", otp: " + otp + ", is_link: " + is_link + ", message: " + message);
                jsonObject.addProperty("code", 202);
                jsonObject.addProperty("desc", message);
                return ResponseEntity.ok(jsonObject);
            }
            JsonObject linkAccount = lumicashService.linkAccount(msisdn, otp, type, language);
            String code = linkAccount.get("ResponseCode").getAsString();
            if (code.equals("01")) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("error.desc.01" + type_error, language));
            } else if (code.equals("04")) {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", code + type_error, language));
            } else {
                jsonObject.addProperty("code", 203);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("C", code + type_error, language));
            }
            log.info("END msisdn: " + msisdn + ", otp: " + otp + ", successful");
        } catch (Exception e) {
            log.info("END msisdn: " + msisdn + ", otp: " + otp + ", exception:" + e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, language));
        }
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/getAccount")
    @ResponseBody
    public ResponseEntity<?> getAccount(HttpServletRequest request,
                                        @RequestParam(value = "language", required = false, defaultValue = "rn") String language) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = lumicashService.getAccount(msisdn, language);
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/getBalance")
    @ResponseBody
    public ResponseEntity<?> getBalance(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = lumicashService.getBalance(msisdn);
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/account-info")
    @ResponseBody
    public ResponseEntity<?> getAccountInfo(HttpServletRequest request,
                                            @RequestParam("roleId") String roleId,
                                            @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                            @RequestParam(required = false, value = "timestamp") Long timestamp,
                                            @RequestParam(required = false, value = "security") String security,
                                            @RequestHeader java.util.Map<String, String> headers) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        log.info("getAccountInfo|Msisdn|" + msisdn + "|RoleId|" + roleId + "|START");
        try {
            msisdn = msisdn.replaceFirst("\\+", "");
            JsonObject account = lumicashService.getAccount(msisdn, language);
            String responseCode = account.get("ResponseCode").getAsString();
            if (responseCode.equals("01")) {
                String response_ = account.get("ResponseMessage").getAsString();
                JsonObject responseMessage = JsonParser.parseString(response_).getAsJsonObject();
                JsonObject balance = lumicashService.getBalance(msisdn);
                String balanceString = balance.get("Balance").getAsString().replace(",", "");
                log.info("DEBUG|balanceString|" + balanceString);
                double balanceD = Double.parseDouble(balanceString);
                String balance_ = String.format("%.2f", balanceD);
                JsonObject result = new JsonObject();
                result.addProperty("accountId", responseMessage.get("accountId").getAsString());
                result.addProperty("fullName", responseMessage.get("accountName").getAsString());
                String birthday = "";
                if (responseMessage.has("birthday")) {
                    birthday = responseMessage.get("birthday").getAsString();
                }
                String gender = "";
                if (responseMessage.has("gender")) {
                    gender = responseMessage.get("gender").getAsString();
                }
                String language_ = "";
                if (responseMessage.has("language")) {
                    language_ = responseMessage.get("").getAsString();
                }
                String paperType = "";
                if (responseMessage.has("paperType")) {
                    paperType = responseMessage.get("paperType").getAsString();
                }
                String paperNumber = "";
                if (responseMessage.has("paperNumber")) {
                    paperNumber = responseMessage.get("paperNumber").getAsString();
                }
                String issuedDate = "";
                if (responseMessage.has("issuedDate")) {
                    issuedDate = responseMessage.get("issuedDate").getAsString();
                }
                String expiredDate = "";
                if (responseMessage.has("expiredDate")) {
                    expiredDate = responseMessage.get("expiredDate").getAsString();
                }
                String createdDate = "";
                if (responseMessage.has("createdDate")) {
                    createdDate = responseMessage.get("createdDate").getAsString();
                }
                int status = 1;
                if (responseMessage.has("status")) {
                    status = responseMessage.get("status").getAsInt();
                }
                String pan = "";
                if (responseMessage.has("pan")) {
                    pan = responseMessage.get("pan").getAsString();
                }
                result.addProperty("birthday", birthday);
                result.addProperty("gender", gender);
                result.addProperty("language", language_);
                result.addProperty("paperType", paperType);
                result.addProperty("paperNumber", paperNumber);
                result.addProperty("issuedDate", issuedDate);
                result.addProperty("expiredDate", expiredDate);
                result.addProperty("createdDate", createdDate);
                result.addProperty("status", status);
                result.addProperty("balance", balance_);
                result.addProperty("pan", pan);
                // check tk da lien ket chua
                int is_link = lumicashService.checkLinkAccount(msisdn);
                result.addProperty("is_link", is_link);
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "success");
                jsonObject.add("result", result);
            } else {
                jsonObject.addProperty("code", Integer.valueOf(responseCode));
                jsonObject.addProperty("message", account.get("ResponseMessage").getAsString());
                jsonObject.add("result", new JsonObject());
            }
        } catch (Exception e) {
            log.error("getAccountInfo|Msisdn|" + msisdn + "|RoleId|" + roleId + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Lumitel Service error, please try again later.");
            jsonObject.add("result", new JsonObject());
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getAccountInfo|Msisdn|" + msisdn + "|RoleId|" + roleId + "|ExecuteTime|" + proc);
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/getMiniStatement")
    @ResponseBody
    public ResponseEntity<?> getMiniStatement(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        msisdn = msisdn.replaceFirst("\\+", "");
        JsonObject jsonObject = lumicashService.getMiniStatement(msisdn);
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/get/history")
    @ResponseBody
    public ResponseEntity<?> getHistory(HttpServletRequest request,
                                        @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            msisdn = msisdn.replaceFirst("\\+", "");
            JsonObject result = lumicashService.getMiniStatement(msisdn);
            String responseCode = result.get("ResponseCode").getAsString();
            if (responseCode.equals("01")) {
                String ResponseMessage_String = result.get("ResponseMessage").getAsString();
                JsonArray jsonElements = JsonParser.parseString(ResponseMessage_String).getAsJsonArray();
                for (int i = 0; i < jsonElements.size(); i++) {
                    String created_at = jsonElements.get(i).getAsJsonObject().get("CreatedDate").getAsString();
                    long timestamp = getTimestamp(created_at);
                    jsonElements.get(i).getAsJsonObject().addProperty("CreatedDate", timestamp);
                }
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("success.get.ministatement", lang));
                jsonObject.add("data", jsonElements);
            } else {
                jsonObject.addProperty("code", responseCode);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("C", responseCode + "_W", lang));
                jsonObject.add("data", new JsonArray());
            }
        } catch (Exception e) {
            log.error("getHistory|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonArray());
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/jwt/decode")
    public ResponseEntity<?> getJwtDecode(@RequestParam("token") String token) {
        return ResponseEntity.ok(lumicashService.jwtDecode(token));
    }

    @PostMapping("/payment/one-step")
    @ResponseBody
    public ResponseEntity<?> paymentOneStep(HttpServletRequest request,
                                            @RequestParam("to_msisdn") String to_msisdn,
                                            @RequestParam("amount") String amount,
                                            @RequestParam("trans_type") String trans_type,
                                            @RequestParam("desc") String desc,
                                            @RequestParam("otp") String otp,
                                            @RequestParam("transactionId") String transactionId) {
        JsonObject jsonObject = new JsonObject();
        String from_msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            jsonObject = lumicashService.paymentOneStep(transactionId, from_msisdn, to_msisdn, amount, trans_type, desc, otp, "en");
        } catch (Exception e) {
            log.error("paymentOneStep|From|" + from_msisdn + "|To|" + to_msisdn + "|Amount|" + amount + "|TransType|" + trans_type + "|Desc|" + desc + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/getConfig")
    @ResponseBody
    public ResponseEntity<?> getDiscount(HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            msisdn = msisdn.replaceFirst("\\+", "");
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", new Gson().toJsonTree(lumicashService.getListConfig()));
        } catch (Exception e) {
            log.error("getDiscount|Msisdn|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "fail");
            jsonObject.add("data", new JsonArray());
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/reload-config")
    @ResponseBody
    public ResponseEntity<?> reloadConfig(@RequestParam("security") String security) {
        JsonObject jsonObject = new JsonObject();
        try {
            lumicashService.loadConfig();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
        } catch (Exception e) {
            log.error("getDiscount|Msisdn|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    private long getTimestamp(String time) {
        String timestampString = time.replaceAll("Date\\((\\d+).*\\)", "$1");
        timestampString = timestampString.replaceAll("[^0-9]", "");
        // Chuyển đổi chuỗi thành long
        long timestamp = Long.parseLong(timestampString);
        return timestamp;
    }

    public static void main(String[] args) {
        String b = "Date(1723198562000+0200)";
        // Sử dụng biểu thức chính quy để lấy giá trị timestamp
        String timestampString = b.replaceAll("Date\\((\\d+).*\\)", "$1");

        // Chuyển đổi chuỗi thành long
        long timestamp = Long.parseLong(timestampString);

        System.out.println(timestamp); // Kết quả sẽ là 1723198562000
    }

    @GetMapping("/test/cache/put")
    @ResponseBody
    public ResponseEntity<?> testCachePut(@RequestParam("value") int value,
                                          HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        lumicashService.testCachePut(msisdn, value);
        return ResponseEntity.ok("");
    }

    @GetMapping("/linkAccount/check")
    @ResponseBody
    public ResponseEntity<?> checkLinkAccount(HttpServletRequest request,
                                              @RequestParam(value = "language", required = false, defaultValue = "rn") String lang) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("REQ msisdn: " + msisdn + ", lang|" + lang);
            msisdn = msisdn.replaceFirst("\\+", "");
            int is_link = lumicashService.checkLinkAccount(msisdn);
            boolean has_account = false;
            boolean check_link = false;
            String desc = "";
            if (is_link == 1) {
                // da link account
                check_link = true;
                desc = errorUtils.getErrorDesc("success.check.link.account", lang);
            } else if (is_link == 0) {
                // chua link account
                // check xem da co tai khoan chua
                LumicashUser lumicashUser = lumicashDao.getLumicashUser(msisdn);
                if (lumicashUser != null
                        && lumicashUser.getAccountId() != null
                ) {
                    // da luu tai khoan xuong db
                    has_account = true;
                    desc = errorUtils.getErrorDesc("error.check.link.account.01", lang);
                } else {
                    desc = errorUtils.getErrorDesc("error.check.link.account.02", lang);
                    // goi api lumicash lay thong tin
                    JsonObject getAccount = lumicashService.getAccount(msisdn, lang);
                    String responseCode = getAccount.get("ResponseCode").getAsString();
                    if (responseCode.equals("01")) {
                        // da co tai khoan
                        desc = errorUtils.getErrorDesc("error.check.link.account.01", lang);
                        has_account = true;
                        // luu xuong db
                        lumicashService.saveAccount(getAccount, msisdn);
                    }
                }
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", desc);
            jsonObject.addProperty("is_link", check_link);
            jsonObject.addProperty("has_account", has_account);
            long proc = System.currentTimeMillis() - start;
            log.info("checkLinkAccount|Msisdn|" + msisdn + "|Is_Link|" + check_link + "|Has_Account|" + has_account + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("checkLinkAccount|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("is_link", false);
            jsonObject.addProperty("has_account", false);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/hotfix/lumicash")
    @ResponseBody
    public ResponseEntity<?> hotfixLumicashUser() {
        try {
            List<String> list = lumicashDao.getErrorLumicashUser();
            for (String s : list) {
                String idNumber = lumicashService.getIdNumber(s, "rn");
                if (idNumber != null) {
                    lumicashService.updateIdNumberLumicash(s, idNumber);
                } else {
                    log.info("hotfixLumicashUser|Msisdn|" + s + "|IdNumber NULL");
                }
            }
        } catch (Exception e) {
            log.error("hotfixLumicashUser|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok("OK");
    }
}
