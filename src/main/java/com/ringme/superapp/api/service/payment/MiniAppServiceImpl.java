package com.ringme.superapp.api.service.payment;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dao.mysql.payment.MiniAppDao;
import com.ringme.superapp.api.dao.mysql.payment.PaymentLogDao;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.utils.SecurityUtil;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Set;

@Service
@Log4j2
public class MiniAppServiceImpl implements MiniAppService {
    @Autowired
    MiniAppDao miniAppDao;
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    AppConfig appConfig;
    @Autowired
    PaymentLogDao paymentLogDao;
    @Autowired
    PaymentRequestService paymentRequestService;
    @Autowired
    @Qualifier("redisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public void clearAllCacheMiniapp() {
        String pattern = "rc60m::mini-app:*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty())
            redisTemplate.delete(keys);
    }

    @Override
    public void clearAllCachePartner() {
        String pattern = "rc24h::partner:*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty())
            redisTemplate.delete(keys);
    }

    @Override
    public MiniApp getMiniAppById(Integer miniAppId) {
        return miniAppDao.getMiniAppById(miniAppId);
    }
    @Override
    public List<String> getDomainByPartnerId(int partnerId) {
        return miniAppDao.getDomainByPartnerId(partnerId);
    }

    @Override

    public Partner getPartnerById(int partnerId) {
        return miniAppDao.findById(partnerId);
    }
    @Override
    public void clearDomainCache(int partnerId) {
        miniAppDao.clearDomainCache(partnerId);
    }

    @Override
    public void clearPartnerCache(int partnerId) {
        miniAppDao.clearPartnerCache(partnerId);
    }

    @Override
    public void clearAppCache() {
        miniAppDao.clearAppCache();
    }

    @Override
    public void clearReviewerCache() {
        miniAppDao.clearReviewerCache();
    }

    @Override
    public boolean validatePartnerSignature(String msisdn, Partner partner, String appId, String transaction,
                                            String type, String pkg, String amount, long timestamp, String signature) {
        String partnerToken = null;
        String paramCheck = null;
        try {
            partnerToken = partner.getToken();
            paramCheck = msisdn + partner.getId() + appId + transaction + type + pkg + amount + timestamp + partnerToken;
            log.info("msisdn|{}|transaction|{}|paramCheck|{}", msisdn, transaction, paramCheck);
            String paramEncodeCheck = SecurityUtil.md5Encrypt(paramCheck);

            if(signature.equals(paramEncodeCheck))
                return true;
            else
                log.error("signature check failed, msisdn|{}|transaction|{}|paramCheck|{}|signature|{}|paramEncodeCheck|{}", msisdn, transaction, paramCheck, signature, paramEncodeCheck);
        } catch (Exception e) {
            log.error("Error msisdn|{}|transaction|{}|partnerToken|{}|paramCheck|{}|{}", msisdn, transaction, partnerToken, paramCheck, e.getMessage(), e);
        }
        return false;
    }

    @Override
    public boolean validatePartnerSignatureSso(String msisdn, Partner partner, String saToken, long timestamp, String signature) {
        String paramCheck = null;
        try {
            String partnerToken = partner.getToken();
            paramCheck = msisdn + saToken + timestamp + partnerToken;
            log.info("msisdn|{}|paramCheck|{}", msisdn, paramCheck);
            String paramEncodeCheck = SecurityUtil.md5Encrypt(paramCheck);

            if(signature.equals(paramEncodeCheck))
                return true;
        } catch (Exception e) {
            log.error("Error msisdn|{}|paramCheck|{}|{}", msisdn, paramCheck, e.getMessage(), e);
        }
        return false;
    }

    @Override
    public boolean validateSaToken(String saToken, String partnerToken) {
        try {
            SecurityUtil.validateJWT(saToken, partnerToken + appConfig.getSecPaymentKey());
            return true;
        } catch (JWTVerificationException jwt) {
            log.error("Error 403 saToken invalid|{}", jwt.getMessage(), jwt);
        }
        return false;
    }

    @Override
    public void deductAmountByAppId(String transactionId, int appId, double amount) {
        miniAppDao.deductAmountByAppId(appId, BigDecimal.valueOf(amount), transactionId);
        miniAppDao.deleteCacheMiniAppByAppId(appId);
    }

    @Override
    public void callbackParnerAgainByPaymentError(String dateStart, String dateEnd) {
        try {
            List<PaymentLog> list = paymentLogDao.getPaymentLogCallPartnerErrorByDate(dateStart, dateEnd);
            log.info("dateStart: {}, dateEnd: {}, list size: {}", dateStart, dateEnd, list.size());

            for (PaymentLog paymentLog : list) {
                Partner partner = miniAppDao.findById(paymentLog.getPartnerId());
                MiniApp miniApp = miniAppDao.getMiniAppById(paymentLog.getMiniAppId());

                paymentRequestService.callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);
            }
        } catch (Exception e) {
            log.error("Error callback partner again error|{}", e.getMessage(), e);
        }
    }
}
