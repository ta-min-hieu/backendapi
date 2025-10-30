package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dao.mysql.entity.payment.MiniAppRewardHistory;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dao.mysql.entity.payment.UserMpsSubscription;
import com.ringme.superapp.api.dto.payment.PackageInfo;

import java.util.List;

public interface PaymentLogService {
    void save(PaymentLog paymentLog);

    PaymentLog findByPartnerTx(Integer partnerId, String partnerTx);

    void updatePaymentStatus(PaymentLog paymentLog);

    void updateCallApiPartnerStatus(PaymentLog paymentLog);

    void store(UserMpsSubscription userMpsSubscription);

    List<PackageInfo> getPackagesByMsisdn(String msisdn);

    void save(MiniAppRewardHistory miniAppRewardHistory);

    void update(MiniAppRewardHistory miniAppRewardHistory);
}
