package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dto.Page;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.payment.PackageInfo;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.validator.PaymentValidator;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PlainDto;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;

@Service
@Log4j2
public class InappPaymentServiceImpl implements InappPaymentService {
    @Autowired
    MiniAppService miniAppService;
    @Autowired
    MpsPackageService mpsPackageService;
    @Autowired
    PaymentRequestService paymentRequestService;
    @Autowired
    PaymentLogService paymentLogService;
    @Autowired
    PaymentValidator validator;
    @Autowired
    ErrorUtils errorUtils;

    @Override
    public ResponseDto requestPaymentHandler(PlainDto plain, HttpServletRequest httpServletRequest) {
        String lang = httpServletRequest.getHeader("Accept-language");
        Partner partner = null;
        MiniApp miniApp = null;
        MpsPackage mpsPackage = null;

        log.info("plain|{}|lang|{}", plain, lang);

        try {
            if(!validator.validatePhoneJwtToken(httpServletRequest, plain.getUserId())) {
                log.error("UserId invalid plain|{}|lang|{}", plain, lang);
                return new ResponseDto("404", errorUtils.getErrorDesc("payment.fail.des", lang));
            }

            int partnerId = plain.getPartnerId();

            partner = miniAppService.getPartnerById(partnerId);
            String userPhone = plain.getUserId();
            miniApp = miniAppService.getMiniAppById(plain.getMiniAppId());
            mpsPackage = mpsPackageService.getMiniAppPackageByCode(plain.getPackageCode(), partnerId);

            plain.setSub(mpsPackage.getSub());

            log.info("plain|{}|lang|{}|partner|{}|miniApp|{}|mpsPackage|{}", plain, lang, partner, miniApp, mpsPackage);

            if(!validator.validatePartnerMiniappPackage(partner, miniApp, mpsPackage, plain, 5 * 60 * 1000)) {
                log.error("validate invalid, plainData|{}|partner|{}|miniApp|{}|mpsPackage|{}", plain, partner, miniApp, mpsPackage);
                return new ResponseDto("400", errorUtils.getErrorDesc("payment.fail.des", lang));
            }

            plain.setAction(mpsPackageService.actionHandler(plain.getAction()));

            Boolean paymentLogCheck = paymentRequestService.paymentLogHandler(partnerId, plain, userPhone, mpsPackage);
            if(paymentLogCheck == null) { // payment no otp success
                log.info("SUCCESS payment no otp plain|{}", plain);
                return new ResponseDto("200", errorUtils.getErrorDesc("payment.success.des", lang));
            }
            else if (!paymentLogCheck) {
                log.error("ERROR otp fail plain|{}", plain);
                return new ResponseDto("400", errorUtils.getErrorDesc("payment.fail.des", lang));
            }

            log.info("SUCCESS payment re-otp plain|{}", plain);
            return new ResponseDto("201", errorUtils.getErrorDesc("payment.success.des", lang));
        } catch (Exception e) {
            log.error("ERROR plain|{}|lang|{}|partner|{}|miniApp|{}|mpsPackage|{}|{}", plain, lang, partner, miniApp, mpsPackage, e.getMessage(), e);
        }

        return new ResponseDto("500", errorUtils.getErrorDesc("payment.fail.des", lang));
    }

    @Override
    public ResponseDto submitPaymentHandler(ConfirmOtpDto dataForm, HttpServletRequest httpServletRequest) {
        String lang = httpServletRequest.getHeader("Accept-language");
        try {
            PlainDto plain = dataForm.getPlain();

            if (!validator.validatePhoneJwtToken(httpServletRequest, plain.getUserId())) {
                log.error("UserId invalid plain|{}", plain);
                if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
                    return new ResponseDto("404", errorUtils.getErrorDesc("error.icon-desc-cancel", lang));
                } else {
                    return new ResponseDto("404", errorUtils.getErrorDesc("payment.fail.des", lang));
                }
            }
            long startTime = System.currentTimeMillis();

            int partnerId = plain.getPartnerId();

            Partner partner = miniAppService.getPartnerById(partnerId);
            log.info("partner|{}", partner);
            MiniApp miniApp = miniAppService.getMiniAppById(plain.getMiniAppId());
            log.info("miniApp|{}", miniApp);
            MpsPackage mpsPackage = mpsPackageService.getMiniAppPackageByCode(plain.getPackageCode(), partnerId);
            log.info("mpsPackage|{}", mpsPackage);

            plain.setSub(mpsPackage.getSub());

            if (!validator.validatePartnerMiniappPackage(partner, miniApp, mpsPackage, plain, 5 * 60 * 1000)) {
                log.error("validate invalid, plainData|{}|partner|{}|miniApp|{}|mpsPackage|{}", plain, partner, miniApp, mpsPackage);
                if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
                    return new ResponseDto("400", errorUtils.getErrorDesc("error.icon-desc-cancel", lang));
                } else {
                    return new ResponseDto("400", errorUtils.getErrorDesc("payment.fail.des", lang));
                }
            }

            PaymentLog paymentLog = paymentLogService.findByPartnerTx(partnerId, plain.getPartnerTransaction());
            if (!validator.validatePaymentLogSubmit(paymentLog, plain)) {
                if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
                    return new ResponseDto("400", errorUtils.getErrorDesc("error.icon-desc-cancel", lang));
                } else {
                    return new ResponseDto("400", errorUtils.getErrorDesc("payment.fail.des", lang));
                }
            }

            paymentLog.setStartTime(startTime);
            plain.setAction(mpsPackageService.actionHandler(plain.getAction()));

            Boolean paymentSubmitCheck = paymentRequestService.paymentSubmitHandler(dataForm, paymentLog, partner, "en", mpsPackage, plain);
            if (paymentSubmitCheck == null)
                return new ResponseDto("201", "Re-enter otp");
            else if (!paymentSubmitCheck) {
                if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
                    return new ResponseDto("400", errorUtils.getErrorDesc("error.icon-desc-cancel", lang));
                } else {
                    return new ResponseDto("400", errorUtils.getErrorDesc("payment.fail.des", lang));
                }
            }
            log.info("Msisdn|" + dataForm.getPlain().getUserId() + "|Action||" + dataForm.getPlain().getAction());
            if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
                return new ResponseDto("200", errorUtils.getErrorDesc("success.icon-desc-cancel", lang));
            } else {
                return new ResponseDto("200", errorUtils.getErrorDesc("payment.success.des", lang));
            }
        } catch (Exception e) {
            log.error("ERROR|{}", e.getMessage(), e);
        }
        if (dataForm.getPlain().getAction().equalsIgnoreCase("cancel")) {
            return new ResponseDto("500", errorUtils.getErrorDesc("error.icon-desc-cancel", lang));
        } else {
            return new ResponseDto("500", errorUtils.getErrorDesc("payment.fail.des", lang));
        }
    }

    @Override
    public Page<PackageInfo> getPackagesByMsisdn(int page, int size, String msisdn) {
        return Helper.pageHandler(paymentLogService.getPackagesByMsisdn(msisdn), page, size);
    }
}
