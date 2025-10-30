package com.ringme.superapp.api.controller.payment;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.service.payment.MpsPackageService;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import com.ringme.superapp.api.validator.PaymentValidator;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.constraints.NotNull;
import java.net.URLEncoder;
import java.util.Calendar;
import java.util.List;
import java.util.UUID;

@RestController
@Log4j2
public class MiniAppController {
    @Autowired
    UserInfoService userInfoService;

    @Autowired
    AuthenticationService authService;

    @Autowired
    PaymentValidator paymentValidator;

    @Autowired
    MiniAppService miniAppService;

    @Autowired
    MpsPackageService mpsPackageService;

    @Autowired
    PaymentRequestService paymentRequestService;

    @Autowired
    AppConfig appConfig;

    @GetMapping(value = "/get-miniapp-by-id")
    @ResponseBody
    public ResponseEntity<?> getMiniAppById(
            @RequestParam("id") @NotNull int id) {
        log.info("id|{}", id);
        MiniApp miniApp = miniAppService.getMiniAppById(id);
        if (!paymentValidator.validateMiniAppIsApprove(miniApp))
            return ResponseEntity.ok(new ResponseDto("400", "Not found mini app", null));

        return ResponseEntity.ok(new ResponseDto("200", "Success", miniApp));
    }

    //Thực hiện truy cập MiniApp thông qua link.
    //TODO: update noi dung thong bao khi loi
    @GetMapping(value = "/open-miniapp")
    @ResponseBody
    public ResponseEntity<?> getOpenMiniApp(
            @RequestParam("url") @NotNull String serviceUrl,
            @RequestParam("pId") @NotNull Integer partnerId,
            @RequestParam("timestamp") long timestamp,
            HttpServletRequest request) throws Exception {
        JsonObject jsonObject = new JsonObject();

        Partner partner = miniAppService.getPartnerById(partnerId);
        if (partner == null) {
            log.warn("Not found a active partner: {}", partnerId);
            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "Not found a active partner of this service. Pls contact to administrator");
            return ResponseEntity.ok().body(jsonObject);
        }

        String msisdn = authService.getUserNameFromHttpRequest(request);
        Long start = System.currentTimeMillis();
//        log.info("msisdn: {}, partnerId: {}, mini-app-id: {}, timestamp: {}, url: {}", msisdn, partnerId, serviceId, timestamp, serviceUrl);
//        // mã hóa bằng key của superapp
        String encryptedUser = RSAEncryptUtil.encryptAES(msisdn, CacheKey.KEY);
//
        User user = userInfoService.getUserInfo(msisdn);
//
        JsonObject value = new JsonObject();
        value.addProperty("uid", encryptedUser);
        value.addProperty("name", user.getName());
        value.addProperty("birthday", user.getBirthdayString());
        value.addProperty("gender", String.valueOf(user.getGender()));
        value.addProperty("avatar", user.getLavatar());
        value.addProperty("timestamp", String.valueOf(timestamp));

        // mã hóa bằng partnerToken của partner

        log.info("value: {}", value.toString());
        log.info("partnerToken: " + partner.getToken());
        String data = RSAEncryptUtil.encryptAES(value.toString(), partner.getToken());

//        String dataDecrypt = RSAEncryptUtil.decryptAES(data, partner.getToken());
//        log.info("dataDecrypt: " + dataDecrypt);

        //make link
        String url = serviceUrl;

        Long stop = System.currentTimeMillis();
        long time = stop - start;
        log.info("msisdn: {}, url=[{}]|executeTime: {}", msisdn, url, time);

        jsonObject.addProperty("code", 200);
        jsonObject.addProperty("message", "success");
        jsonObject.addProperty("url", url);

        return ResponseEntity.ok().body(jsonObject);

    }

    @PostMapping("/charging-service/get-payment-url")
    public ResponseEntity<?> getPaymentUrl(@RequestParam(name = "saUser") String msisdn,
                                           @RequestParam(name = "partnerId") int partnerId,
                                           @RequestParam(name = "appId") int appId,
                                           @RequestParam(name = "transaction") String transaction,
                                           @RequestParam(name = "type") String type,
                                           @RequestParam(name = "package") String pkgCode,
                                           @RequestParam(name = "amount") String strAmount,
                                           @RequestParam(name = "language", required = false) String language,
                                           @RequestParam(name = "ts") long timestamp,
                                           @RequestParam(name = "action", required = false) String action,
                                           @RequestParam(name = "signature") String signature,
                                           @RequestParam(name = "displayLayout", required = false) Integer displayLayout,
                                           HttpServletRequest httpServletRequest
    ) {
        try {
            log.info("saUser|{}|partnerId|{}|appId|{}|transaction|{}|type|{}|package|{}|amount|{}|ts|{}|action|{}|signature|{}|displayLayout|{}|language|{}",
                    msisdn, partnerId, appId, transaction, type, pkgCode, strAmount, timestamp, action, signature, displayLayout, language);

            if (!paymentValidator.validateAction(action)) {
                log.error("Action invalid saUser|{}|partnerId|{}|transaction|{}|action|{}", msisdn, partnerId, transaction, action);
                return ResponseEntity.ok().body(ResponseDto.builder().code("600").message("Action invalid").build());
            }

            Partner partner = miniAppService.getPartnerById(partnerId);
            MiniApp miniApp = miniAppService.getMiniAppById(appId);
            if (partner == null) {
                log.error("partner is null saUser|{}|transaction|{}", msisdn, transaction);
                return ResponseEntity.ok().body(ResponseDto.builder().code("502").message("Partner is inactive").build());
            }

            String authorization = httpServletRequest.getHeader(HttpHeaders.AUTHORIZATION);
            String saToken = authorization.split(" ")[1].trim();

            if (!miniAppService.validateSaToken(saToken, partner.getToken())) {
                log.error("Sa token invalid, msisdn|{}|transaction|{}|saToken|{}", msisdn, transaction, saToken);
                return ResponseEntity.ok().body(ResponseDto.builder().code("498").message("Sa token expired").build());
            }

            String msisdnToken = authService.getUserNameFromPaymentHttpRequest(httpServletRequest, partner.getToken());
            if (msisdnToken == null || !msisdnToken.equals(msisdn)) {
                log.error("msisdn invalid, msisdn|{}|transaction|{}|msisdnToken|{}", msisdn, transaction, msisdnToken);
                return ResponseEntity.ok().body(ResponseDto.builder().code("601").message("Msisdn invalid").build());
            }

            if (!paymentValidator.validateMiniAppIsApprove(miniApp)) {
                log.error("Mini app is inactive msisdn|{}|transaction|{}|miniApp|{}", msisdn, transaction, miniApp);
                return ResponseEntity.ok().body(ResponseDto.builder().code("507").message("Mini app is inactive").build());
            }
            if (!paymentValidator.validateTimestamp(timestamp, 5 * 60 * 1000)) {
                log.error("Timestamp must be less than 5 minutes ago|msisdn|{}|transaction|{}", msisdn, transaction);
                return ResponseEntity.ok().body(ResponseDto.builder().code("501").message("Timestamp must be less than 5 minutes").build());
            }
            MpsPackage pakage = mpsPackageService.getMiniAppPackageByCode(pkgCode, partnerId);
            double amount = Double.parseDouble(strAmount);
            String packageType = String.valueOf(pakage.getType());

            if (pakage == null || amount != pakage.getPrice() || !type.equals(packageType)
                    || !paymentValidator.validateMpsPackageBelongPartnerIsActive(pakage, partner.getId())
                    || !paymentValidator.validatePackageBelongMiniapp(pakage, appId)) {
                log.error("Mps Package invalid msisdn|{}|transaction|{}|pakage|{}|amount|{}|type|{}|appId|{}|partner|{}",
                        msisdn, transaction, pakage, amount, type, appId, partner);
                return ResponseEntity.ok().body(ResponseDto.builder().code("504").message("Mps Package invalid").build());
            }
            if (!miniAppService.validatePartnerSignature(msisdn, partner, String.valueOf(appId), transaction, packageType, pkgCode, strAmount, timestamp, signature))
                return ResponseEntity.ok().body(ResponseDto.builder().code("401").message("Signature invalid").build());

            JsonObject jsonData = new JsonObject();

            jsonData.addProperty("uid", RSAEncryptUtil.encryptAES(msisdn, CacheKey.KEY));
            jsonData.addProperty("appid", appId);
            jsonData.addProperty("type", type);
            jsonData.addProperty("pkg", pkgCode);
            jsonData.addProperty("amount", amount);
            jsonData.addProperty("language", language);
            jsonData.addProperty("action", mpsPackageService.actionHandler(action));
            jsonData.addProperty("sub", pakage.getSub());
            jsonData.addProperty("displayLayout", displayLayout);
            jsonData.addProperty("pid", partnerId);

            if (transaction.isEmpty())
                jsonData.addProperty("tid", String.valueOf(System.currentTimeMillis()));
            else
                jsonData.addProperty("tid", transaction);

            jsonData.addProperty("t", String.valueOf(System.currentTimeMillis())); //  + 120000
            String data = RSAEncryptUtil.encryptAES(jsonData.toString(), paymentRequestService.getKeyAES(partner.getToken()));
            String url = appConfig.getDomainAndContextPath() + "/charging-service?pid=" + URLEncoder.encode(partner.getId().toString(), "UTF-8") + "&data=" + URLEncoder.encode(data, "UTF-8");
            log.info("SUCCESS msisdn|{}|transaction|{}|url|{}", msisdn, transaction, url);
            return ResponseEntity.ok().body(ResponseDto.builder().code("200").message("Success").data(url).build());
        } catch (Exception e) {
            log.error("ERROR msisdn|{}|transaction|{}|{}", msisdn, transaction, e.getMessage(), e);
        }
        return ResponseEntity.ok().body(ResponseDto.builder().code("500").message("System error").build());
    }

    @PostMapping("/mini-app/check-domain")
    public ResponseEntity<?> checkMiniAppDomain(@RequestParam(name = "domain") String domain,
                                                @RequestParam(name = "pid") int partnerId,
                                                @RequestParam(name = "type", required = false) String type,
                                                HttpServletRequest httpServletRequest) throws Exception {
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
        log.info("domain|{}|pid|{}|msisdn|{}", domain, partnerId, msisdn);
        List<String> domains = miniAppService.getDomainByPartnerId(partnerId);
        Partner partner = miniAppService.getPartnerById(partnerId);
        JsonObject object = new JsonObject();
        Calendar cal = Calendar.getInstance();
        if(type != null && type.equalsIgnoreCase("web"))
            cal.add(Calendar.DATE, 1);
        else
            cal.add(Calendar.MINUTE, 5);

        String token = JWT.create()
                .withSubject(msisdn)
                .withClaim("userid", msisdn)
                .withClaim("domain", domain)
                .withClaim("pid", partnerId)
                .withExpiresAt(cal.getTime())
                .sign(Algorithm.HMAC256(partner.getToken() + appConfig.getSecPaymentKey()));

        if (matchDomain(domains, domain)) {
            object.addProperty("code", 200);
            object.addProperty("userid", msisdn);
            object.addProperty("token", token);
            object.addProperty("message", "Valid");
            log.info("SUCCESS object|{}", object);
            return ResponseEntity.ok().body(object);
        }

        log.warn("msisdn: {}, partner-id: {}, domain: {} ==> not found", msisdn, partnerId, domain);
        object.addProperty("code", 400);
        object.addProperty("message", "Not found your domain");
        return ResponseEntity.badRequest().body(object);
    }

    @GetMapping("/mini-app/get-token")
    public ResponseEntity<?> getMiniAppToken(@RequestParam(name = "domain") String domain, @RequestParam(name = "pid") int partnerId,
                                             @RequestParam(name = "app-id") String miniAppId,
                                             HttpServletRequest httpServletRequest) throws Exception {
        JsonObject object = new JsonObject();
        Partner partner = miniAppService.getPartnerById(partnerId);
        if (partner == null) {
            String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
            log.warn("msisdn: {}, partner-id: {}, domain: {} ==> not found partner", msisdn, partnerId, domain);
            object.addProperty("code", 404);
            object.addProperty("message", "Not found partner");
            return ResponseEntity.badRequest().body(object);
        }
        List<String> domains = miniAppService.getDomainByPartnerId(partnerId);

        if (!matchDomain(domains, domain)) {
            String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
            log.warn("msisdn: {}, partner-id: {}, domain: {} ==> not found", msisdn, partnerId, domain);
            object.addProperty("code", 401);
            object.addProperty("message", "Not found your domain");
            return ResponseEntity.badRequest().body(object);
        }

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MINUTE, 5);
        String msisdn = authService.getUserNameFromHttpRequest(httpServletRequest);
//        String encryptedUser = RSAEncryptUtil.encryptAES(msisdn, CacheKey.KEY);
        String token = JWT.create()
                .withSubject(miniAppId)
                .withClaim("userid", msisdn)
                .withClaim("domain", domain)
                .withClaim("appId", miniAppId)
                .withExpiresAt(cal.getTime())
                .sign(Algorithm.HMAC256(partner.getToken()));


        object.addProperty("code", 200);
        object.addProperty("userid", msisdn);
        object.addProperty("token", token);
        object.addProperty("message", "Successful");
        return ResponseEntity.ok().body(object);
    }

    private boolean matchDomain(List<String> listDomains, String domain) {
        AntPathMatcher antPathMatcher = new AntPathMatcher();
        return listDomains.stream().anyMatch(s -> antPathMatcher.match(s, domain));
    }

    @GetMapping("/mini-app/get-info-payment-by-package")
    public JsonObject getInfoPaymentByPackage(@RequestHeader("msisdn") String msisdn,
                                              @RequestHeader("Accept-language") String language,
                                              @RequestHeader("clientType") String clientType,
                                              @RequestHeader("revision") String revision,
                                              @RequestParam("code") String code) {
        log.info("code: {} | msisdn: {}", code, msisdn);
        JsonObject jsonObject = new JsonObject();
        try {
            MpsPackage mpsPackage = mpsPackageService.getMiniAppPackageByCode(code, language);
            if (mpsPackage != null) {
                String tailDesc = ". Please enter the OTP code sent to your %s number.";
                if (language.equals("fr")) {
                    tailDesc = ". Veuillez entrer le code OTP envoyé à votre numéro %s.";
                } else if (language.equals("rn")) {
                    tailDesc = ". Injiza kode y'OTP yoherejwe kuri nimero yawe %s.";
                }
                tailDesc = String.format(tailDesc, msisdn);

                JsonObject data = new JsonObject();
                data.addProperty("appId", mpsPackage.getAppId());
                data.addProperty("type", mpsPackage.getType());
                data.addProperty("amount", mpsPackage.getPrice());
                data.addProperty("code", code);
                data.addProperty("action", "charge");
                data.addProperty("pid", mpsPackage.getPartnerId());
                data.addProperty("tid", msisdn + "_" + UUID.randomUUID().toString() + "_" + System.currentTimeMillis());
                data.addProperty("description", mpsPackage.getDescription() + tailDesc);

                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "Success");
                jsonObject.add("data", data);
            } else {
                log.error("Package code not found | code: {} | msisdn: {}", code, msisdn);
                jsonObject.addProperty("code", 404);
                jsonObject.addProperty("message", "package code not found");
            }
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
            jsonObject.addProperty("code", 500);
            jsonObject.addProperty("message", "Error in server");
        }
        return jsonObject;
    }
}
