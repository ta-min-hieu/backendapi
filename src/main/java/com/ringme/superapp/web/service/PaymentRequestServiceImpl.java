package com.ringme.superapp.web.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.*;
import com.ringme.superapp.api.dto.DataRs;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.mps.MpsRequest;
import com.ringme.superapp.api.dto.payment.CallPartnerDto;
import com.ringme.superapp.api.service.LumicashService;
import com.ringme.superapp.api.service.WeatherService;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.service.payment.MpsPackageService;
import com.ringme.superapp.api.service.payment.PaymentAsyncService;
import com.ringme.superapp.api.service.payment.PaymentLogService;
import com.ringme.superapp.api.utils.*;
import com.ringme.superapp.api.validator.PaymentValidator;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PlainDto;
import com.ringme.superapp.web.dto.payment.PaymentRequestResultDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Log4j2
@Service
public class PaymentRequestServiceImpl implements PaymentRequestService {
    private static final String LOGO_IMAGE_PATH = "/cdn-media-01/payment/background/img/logo.svg";
    private static final String SUCCESS_IMAGE_PATH = "/cdn-media-01/payment/background/img/success.svg";
    private static final String ERROR_IMAGE_PATH = "/cdn-media-01/payment/background/img/error.svg";
    private static final String SMS_OTP_SRC = "PAYMENT_OPT";
    public static final String TRANSACTION_KEY = "TRANSACTION_KEY|partner_id|partner_transaction";

    @Autowired
    AppConfig appConfig;
    @Autowired
    MiniAppService miniAppService;
    @Autowired
    MpsPackageService mpsPackageService;
    @Autowired
    PaymentLogService paymentLogService;
    @Autowired
    LumicashService lumicashService;
    @Autowired
    Configuration4Burundi configuration4Burundi;
    @Autowired
    PaymentValidator validator;
    @Autowired
    RabbitTemplate rabbitTemplate;
    @Autowired
    @Qualifier("redisTemplate")
    RedisTemplate<String, Object> redisTemplate;
    @Autowired
    ErrorUtils errorUtils;
    @Autowired
    Gson gson;
    @Autowired
    PaymentAsyncService paymentAsyncService;
    @Autowired
    WeatherService weatherService;

    @Autowired
    @Qualifier("miniAppPaymentResTemplate")
    RestTemplate restTemplate;

    @Override
    public PaymentRequestResultDto paymentRequestHandler(int partnerId, String data) {
        String lang = "en";
        PlainDto plain = new PlainDto();
        String userPhone = null;
        Partner partner = null;
        MiniApp miniApp = null;
        MpsPackage mpsPackage = null;
        try {
            partner = miniAppService.getPartnerById(partnerId);
            plain = decodePlaintTxt(partner, data);
            lang = plain.getLanguage();
            userPhone = RSAEncryptUtil.decryptAES(plain.getUserId(), CacheKey.KEY);
            miniApp = miniAppService.getMiniAppById(plain.getMiniAppId());
            mpsPackage = mpsPackageService.getMiniAppPackageByCode(plain.getPackageCode(), partnerId);
            log.info("partner|{}|plainData|{}|userPhone|{}|miniapp|{}|mpsPackage|{}|lang|{}", partner, plain, userPhone, miniApp, mpsPackage, lang);

            if(!validator.validatePartnerMiniappPackage(partner, miniApp, mpsPackage, plain, 5 * 60 * 1000)) {
                log.error("validate invalid, plainData|{}|partner|{}|miniApp|{}|mpsPackage|{}", plain, partner, miniApp, mpsPackage);
                return paymentRequestResultError(plain, lang);
            }

            Boolean paymentLogCheck = paymentLogHandler(partnerId, plain, userPhone, mpsPackage);
            if(paymentLogCheck == null) { // payment no otp success
                log.info("SUCCESS payment no otp plainData|{}|userPhone|{}", plain, userPhone);
                return paymentRequestResultSuccess(plain, lang);
            } else if (!paymentLogCheck) {
                log.info("ERROR otp plainData|{}|userPhone|{}", plain, userPhone);
                return paymentRequestResultError(plain, lang);
            }

            log.info("SUCCESS re-otp ok plain|{}|userPhone|{}", plain, userPhone);
            return paymentRequestPressOTP(plain, userPhone, partnerId, lang, data);
        } catch (Exception e) {
            log.error("ERROR partnerId|{}|plain|{}|userPhone|{}|partner|{}|miniApp|{}|mpsPackage|{}|lang|{}|{}", partnerId, plain, userPhone, partner, miniApp, mpsPackage, lang, e.getMessage(), e);
        }

        return paymentRequestResultError(plain, lang);
    }

    @Override
    public PaymentRequestResultDto submitHandler(ConfirmOtpDto dataForm) {
        String lang = "en";
        PlainDto plain = new PlainDto();
        Partner partner = null;
        MiniApp miniApp = null;
        MpsPackage mpsPackage = null;
        PaymentLog paymentLog = null;

        try {
            long startTime = System.currentTimeMillis();

            int partnerId = dataForm.getPartnerId();
            partner = miniAppService.getPartnerById(partnerId);
            plain = decodePlaintTxt(partner, dataForm.getData());
            lang = plain.getLanguage();
            miniApp = miniAppService.getMiniAppById(plain.getMiniAppId());
            mpsPackage = mpsPackageService.getMiniAppPackageByCode(plain.getPackageCode(), partnerId);

            if(!validator.validatePartnerMiniappPackage(partner, miniApp, mpsPackage, plain, 5 * 60 * 1000)) {
                log.error("Failed validate invalid, plainData|{}|partner|{}|miniApp|{}|mpsPackage|{}", plain, partner, miniApp, mpsPackage);
                return paymentRequestResultError(plain, lang);
            }

            paymentLog = paymentLogService.findByPartnerTx(dataForm.getPartnerId(), plain.getPartnerTransaction());
            log.info("partner|{}|plainData|{}|miniApp|{}|mpsPackage|{}|paymentLog|{}", partner, plain, miniApp, mpsPackage, paymentLog);

            if(!validator.validatePaymentLogSubmit(paymentLog, plain)) {
                log.error("Failed validate submit plain|{}|paymentLog|{}", plain, paymentLog);
                return paymentRequestResultError(plain, lang);
            }

            paymentLog.setStartTime(startTime);
            plain.setUserId(decodePhonenumber(plain));

            Boolean paymentSubmitCheck = paymentSubmitHandler(dataForm, paymentLog, partner, lang, mpsPackage, plain);
            if(paymentSubmitCheck == null) {
                log.info("SUCCESS re-otp plain: {}, paymentLog: {}", plain, paymentLog);
                return paymentRequestPressOTPRedirect(plain, decodePhonenumber(plain));
            } else if(!paymentSubmitCheck) {
                log.info("Failed to submit otp plain|{}|paymentLog|{}", plain, paymentLog);
                return paymentRequestResultError(plain, lang);
            }

            log.info("SUCCESS plain|{}|paymentLog|{}", plain, paymentLog);
            return paymentRequestResultSuccess(plain, lang);
        } catch (Exception e) {
            log.error("ERROR partner|{}|plainData|{}|miniApp|{}|mpsPackage|{}|paymentLog|{}|{}", partner, plain, miniApp, mpsPackage, paymentLog, e.getMessage(), e);
        }
        return paymentRequestResultError(plain, lang);
    }

    @Override
    public ResponseDto checkTransaction(int partnerId, String transaction, long timestamp, String signature) {
        Partner partner = null;

        try {
            partner = miniAppService.getPartnerById(partnerId);

            if (partner == null) {
                log.error("Not found a active partner|{}|transaction|{}", partnerId, transaction);
                return ResponseDto.builder().code("502").message("Partner is inactive").build();
            }

            if (!validator.validateTimestamp(timestamp, 3 * 60 * 1000)) {
                log.error("Timestamp must be less than 3 minutes transaction|{}", transaction);
                return ResponseDto.builder().code("501").message("Timestamp must be less than 3 minutes").build();
            }

            if (!miniAppService.validatePartnerSignature("", partner, "", transaction, "", "", "", timestamp, signature)) {
                log.error("Signature invalid, transaction|{}", transaction);
                return ResponseDto.builder().code("401").message("Signature invalid").build();
            }

            log.info("SUCCESS check transaction|{}|partner|{}|timestamp|{}|signature|{}", transaction, partner, timestamp, signature);
            return ResponseDto.builder().code("200").message("Success").data(paymentLogService.findByPartnerTx(partnerId, transaction)).build();
        } catch (Exception e) {
            log.error("ERROR transaction|{}|partner|{}|timestamp|{}|signature|{}|{}", transaction, partner, timestamp, signature, e.getMessage(), e);
        }

        return ResponseDto.builder().code("500").message("Internal Server Error").build();
    }

    @Override
    public void updatePaymentLogAndNotifyToPartner(PaymentLog paymentLog, Partner partner) throws Exception {
        paymentLogService.updatePaymentStatus(paymentLog);
        MiniApp miniApp = miniAppService.getMiniAppById(paymentLog.getMiniAppId());

        callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);
    }

    @Override
    public Boolean paymentLogHandler(int partnerId, PlainDto plain, String userPhone, MpsPackage mpsPackage) throws Exception {
        PaymentLog paymentLog = paymentLogService.findByPartnerTx(partnerId, plain.getPartnerTransaction());
        if (validator.validatePaymentLogIsExist(paymentLog)) {
            if(!validator.validatePaymentLogOtpIndex(paymentLog, partnerId, plain))
                return false;

        } else
            return newPaymentTransactionHandler(plain, userPhone, partnerId, mpsPackage);

        return true;
    }

    private Boolean newPaymentTransactionHandler(PlainDto plain, String userPhone, int partnerId, MpsPackage mpsPackage) throws Exception {
        PaymentLog paymentLog = new PaymentLog(plain, userPhone, partnerId);
        paymentLog.setSub(plain.getSub());
        paymentLog.setPaymentTypeV2(plain.getAction());

        Integer sms = mpsPackage.getSms();
        if(sms == null) {
            log.error("sms is null plain|{}|userPhone|{}", plain, userPhone);
            return false;
        }

        if(sms == 0) {
            MiniApp miniApp = miniAppService.getMiniAppById(mpsPackage.getAppId());

            Partner partner = miniAppService.getPartnerById(partnerId);
            paymentLog.setTimestamp(plain.getTimestamp());

            if(!requestMpsHandler(paymentLog, plain.getAction())) {
                log.error("Payment fail paymentLog|{}", paymentLog);
                paymentLogService.save(paymentLog);
                callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);
                return false;
            } else {
//                log.info("Payment success paymentLog|{}", paymentLog);
                paymentLogService.save(paymentLog);
                callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);
                return null;
            }
        } else if(!OTPHandler(plain, paymentLog, userPhone, mpsPackage)) {
            log.error("OTPHandler fail paymentLog|{}", paymentLog);
            return false;
        }
        log.info("New Payment Log: {}", paymentLog);
        paymentLogService.save(paymentLog);
        setResetNumberRedis(partnerId, plain.getPartnerTransaction());
        return true;
    }

    private String getTransactionKey(int partnerId, String partnerTransaction) {
        return TRANSACTION_KEY.replace("partner_id", String.valueOf(partnerId)).replace("partner_transaction", partnerTransaction);
    }

    @Override
    public Boolean paymentSubmitHandler(ConfirmOtpDto dataForm, PaymentLog paymentLog, Partner partner, String lang, MpsPackage mpsPackage, PlainDto plain) throws Exception {
        paymentLog.setPaymentTypeV2(plain.getAction());
        int type = plain.getType();
        int partnerId = plain.getPartnerId();
        String otp = "" + dataForm.getOtp1() + dataForm.getOtp2() + dataForm.getOtp3() + dataForm.getOtp4() + dataForm.getOtp5() + dataForm.getOtp6();

        if (type == CacheKey.PAYMENT_BY_LUMICASH) {
            String phoneNumber = plain.getUserId();
            String trans_type = "1"; //payment to master account RingMe
            String lumitelTx = generatePaymentRequestID();

            JsonObject jsonObject = lumicashService.paymentOneStep(lumitelTx, phoneNumber, null, String.valueOf(plain.getAmount()), trans_type, "mini-app-payment", otp, dataForm.getLang());
            log.info("jsonObject|{}", jsonObject);
            if(!checkWalletPaymentResponse(lumitelTx, jsonObject, paymentLog)) {
                log.error("Payment fail, paymentLog|{}|lumitelTx|{}|jsonObject|{}", paymentLog, lumitelTx, jsonObject);

                updatePaymentLogAndNotifyToPartner(paymentLog, partner);
                return false;
            }

        } else if (type == CacheKey.PAYMENT_BY_MPS) {
            if(!validator.validatePaymentResetNumber(paymentLog, plain)) {
                log.error("Payment failed, transactions exceed the reset number, paymentLog|{}|dataForm|{}", paymentLog, dataForm);
                paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
                paymentLog.setNote("transactions exceed the reset number");

                updatePaymentLogAndNotifyToPartner(paymentLog, partner);
                return false;
            } else if(mpsPackage.getSms() == 2 || (mpsPackage.getSms() == 1 && otp.equals(paymentLog.getOtp()))) {
                log.info("OTP success");
                paymentLog.setOtp(otp);
                paymentLog.setOtpType(1);
                paymentLog.setTimestamp(plain.getTimestamp());

                if(!requestMpsHandler(paymentLog, plain.getAction())) {
                    log.error("Payment failed, paymentLog|{}|dataForm|{}|partner|{}", paymentLog, dataForm, partner);

                    updatePaymentLogAndNotifyToPartner(paymentLog, partner);
                    return false;
                }
            } else {
                log.error("OTP fail, otp|{}|dataForm|{}|paymentLog|{}|partnerId|{}|resetNumber|{}", otp, dataForm, paymentLog, partnerId, getResetNumberRedis(partnerId, plain.getPartnerTransaction()));
                putResetNumberRedis(partnerId, plain.getPartnerTransaction());
                return null;
            }
        } else
            log.error("Unknown type|{}", type);

        updatePaymentLogAndNotifyToPartner(paymentLog, partner);

        log.info("Payment success paymentLog|{}|dataForm|{}|partner|{}", paymentLog, dataForm, partner);
        return true;
    }

    @Override
    public String getKeyAES(String partnerToken) {
        return SecurityUtil.md5Encrypt(partnerToken + appConfig.getSecPaymentKey());
    }

    @Override
    public String callPartner(CallPartnerDto callPartner) {
        Partner partner = null;
        MiniApp miniApp = null;
        HttpEntity<DataRs> request = null;
        ResponseEntity<String> response = null;
        String body = null;

        try {
            partner = miniAppService.getPartnerById(callPartner.getPartnerId());

            JsonObject jsonData = new JsonObject();

            jsonData.addProperty("transaction", callPartner.getTransaction());
            jsonData.addProperty("type", callPartner.getType());
            jsonData.addProperty("saUser", callPartner.getSaUser());
            jsonData.addProperty("package", callPartner.getPackageCode());
            jsonData.addProperty("appId", callPartner.getAppId());
            jsonData.addProperty("amount", callPartner.getAmount());
            jsonData.addProperty("status", callPartner.getStatus());
            jsonData.addProperty("time", 100);
            jsonData.addProperty("detail", "0");

            String partnerToken = RSAEncryptUtil.encryptAES(jsonData.toString(), partner.getToken());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            DataRs dataRs = new DataRs();
            dataRs.setPartnerToken(partnerToken);

            request = new HttpEntity<>(dataRs, headers);

            miniApp = miniAppService.getMiniAppById(callPartner.getAppId());
            String callbackUrl = miniApp.getCallbackUrl();

            response = restTemplate.postForEntity(callbackUrl, request, String.class);
            body = response.getBody();
            log.info("Success callPartner: {}, miniApp: {}, partner: {}, request: {}, Response: {}", callPartner, miniApp, partner, request, response);
        } catch (Exception e) {
            log.error("FAILED callPartner: {}, miniApp: {}, partner: {}, request: {}, Response: {}, ERROR: {}", callPartner, miniApp, partner, request, response, e.getMessage(), e);
        }

        return body;
    }

    public void callApiNotifyThePartnerOfTheTransactionResultsHandler(PaymentLog paymentLog, Partner partner, MiniApp miniApp) throws Exception {
        paymentAsyncService.callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);
    }

    private String decodePhonenumber(PlainDto plain) throws Exception {
        String phoneNumberDecrypt = RSAEncryptUtil.decryptAES(plain.getUserId(), CacheKey.KEY);
        return phoneNumberDecrypt.replace("+", "");
    }

    private boolean OTPHandler(PlainDto plain, PaymentLog paymentLog, String userPhone, MpsPackage mpsPackage) throws Exception {
        boolean rs = false;
        int type = plain.getType();

        if (type == CacheKey.PAYMENT_BY_LUMICASH)
            rs = updatePaymentLogWhenWalletOtpRequest(lumicashService.getOtp(userPhone), paymentLog); //Get OTP Ví lumicash
        else if (type == CacheKey.PAYMENT_BY_MPS) {

            Integer sms = mpsPackage.getSms();

            if(sms == 1)
                rs = sendOTPSMS(userPhone, paymentLog); // send otp by sa
            else if(sms == 2) {
                paymentLog.setOtpType(0);
                paymentLog.setTimestamp(plain.getTimestamp());
                rs = requestMpsHandler(paymentLog, plain.getAction());
            } else {
                log.error("Unknown sms|{}", sms);
                return rs;
            }
        } else
            log.error("Unknown type|{}", type);

        return rs;
    }

    @Override
    public PlainDto decodePlaintTxt(Partner partner, String data) throws Exception {
        String plainTxt = RSAEncryptUtil.decryptAES(data, getKeyAES(partner.getToken()));
        return gson.fromJson(plainTxt, PlainDto.class);
    }

    private PaymentRequestResultDto paymentRequestPressOTP(PlainDto plain, String userPhone, int partnerId, String lang, String data) {
        PaymentRequestResultDto obj = new PaymentRequestResultDto();

        obj.setData(data);
        obj.setLang(lang);
        obj.setPlain(plain);
        obj.setUserPhone(userPhone);
        obj.setLogo(appConfig.getCdnDomainUrl() + LOGO_IMAGE_PATH);
        obj.setPartnerId(partnerId);
        obj.setImg("");
        obj.setIconName(errorUtils.getErrorDesc("otp.title-name", lang));
        obj.setIconDesc(errorUtils.getErrorDesc("otp.title-desc", lang));
        obj.setBtnName(errorUtils.getErrorDesc("btn.continue", lang));
        obj.setViewReturnUrl("payment/confirm-otp/index");

        return obj;
    }

    private PaymentRequestResultDto paymentRequestPressOTPRedirect(PlainDto plain, String userPhone) throws Exception {
        PaymentRequestResultDto obj = new PaymentRequestResultDto();

        obj.setViewReturnUrl("redirect:" + makeUrlChargeService("+" + userPhone, plain));

        return obj;
    }

    private PaymentRequestResultDto paymentRequestResultSuccess(PlainDto plain, String lang) {
        PaymentRequestResultDto obj = new PaymentRequestResultDto();

        obj.setLang(lang);
        obj.setLogo(appConfig.getCdnDomainUrl() + LOGO_IMAGE_PATH);
        obj.setImg(appConfig.getCdnDomainUrl() + SUCCESS_IMAGE_PATH);

        if(plain.getAction() != null && plain.getAction().equalsIgnoreCase("cancel")) {
            obj.setIconName(errorUtils.getErrorDesc("success.icon-name-cancel-wap", lang));
            obj.setIconDesc(errorUtils.getErrorDesc("success.icon-desc-cancel-wap", lang));
        } else {
            obj.setIconName(errorUtils.getErrorDesc("success.icon-name", lang));
            obj.setIconDesc(errorUtils.getErrorDesc("success.icon-desc", lang));
        }

        obj.setBtnName(errorUtils.getErrorDesc("btn.continue", lang));
        obj.setViewReturnUrl("payment/confirm-otp/result");

        return obj;
    }

    private PaymentRequestResultDto paymentRequestResultError(PlainDto plain, String lang) {
        PaymentRequestResultDto obj = new PaymentRequestResultDto();

        obj.setLang(lang);
        obj.setLogo(appConfig.getCdnDomainUrl() + LOGO_IMAGE_PATH);
        obj.setImg(appConfig.getCdnDomainUrl() + ERROR_IMAGE_PATH);
        if(plain.getAction() != null && plain.getAction().equalsIgnoreCase("cancel")) {
            obj.setIconName(errorUtils.getErrorDesc("error.icon-name-wap", lang));
            obj.setIconDesc(errorUtils.getErrorDesc("error.icon-desc-cancel-wap", lang));
        } else {
            PaymentLog paymentLog = paymentLogService.findByPartnerTx(plain.getPartnerId(), plain.getPartnerTransaction());

            String errorCode = "";
            if(paymentLog != null)
                errorCode = paymentLog.getErrorCode();

            obj.setIconName(errorUtils.getErrorDesc("error.icon-name", lang));
            obj.setIconDesc(getMessageErrorHandler(errorCode, lang));
        }
        obj.setBtnName(errorUtils.getErrorDesc("btn.try-again", lang));
        obj.setViewReturnUrl("payment/confirm-otp/result");

        return obj;
    }

    private String getMessageErrorHandler(String errorCode, String lang) {
        String rs = errorUtils.getErrorDesc("error.icon-desc", lang);

        if(errorCode.equals("401"))
            rs = errorUtils.getErrorDesc("error.icon-desc-not-enough-money", lang);

        return rs;
    }

    private boolean sendOTPSMS(String userPhone, PaymentLog paymentLog) {
        try {
            // random code
            String otpCode = ReengUtils.genCode(100000, 999999);

            String smsBody = generateOTPBody(otpCode);
            log.info("msisdn|{}|tx|{}|SMS_BODY|{}", paymentLog.getUserPhone(), paymentLog.getPartnerTransaction(), smsBody);

            String msg = makeJsonSMSPayload(userPhone, smsBody);

            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(appConfig.getOTPQueue(), new Message(msg.getBytes(), prop));

            weatherService.sendOA(paymentLog.getUserPhone(), smsBody);

            paymentLog.setOtp(otpCode);
            paymentLog.setupExpiredAt();

            return true;

        } catch (Exception e) {
            log.info("Error|{}", e.getMessage(), e);

            paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
            paymentLog.setNote("Cannot process to send otp");
            return false;
        }
    }

    private String generateOTPBody(String otp) {
        return appConfig.getTmOtpSMSContent().replace("_OTP_", otp);
    }

    private String makeJsonSMSPayload(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "325");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, SMS_OTP_SRC);
        return ReengUtils.toJson(map);
    }

    private boolean updatePaymentLogWhenWalletOtpRequest(JsonObject jsonObject, PaymentLog paymentLog) {
        JsonElement responseCodeE = jsonObject.get("ResponseCode");
        if(responseCodeE == null) {
            log.error("Not found ResponseCode");
            return false;
        }

        String responseCode = responseCodeE.getAsString();
        if (!CacheKey.RESPONSE_CODE_SUCCESSFUL.equals(responseCode)) {
            log.info("Payment failed: " + jsonObject);

            paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
            paymentLog.setNote("OTP fail");
            return false;
        }
        return true;
    }

    @Override
    public String generatePaymentRequestID() {
        // Định dạng thời gian: yyMMddHHmmssSSS (SSS là milliseconds)
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyMMddHHmmssSSS");
        // Lấy thời gian hiện tại
        String timestamp = dateFormat.format(new Date());
        // Ghép mã đối tác và thời gian để tạo ID
        return configuration4Burundi.getLumicash_user() + timestamp;
    }

    @Override
    public boolean checkWalletPaymentResponse(String lumitelTx, JsonObject jsonObject, PaymentLog paymentLog) {
        // Trích xuất các giá trị từ jsonObject
        String responseCode = jsonObject.get("ResponseCode").getAsString();
        String responseMessage = jsonObject.get("ResponseMessage").getAsString();
        // Kiểm tra ResponseCode và thực hiện hành động tùy theo mã trả về
        log.info("responseCode|{}", responseCode);
        if ("01".equals(responseCode)) {
            paymentLog.setStatus(CacheKey.STATUS_CODE_SUCCESS);
            paymentLog.setNote(CacheKey.STATUS_TEXT_SUCCESS);
            paymentLog.setLumitelTransaction(lumitelTx);
            return true; // Xử lý thành công
        } else {
            paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
            paymentLog.setNote(responseCode + " - " + responseMessage);
            paymentLog.setLumitelTransaction(lumitelTx);
            return false;
        }
    }

    @Override
    public boolean requestMpsHandler(PaymentLog paymentLog, String CMD) {
        log.info("Request Payment|{}|CMD|{}", paymentLog, CMD);

        String userPhone = paymentLog.getUserPhone();
        String packageCode = paymentLog.getPackageCode();
        MpsPackage mpsPackage = null;
        try {
            mpsPackage = mpsPackageService.getMiniAppPackageByCode(packageCode, paymentLog.getPartnerId());
            log.info("mpsPackage|{}|paymentLog|{}", mpsPackage, paymentLog);

            Integer sms = mpsPackage.getSms();
            if(sms == null) {
                log.error("ERROR sms paymentLog|{}", paymentLog);
                return false;
            }

            if(CMD.equals("CHARGE") || CMD.equals("REGISTER"))
                CMD = mpsPackage.getCommand();
            else if(CMD.equals("CANCEL"))
                CMD = "CANCEL";
            else {
                log.error("Invalid Command CMD|{}|paymentLog|{}", CMD, paymentLog);
                return false;
            }

            paymentLog.setCommand(CMD);
            paymentLog.setCate(mpsPackage.getCate());

            MpsKey key = mpsPackageService.getMpsKeyBySub(mpsPackage.getSub());
            if(key == null) {
                log.error("MpsKey not found packageCode|{}|paymentLog|{}", packageCode, paymentLog);
                return false;
            }

            MpsRequest mpsRequest = MpsRequest.builder()
                    .cate(mpsPackage.getCate())
                    .sub(mpsPackage.getSub())
                    .price(mpsPackage.getPrice() + "")
                    .CMD(CMD)
                    .privateKeyCP(key.getPrivateKeyCP())
                    .publicKeyCP(key.getPublicKeyCP())
                    .publicKeyVT(key.getPublicKeyVT())
//                    .mpsDomain(configuration4Burundi.getMpsOtpDomain())
                    .mpsCP(configuration4Burundi.getMpsCP())
                    .mpsService(mpsPackage.getSer())
                    .otp(paymentLog.getOtp())
                    .timestamp(paymentLog.getTimestamp())
                    .transaction(paymentLog.getPartnerTransaction())
                    .build();
            mpsRequest.setNationalPhone(userPhone);

            Map<String, String> parsedResponse;

            if(sms == 0 || sms == 1 || sms == 2) {
                if(sms == 0 || sms == 1)
                    mpsRequest.setMpsDomain(configuration4Burundi.getMpsDomain());
                else {
                    mpsRequest.setMpsDomain(configuration4Burundi.getMpsOtpDomain());
                    mpsRequest.setOtpType(paymentLog.getOtpType());
                }

                parsedResponse = requestMps(mpsRequest);
            } else {
                log.error("Unknown sms|{}|paymentLog|{}", sms, paymentLog);
                return false;
            }

            if (parsedResponse == null) {
                paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
                paymentLog.setNote("Unable to parse the response from mps");
                log.error("ERROR parsedResponse is null paymentLog|{}", paymentLog);
                return false;
            }

            String RES = parsedResponse.get("RES");
            String PRICE  = parsedResponse.get("PRICE");
            paymentLog.setErrorCode(RES);

            if (RES.equals("0") || RES.equals("414")) {
                paymentLog.setStatus(CacheKey.STATUS_CODE_SUCCESS);
                paymentLog.setNote(CacheKey.STATUS_TEXT_SUCCESS);
                paymentLog.setAmount(Integer.parseInt(PRICE));

                if(CMD.equals("CANCEL") || CMD.equals("REGISTER"))
                    paymentLogService.store(new UserMpsSubscription(paymentLog, mpsPackage));

                log.info("SUCCESS parsedResponse|{}|paymentLog|{}", parsedResponse, paymentLog);
                return true;
            } else if (RES.equals("100")) { // otp mps success
                paymentLog.setStatus(CacheKey.STATUS_CODE_PROCESSING);
                paymentLog.setupExpiredAt();
                log.info("SUCCESS otp mps parsedResponse|{}|paymentLog|{}", parsedResponse, paymentLog);
                return true;
            } else {
                paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
                paymentLog.setNote(parsedResponse.get("REQ") + " - " + RES);
                log.error("ERROR mpsRequest parsedResponse|{}|paymentLog|{}", parsedResponse, paymentLog);
                return false;
            }

        } catch (Exception e) {
            paymentLog.setStatus(CacheKey.STATUS_CODE_ERROR);
            paymentLog.setNote("Exception : " + e.getMessage());
            log.error("ERROR paymentLog|{}|mpsPackage|{}|{}", paymentLog, mpsPackage, e.getMessage(), e);
            return false;
        }
    }

    private Map<String, String> requestMps(MpsRequest mps) {
        String response = "Chưa có";
        try {
            String sub = mps.getSub();

            // Khởi tạo dữ liệu và khóa
            // B1: CP tạo dữ liệu gửi
            String inputData = "CATE=" + mps.getCate()
                    + "&ITEM=NULL"
                    + "&IMEI=NULL"
                    + "&SUB_CP=" + sub
                    + "&SUB=" + sub
                    + "&CONT=NULL"
                    + "&PRICE=" + mps.getPrice()
                    + "&REQ=" + mps.getTimestamp()
                    + "&MOBILE=" + mps.getNationalNumber()
                    + "&SOURCE=" + "CLIENT"
                    + "&TYPE=" + "MOBILE";

            if(mps.getOtpType() != null) {
                inputData += "&OTP=" + mps.getOtp()
                        + "&OTP_TYPE=" + mps.getOtpType();
            }

            log.info("inputData: {}", inputData);

            // B2: CP mã hóa dữ liệu bằng AES
            String aesKey = RSAEncryptUtil.AESKeyGenV2();

            String encryptedData = RSAEncryptUtil.encryptAESV2(inputData, aesKey);

            // B3: Định dạng dữ liệu mã hóa + khóa AES
            String formattedData = "value=" + encryptedData + "&key=" + aesKey;

//            log.info("Plain data: {}", formattedData);

            // B4: CP mã hóa dữ liệu đã định dạng bằng khóa công khai của Viettel (RSA)
            PublicKey publicKeyVT = RSAEncryptUtil.getPublicKeyFromString(mps.getPublicKeyVT()); // Lấy khóa công khai của Viettel
            String encryptedFormattedData = RSAEncryptUtil.encrypt(formattedData, publicKeyVT);

            // B5: CP tạo chữ ký số bằng khóa riêng của CP (RSA)
            PrivateKey privateKeyCP = RSAEncryptUtil.getPrivateKeyFromString(mps.getPrivateKeyCP()); // Lấy khóa riêng của CP
            String signature = signData(encryptedFormattedData, privateKeyCP);

            // B6: Gửi dữ liệu mã hóa và chữ ký số tới Viettel qua HTTP
            String url = mps.getMpsDomain() + "PRO=" + mps.getMpsCP()
                    + "&SER=" + mps.getMpsService()
                    + "&SUB=" + sub
                    + "&CMD=" + mps.getCMD() // CHARGE, CANCEL, REGISTER
                    + "&DATA=" + URLEncoder.encode(encryptedFormattedData, "utf-8")
                    + "&SIG=" + URLEncoder.encode(signature, "utf-8");
            log.info("URL to send: " + url);

            // B6: Gửi yêu cầu HTTP và nhận phản hồi
            response = sendGetRequest(url);

            if (StringUtils.isEmpty(response))
                return null;

            String[] s = response.split("&");

            String dataN = s[0].substring(5);

            String data_decrypt_RSAN = RSAEncryptUtil.decrypt(dataN, privateKeyCP);

            String value_return = data_decrypt_RSAN.split("&")[0].substring(6);
            String key_return = data_decrypt_RSAN.split("&")[1].substring(4);
            log.info("value_return: " + value_return);
            log.info("key_return: " + key_return);

            String data_complete = RSAEncryptUtil.decryptAESV2(value_return, key_return);
            log.info("mpsRequest|{}|data_complete|{}|response|{}", mps, data_complete, response);

            return parseResponse(data_complete);
        } catch (Exception e) {
            log.error("ERROR mpsRequest|{}|response|{}|{}", mps, response, e.getMessage(), e);
        }
        return null;
    }


    private Map<String, String> parseResponse(String response) {
        if (response == null || response.isEmpty())
            return null;

        Map<String, String> result = new HashMap<>();
        String[] parameters = response.split("&");

        for (String parameter : parameters) {
            String[] keyValue = parameter.split("=");
            if (keyValue.length == 2)
                result.put(keyValue[0], keyValue[1]);
        }

        return result;
    }

    private String signData(String data, PrivateKey privateKey) throws Exception {
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(privateKey);
        signature.update(data.getBytes());
        return Base64.getEncoder().encodeToString(signature.sign());
    }

    // Hàm gửi GET request và nhận response
    private String sendGetRequest(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        int responseCode = connection.getResponseCode();

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null)
                response.append(inputLine);

            in.close();
            return response.toString();
        } else {
            log.error("Http code: {}, : url: {}", responseCode, urlString);
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            log.error("Response Body: " + response.toString());
            return null;
        }
    }

    private String makeUrlChargeService(String msisdn, PlainDto plain) throws Exception {
        Partner partner = miniAppService.getPartnerById(plain.getPartnerId());

        RSAEncryptUtil.getPublicKeyFromString(configuration4Burundi.getPublicKeyVT());

        JsonObject jsonData = new JsonObject();

        jsonData.addProperty("uid", RSAEncryptUtil.encryptAES(msisdn, CacheKey.KEY));
        jsonData.addProperty("appid", plain.getMiniAppId());
        jsonData.addProperty("type", plain.getType());
        jsonData.addProperty("pkg", plain.getPackageCode());
        jsonData.addProperty("amount", plain.getAmount());
        jsonData.addProperty("sub", plain.getSub());

        String transaction = plain.getPartnerTransaction();
        if (transaction.isEmpty())
            jsonData.addProperty("tid", String.valueOf(System.currentTimeMillis()));
        else
            jsonData.addProperty("tid", transaction);

        jsonData.addProperty("t", plain.getTimestamp());

        String data = RSAEncryptUtil.encryptAES(jsonData.toString(), getKeyAES(partner.getToken()));
        String url = "/charging-service?pid=" + URLEncoder.encode(partner.getId().toString(),  "UTF-8") +  "&data=" + URLEncoder.encode(data, "UTF-8");
        log.info(url);
        return url;
    }

    public int getResetNumberRedis(int partnerId, String partnerTransaction) {
        Integer resetNumber = (Integer) redisTemplate.opsForValue().get(getTransactionKey(partnerId, partnerTransaction));
        if(resetNumber == null)
            return 0;

        return resetNumber;
    }

    private void setResetNumberRedis(int partnerId, String partnerTransaction) {
        setResetNumberRedis(partnerId, partnerTransaction, 5);
    }

    private void setResetNumberRedis(int partnerId, String partnerTransaction, int resetNumber) {
        redisTemplate.opsForValue().set(getTransactionKey(partnerId, partnerTransaction), resetNumber);
        redisTemplate.expire(getTransactionKey(partnerId, partnerTransaction), resetNumber, TimeUnit.MINUTES);
    }

    @Override
    public void putResetNumberRedis(int partnerId, String partnerTransaction) {
        setResetNumberRedis(partnerId, partnerTransaction, getResetNumberRedis(partnerId, partnerTransaction) - 1);
    }
}
