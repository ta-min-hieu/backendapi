package com.ringme.superapp.web.service;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.payment.CallPartnerDto;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PaymentRequestResultDto;
import com.ringme.superapp.web.dto.payment.PlainDto;

public interface PaymentRequestService {
    PaymentRequestResultDto paymentRequestHandler(int partnerId, String data);

    PaymentRequestResultDto submitHandler(ConfirmOtpDto formData);

    ResponseDto checkTransaction(int partnerId, String transaction, long timestamp, String signature);

    int getResetNumberRedis(int partnerId, String partnerTransaction);

    void updatePaymentLogAndNotifyToPartner(PaymentLog paymentLog, Partner partner) throws Exception;

    void callApiNotifyThePartnerOfTheTransactionResultsHandler(PaymentLog paymentLog, Partner partner, MiniApp miniApp) throws Exception;

    PlainDto decodePlaintTxt(Partner partner, String data) throws Exception;

    Boolean paymentLogHandler(int partnerId, PlainDto plain, String userPhone, MpsPackage mpsPackage) throws Exception;

    String generatePaymentRequestID();

    boolean checkWalletPaymentResponse(String lumitelTx, JsonObject jsonObject, PaymentLog paymentLog);

    boolean requestMpsHandler(PaymentLog paymentLog, String CMD);

    void putResetNumberRedis(int partnerId, String partnerTransaction);

    Boolean paymentSubmitHandler(ConfirmOtpDto dataForm, PaymentLog paymentLog, Partner partner, String lang, MpsPackage mpsPackage, PlainDto plain) throws Exception;

    String getKeyAES(String partnerToken);

    String callPartner(CallPartnerDto callPartner);
}
