package com.ringme.superapp.api.service.payment;


import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;

import java.util.List;

public interface MiniAppService {
    void clearAllCacheMiniapp();

    void clearAllCachePartner();

    MiniApp getMiniAppById(Integer id);

    void clearDomainCache(int partnerId);

    void clearPartnerCache(int partnerId);

    void clearAppCache();

    Partner getPartnerById(int partnerId);

    List<String> getDomainByPartnerId(int partnerId);

    void clearReviewerCache();

    boolean validatePartnerSignature(String msisdn, Partner partner, String appId, String transaction, String type, String pkg, String amount, long timestamp, String signature);

    boolean validatePartnerSignatureSso(String msisdn, Partner partner, String saToken, long timestamp, String signature);

    boolean validateSaToken(String saToken, String partnerToken);

    void deductAmountByAppId(String transactionId, int appId, double amount);

    void callbackParnerAgainByPaymentError(String dateStart, String dateEnd);
}
