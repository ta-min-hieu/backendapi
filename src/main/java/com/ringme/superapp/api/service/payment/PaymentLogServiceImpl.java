package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dao.mysql.entity.payment.MiniAppRewardHistory;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dao.mysql.entity.payment.UserMpsSubscription;
import com.ringme.superapp.api.dao.mysql.payment.PaymentLogDao;
import com.ringme.superapp.api.dto.payment.PackageInfo;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Log4j2
public class PaymentLogServiceImpl implements PaymentLogService {
    @Autowired
    PaymentLogDao paymentLogDao;

    @Override
    public void save (PaymentLog paymentLog) {
        paymentLogDao.save(paymentLog);
    }

    @Override
    public PaymentLog findByPartnerTx(Integer partnerId, String partnerTx) {
        return paymentLogDao.getPaymentLogByPartnerTx(partnerId, partnerTx);
    }

    @Override
    public void updatePaymentStatus(PaymentLog paymentLog) {
        paymentLogDao.update(paymentLog);
    }

    @Override
    public void updateCallApiPartnerStatus(PaymentLog paymentLog) {
        paymentLogDao.updateCallApiPartnerStatus(paymentLog);
    }

    @Override
    public void store(UserMpsSubscription userMpsSubscription) {
        String phone = userMpsSubscription.getPhone();

        UserMpsSubscription u = paymentLogDao.getUserMpsSubscription(phone, userMpsSubscription.getSub());
        if(u == null)
            paymentLogDao.save(userMpsSubscription);
        else
            paymentLogDao.update(userMpsSubscription);

        paymentLogDao.clearCachePackagesByMsisdn(phone);
    }

    @Override
    public List<PackageInfo> getPackagesByMsisdn(String msisdn) {
        return paymentLogDao.getPackagesByMsisdn(msisdn);
    }

    @Override
    public void save(MiniAppRewardHistory miniAppRewardHistory) {
        paymentLogDao.save(miniAppRewardHistory);
    }

    @Override
    public void update(MiniAppRewardHistory miniAppRewardHistory) {
        paymentLogDao.update(miniAppRewardHistory);
    }
}
