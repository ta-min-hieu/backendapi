package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.soap.mps.CancelFee;
import com.ringme.superapp.api.soap.mps.ChargeFee;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import com.ringme.superapp.web.dto.payment.PlainDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Calendar;
import java.util.Date;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
//superapp_cms.tbl_log_request_payment
public class PaymentLog implements Serializable {
    private Long id;
    private String userId;
    private String userPhone;
    private int partnerId; //TODO update thanh partner-id
    private int miniAppId; //TODO update thanh mini-app-id
    private int type; // 0: thanh toán qua tài khoản ví, 1: thanh toán qua tài khoản viễn thông
    private String otp;
    private Date expiredAt;
    private double amount;
    private String packageCode;
    private String partnerTransaction;
    private String lumitelTransaction;
    private Integer status; // 101: PROCESSING , 404:ERROR , 200:SUCCESS
    private String note;
    private long startTime;
    private int paymentType; // 1: thanh toán hoặc đăng ký, 2: gia hạn, 3: hủy dịch vụ
    private String sub;
    private String command;
    private String cate;
    private long timestamp;
    private Integer callPartnerStatus;
    private Date callPartnerAt;
    private String errorCode;

    private Integer otpType;

    public void setPaymentTypeV2(String action) {
        if(action != null && action.equalsIgnoreCase("CANCEL"))
            paymentType = CacheKey.TYPE_CANCEL_SERVICE;
        else
            paymentType = CacheKey.TYPE_PAYMENT_OR_REGISTER;
    }

    public void setupExpiredAt() {
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.MINUTE, 3);
        Date expire = calendar.getTime();

        expiredAt = expire;
    }

    public PaymentLog(PlainDto plain, String userPhone, int partnerId) {
        userId = plain.getUserId();
        this.userPhone = userPhone;
        this.partnerId = partnerId;
        miniAppId = plain.getMiniAppId();
        type = plain.getType();
        amount = plain.getAmount();
        packageCode = plain.getPackageCode();
        sub = plain.getSub();
        partnerTransaction = plain.getPartnerTransaction();
        status = CacheKey.STATUS_CODE_PROCESSING;
        note = CacheKey.STATUS_TEXT_PROCESSING;
        setPaymentTypeV2(plain.getAction());
    }

    public PaymentLog(String msisdn, int partnerId, String transaction, String packageCode, String sub) throws Exception {
        userId = RSAEncryptUtil.encryptAES(msisdn, CacheKey.KEY);
        this.userPhone = msisdn;
        this.partnerId = partnerId;
        partnerTransaction = transaction;
        this.packageCode = packageCode;
        this.sub = sub;
        paymentType = CacheKey.TYPE_CANCEL_SERVICE;
    }

    public PaymentLog(ChargeFee request, MpsPackage mpsPackage) throws Exception {
        command = request.getCommand();

        if(command.equalsIgnoreCase("MONFEE"))
            paymentType = CacheKey.TYPE_EXTENSION;
        else if(command.equals("1") || command.equals("2"))
            paymentType = CacheKey.TYPE_PAYMENT_OR_REGISTER;

        lumitelTransaction = request.getTransactionId();
        partnerTransaction = System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "");
        amount = Double.parseDouble(request.getAmount());
        sub = request.getServiceid();
        userPhone = "+257" + request.getMsisdn();
        miniAppId = mpsPackage.getAppId();
        packageCode = mpsPackage.getCode();
        userId = RSAEncryptUtil.encryptAES(userPhone, CacheKey.KEY);
        type = CacheKey.PAYMENT_BY_MPS;
        partnerId = mpsPackage.getPartnerId();

        String params = request.getParams();
        if(params.isEmpty() || params.equals("0")) {
            status = CacheKey.STATUS_CODE_SUCCESS;
            note = CacheKey.STATUS_TEXT_SUCCESS;
        } else if (params.equals("1")) {
            status = CacheKey.STATUS_CODE_ERROR;
            note = CacheKey.STATUS_TEXT_ERROR;
        } else {
            status = CacheKey.STATUS_CODE_ERROR;
            note = "Unknown params: " + params;
        }
    }

    public PaymentLog(CancelFee request, MpsPackage mpsPackage) throws Exception {
        paymentType = CacheKey.TYPE_CANCEL_SERVICE;
        lumitelTransaction = request.getTransactionId();
        partnerTransaction = System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "");
        amount = Double.parseDouble(request.getAmount());
        sub = request.getServiceid();
        userPhone = "+257" + request.getMsisdn();
        miniAppId = mpsPackage.getAppId();
        packageCode = mpsPackage.getCode();
        command = request.getCommand();
        userId = RSAEncryptUtil.encryptAES(userPhone, CacheKey.KEY);
        type = CacheKey.PAYMENT_BY_MPS;
        partnerId = mpsPackage.getPartnerId();

        // khi hủy được gọi vào là auto thành công
//        String params = request.getParams();
//        if(params.isEmpty() || params.equals("0")) {
        status = CacheKey.STATUS_CODE_SUCCESS;
        note = CacheKey.STATUS_TEXT_SUCCESS;
//        } else if (params.equals("1")) {
//            status = CacheKey.STATUS_CODE_ERROR;
//            note = CacheKey.STATUS_TEXT_ERROR;
//        } else {
//            status = CacheKey.STATUS_CODE_ERROR;
//            note = "Unknown params: " + params;
//        }
    }

    public int getPaymentStatus() {
        if(status == null || status != 200)
            return -1;
        return 1;
    }
}
