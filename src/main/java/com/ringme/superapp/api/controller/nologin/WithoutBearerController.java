package com.ringme.superapp.api.controller.nologin;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dto.DataRs;
import com.ringme.superapp.api.dto.Response;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.service.LogKpiService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.service.payment.MpsPackageService;
import com.ringme.superapp.api.utils.SecurityUtil;
import com.ringme.superapp.api.validator.PaymentValidator;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Set;

@Log4j2
@RestController
@RequestMapping("/without-bearer")
public class WithoutBearerController {
    @Autowired
    MiniAppService miniAppService;

    @Autowired
    UserInfoService userInfoService;

    @Autowired
    PaymentValidator paymentValidator;
    @Autowired
    MpsPackageService mpsPackageService;
    @Autowired
    private LogKpiService logKpiService;

    @Autowired
    @Qualifier("redisTemplate")
    RedisTemplate<String, Object> redisService;

    @PostMapping("/test-notify")
    public ResponseEntity<?> testNotify(@RequestBody DataRs data) {
        log.info("Vao dayy data|{}", data);
        return ResponseEntity.ok().body("OK");
    }

    @GetMapping("/get-mps-package-by-sub")
    public ResponseEntity<?> getMpsPackageBySub(@RequestParam String sub,
                                                @RequestParam(required = false) String command) {
        if(command == null || command.isEmpty())
            command = "REGISTER";

        log.info("Vao dayy sub|{}|command|{}", sub, command);

        return ResponseEntity.ok().body(new ResponseDto("200", "Success", mpsPackageService.getMiniAppPackageBySub(sub, command)));
    }

    @GetMapping("/mini-app/clear-cache-reviewer-user")
    public ResponseEntity<?> miniAppClearReviewerUserCache(@RequestParam String msisdn) {
        log.info("/without-bearer/mini-app/clear-cache-reviewer-user msisdn|{}", msisdn);
        userInfoService.clearCacheReviewUser(msisdn);
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mini-app/clear-cache-partner")
    public ResponseEntity<?> miniAppClearPartnerCache(@RequestParam int partnerId) {
        log.info("/without-bearer/mini-app/clear-cache-partner partnerId|{}", partnerId);
        miniAppService.clearPartnerCache(partnerId);
        miniAppService.clearAppCache();
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mini-app/clear-cache-domain")
    public ResponseEntity<?> miniAppClearDomainCache(@RequestParam int partnerId) {
        log.info("/without-bearer/mini-app/clear-cache-domain partnerId|{}", partnerId);
        miniAppService.clearDomainCache(partnerId);
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mps-package/clear-cache")
    public ResponseEntity<?> miniAppClearDomainCache(@RequestParam String packageCode,
                                                     @RequestParam int partnerId) {
        log.info("/mps-package/clear-cache packageCode|{}|partnerId|{}", packageCode, partnerId);
        mpsPackageService.deleteCacheMiniAppPackageByCode(packageCode, partnerId);
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mps-key/clear-cache")
    public ResponseEntity<?> miniAppClearDomainCache(@RequestParam String sub) {
        log.info("/mps-key/clear-cache|{}", sub);
        mpsPackageService.deleteCacheMpsKeyBySub(sub);
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mps-package/clear-cache-sub")
    public ResponseEntity<?> mpsPackageClearCacheBySub(@RequestParam String sub,
                                                       @RequestParam String command) {
        log.info("/mps-package/clear-cache-sub sub|{}|command|{}", sub, command);
        mpsPackageService.deleteCacheMpsPackageBySub(sub, command);
        return ResponseEntity.ok().body("");
    }

    @GetMapping("/mini-app/clear-cache-mini-app")
    public ResponseEntity<?> miniAppClearAppCache() {
        log.info("/without-bearer/mini-app/clear-cache-mini-app");
        miniAppService.clearAppCache();
        miniAppService.clearAllCacheMiniapp();
        userInfoService.clearAllCacheReviewUser();
        mpsPackageService.deleteAllCacheMiniAppPackage();
        mpsPackageService.deleteAllCacheMpsKey();
        miniAppService.clearAllCachePartner();
        return ResponseEntity.ok().body("");
    }

    @PostMapping("/mini-app/sso")
    public ResponseEntity<?> sso(@RequestParam(name = "pid") String partnerId,
                                 @RequestParam(name = "saUser") String msisdn,
                                 @RequestParam(name = "saToken") String saToken,
                                 @RequestParam(name = "ts") long timestamp,
                                 @RequestParam(name = "sec") String sec
    ) {
        Partner partner = miniAppService.getPartnerById(Integer.parseInt(partnerId));
        if (!paymentValidator.validatePartnerIsActive(partner)) {
            log.error("partner is inactive, msisdn|{}|partner|{}|timestamp|{}|sec|{}|saToken|{}", msisdn, partner, timestamp, sec, saToken);
            return ResponseEntity.ok().body(ResponseDto.builder().code("502").message("Partner is inactive").build());
        }
        if (!miniAppService.validatePartnerSignatureSso(msisdn, partner, saToken, timestamp, sec)) {
            log.error("Signature invalid, msisdn|{}|partner|{}|timestamp|{}|sec|{}|saToken|{}", msisdn, partner, timestamp, sec, saToken);
            return ResponseEntity.ok().body(ResponseDto.builder().code("401").message("Signature invalid").build());
        }
        User user = userInfoService.getUserInfo(msisdn);
        if (user == null) {
            log.error("User not found, msisdn|{}|partner|{}|timestamp|{}|sec|{}|saToken|{}|user|{}", msisdn, partner, timestamp, sec, saToken, user);
            return ResponseEntity.ok().body(ResponseDto.builder().code("508").message("User not found").build());
        }
        if (!miniAppService.validateSaToken(saToken, partner.getToken())) {
            log.error("Sa token invalid, msisdn|{}|partner|{}|timestamp|{}|sec|{}|saToken|{}|user|{}", msisdn, partner, timestamp, sec, saToken, user);
            return ResponseEntity.ok().body(ResponseDto.builder().code("509").message("Sa token invalid").build());
        }

        log.info("Success msisdn|{}|partnerId|{}", msisdn, partnerId);
        return ResponseEntity.ok().body(ResponseDto.builder().code("200").message("Success").build());
    }

    @PostMapping("/mini-app/check-user")
    public ResponseEntity<?> checkUserToken(@RequestParam(name = "pid") int partnerId, @RequestParam(name = "token") String token,
                                            HttpServletRequest httpServletRequest) {
        Partner partner = miniAppService.getPartnerById(partnerId);
        JsonObject object = new JsonObject();
        if (partner == null) {
            log.warn("partner-id: {} ==> not found partner", partnerId);
            object.addProperty("code", 404);
            object.addProperty("message", "Not found partner");
            return ResponseEntity.badRequest().body(object);
        }
        SecurityUtil.validateToken(token, partner.getToken());
        object.addProperty("code", 200);
        object.addProperty("message", "Valid");
        return ResponseEntity.ok().body(object);
    }

    @PostMapping("/clear-log-kpi")
    public ResponseEntity<?> clearLogKPI(@RequestParam("security") String security) {
        if (!security.equals("upuqWcrKmOYUdE6JZret")){
            return ResponseEntity.badRequest().body("NOK");
        }
        logKpiService.clearLogDaily();
        return ResponseEntity.ok("OK");
    }

    @PostMapping("/mini-app/callback-partner-again-by-payment-error")
    public ResponseEntity<?> callbackParnerAgainByPaymentError(@RequestParam String dateStart,
                                                               @RequestParam String dateEnd) {
        log.info("dateStart|{}|dateEnd|{}", dateStart, dateEnd);
        long startTime = System.currentTimeMillis();

        miniAppService.callbackParnerAgainByPaymentError(dateStart, dateEnd);

        log.info("Success dateStart: {}, dateEnd: {}, execute: {}", dateStart, dateEnd, System.currentTimeMillis() - startTime);
        return ResponseEntity.ok().body(new ResponseDto("200", "Success"));
    }

    @PostMapping(value = "/all")
    public ResponseEntity<?> all() {
        log.info("");
        Set<String> keys = redisService.keys("*");
        if (keys != null && !keys.isEmpty())
            redisService.delete(keys);
        return ResponseEntity.ok(new Response(200, "success"));
    }

    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker-sticky'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker-del-col'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker:' + #stickerId")
    })
    @PostMapping(value = "/clear-cache/sticker")
    public ResponseEntity<?> clearCacheSticker(@RequestParam long stickerId) {
        return ResponseEntity.ok(new Response(200, "success"));
    }
}
