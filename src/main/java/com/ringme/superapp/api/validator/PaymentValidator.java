package com.ringme.superapp.api.validator;

import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.LogKpiService;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.web.dto.payment.PlainDto;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import java.util.Calendar;
import java.util.Date;

@Log4j2
@Component
public class PaymentValidator {
    @Autowired
    PaymentRequestService service;
    @Autowired
    AuthenticationService authService;

    public boolean validatePhone(String msisdn) {
        if (!ReengUtils.isPhoneNumberNational(msisdn))
            return false;
        return true;
    }

    public boolean validateAction(String action) {
        if(action == null || action.isEmpty() || action.equalsIgnoreCase("charge") || action.equalsIgnoreCase("cancel"))
            return true;

        log.error("Action invalid|{}", action);
        return false;
    }

    public boolean validatePhoneJwtToken(HttpServletRequest httpServletRequest, String phone) {
        String msisdnJwt = authService.getUserNameFromHttpRequest(httpServletRequest);
        if(msisdnJwt == null || phone == null || !msisdnJwt.equals(phone)) {
            log.error("invalid phone msisdnJwt|{}|phone|{}", msisdnJwt, phone);
            return false;
        }

        return true;
    }

    public ResponseDto validateCancelRequest(Partner partner, MpsPackage mpsPackage, long timestamp, long validTime) {
        if(!validateTimestamp(timestamp, validTime))
            return new ResponseDto("501", "Timestamp must be less than 3 minutes", null);
        if (!validatePartnerIsActive(partner))
            return new ResponseDto("502", "Partner is inactive", null);
        if (!validateMpsPackageBelongPartnerIsActive(mpsPackage, partner.getId()))
            return new ResponseDto("504", "Mps Package invalid", null);
        if(!validatePackageIsMpsAndAutoRenew(mpsPackage))
            return new ResponseDto("505", "Package must be mps and auto renew", null);
        return null;
    }

    public boolean validatePartnerMiniappPackage(Partner partner, MiniApp miniApp, MpsPackage mpsPackage, PlainDto plain, long validTime) {
        if(!validateTimestamp(plain.getTimestamp(), validTime))
            return false;

        if (!validatePartnerIsActive(partner))
            return false;

        if(!validateMiniappAndPackage(miniApp, mpsPackage, partner))
            return false;

        if(!validatePackageBelongMiniapp(mpsPackage, miniApp.getId()))
            return false;

        if (!validateAction(plain.getAction()))
            return false;

        return true;
    }

    public boolean validateTimestamp(long timestamp, long timeValid) {
        long now = System.currentTimeMillis();
        long rs = now - timestamp;
        if(rs > timeValid) {
            log.error("Invalid timestamp, now|{}|timestamp|{}", now, timestamp);
            return false;
        }

        return true;
    }

    public boolean validatePackageBelongMiniapp(MpsPackage mpsPackage, int appId) {
        if(mpsPackage == null || mpsPackage.getAppId() == null || mpsPackage.getAppId() != appId) {
            log.error("Package does not belong to miniapp => invalid, appId|{}|mpsPackage|{}", appId, mpsPackage);
            return false;
        }

        return true;
    }

    public boolean validatePaymentLogSubmit(PaymentLog paymentLog, PlainDto plain) {
        if(!validatePaymentLogIsExist(paymentLog)) {
            log.error("Payment log does not exist, paymentLog|{}|plain|{}", paymentLog, plain);
            return false;
        }

        if (!validatePaymentLogStatusIsProcessing(paymentLog)) {
            log.error("Payment log does not have processing data, paymentLog|{}|plain|{}", paymentLog, plain);
            return false;
        }

        if(!validatePaymentLogExpired(paymentLog)) {
            log.error("This trading session has expired,  paymentLog|{}|plain|{}", paymentLog, plain);
            return false;
        }

        return true;
    }

    public boolean validatePaymentResetNumber(PaymentLog paymentLog, PlainDto plain) {
        if(plain.getType() == CacheKey.PAYMENT_BY_MPS && service.getResetNumberRedis(paymentLog.getPartnerId(), plain.getPartnerTransaction()) <= 0)
            return false;

        return true;
    }

    private boolean validatePaymentLogStatusIsProcessing(PaymentLog paymentLog) {
        if (!paymentLog.getStatus().equals(CacheKey.STATUS_CODE_PROCESSING)) // 101 => Valid
            return false;

        return true;
    }

    public boolean validatePaymentLogIsExist(PaymentLog paymentLog) {
        if(paymentLog == null)
            return false;

        return true;
    }

    private boolean validatePaymentLogExpired(PaymentLog paymentLog) {
        Date now = Calendar.getInstance().getTime();
        if(paymentLog.getType() == CacheKey.PAYMENT_BY_MPS && !paymentLog.getExpiredAt().before(now))
            return false;

        return true;
    }

    public boolean validatePaymentLogOtpIndex(PaymentLog paymentLog, int partnerId, PlainDto plain) {
        if(!validatePaymentLogExpired(paymentLog)) {
            log.error("This trading session has expired, paymentLog|{}|partnerId|{}|plain|{}", paymentLog, partnerId, plain);
            return false;
        }

        if (!validatePaymentLogStatusIsProcessing(paymentLog)) {
            log.error("Payment log doesn't have processing data, paymentLog|{}|partnerId|{}|plain|{}", paymentLog, partnerId, plain);
            return false;
        }

        if(plain.getType() == CacheKey.PAYMENT_BY_MPS && service.getResetNumberRedis(partnerId, plain.getPartnerTransaction()) <= 0) {
            log.error("Transactions exceed the reset number, paymentLog|{}|partnerId|{}|plain|{}", paymentLog, partnerId, plain);
            return false;
        }

        return true;
    }


    public boolean validateMiniappAndPackage(MiniApp miniApp, MpsPackage mpsPackage, Partner partner) {
        if (!validateMiniAppIsApprove(miniApp))
            return false;

        if (!validateMpsPackageBelongPartnerIsActive(mpsPackage, partner.getId()))
            return false;

        return true;
    }

    public boolean validateMpsPackageBelongPartnerIsActive(MpsPackage mpsPackage, int partnerId) {
        if(mpsPackage == null) {
            log.error("Not found mpsPackage, mpsPackage|{}|partnerId|{}", mpsPackage, partnerId);
            return false;
        } else if(mpsPackage.getPartnerId() == null || mpsPackage.getPartnerId() != partnerId) {
            log.error("mpsPackage does not belong to the partner, mpsPackage|{}|partnerId|{}", mpsPackage, partnerId);
            return false;
        } else if(mpsPackage.getStatus() == null || mpsPackage.getStatus() != 2) {
            log.error("mpsPackage status is invalid, mpsPackage|{}|partnerId|{}", mpsPackage, partnerId);
            return false;
        }

        return true;
    }

    public boolean validateMiniAppIsApprove(MiniApp miniApp) {
        if(miniApp == null) {
            log.error("Not found miniApp");
            return false;
        } else if(miniApp.getStatus() == null || (miniApp.getStatus() != 1 && miniApp.getStatus() != 2)) {
            log.error("miniApp status is |{}| => invalid", miniApp.getStatus());
            return false;
        }

        return true;
    }

    public boolean validateMiniAppIsRewarded(MiniApp miniApp) {
        if(miniApp == null)
            return false;
        else if(miniApp.getEwalletCode() == null || miniApp.getWalletUser() == null || miniApp.getWalletPass() == null || miniApp.getWalletMackey() == null)
            return false;

        return true;
    }

    public boolean validateMiniappPrepaidAmount(MiniApp miniApp, MiniappRewardDto reward) {
        if(miniApp.getPrepaidAmount() < reward.getTransAmountDouble())
            return false;

        return true;
    }

    public boolean validatePartnerIsActive(Partner partner) {
        if (partner == null) {
            log.error("Not found partner|{}", partner);
            return false;
        } else if(partner.getStatus() == null || partner.getStatus() != 1) {
            log.error("Partner status is invalid, partner|{}", partner);
            return false;
        }

        return true;
    }

    public boolean validatePackageIsMpsAndAutoRenew(MpsPackage mpsPackage) {
        if(mpsPackage.getType() == null || mpsPackage.getType() != CacheKey.PAYMENT_BY_MPS) {
            log.error("Has type != mps, mpsPackage|{}", mpsPackage);
            return false;
        } else if(mpsPackage.getAutoRenew() == null || mpsPackage.getAutoRenew() != 1) {
            log.error("Has autoRenew != 1, mpsPackage|{}", mpsPackage);
            return false;
        }

        return true;
    }
}
