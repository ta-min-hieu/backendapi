package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.ringme.superapp.api.common.CacheKey;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.log4j.Log4j2;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Log4j2
public class UserMpsSubscription {
    private Integer id;
    private String phone;
    private String packageCode;
    private Integer status; // 0 - inactive, 1 - active, 2 - pending
    private String sub;
    private Date expiredAt;
    private Date registrationAt;
    private Date renewAt;
    private String transactionId;

    public UserMpsSubscription(PaymentLog paymentLog, MpsPackage mpsPackage) {
        int type = paymentLog.getPaymentType();

        phone = paymentLog.getUserPhone();
        packageCode = paymentLog.getPackageCode();
        sub = mpsPackage.getSub();
        transactionId = paymentLog.getPartnerTransaction();

        if(type == CacheKey.TYPE_CANCEL_SERVICE) {
            expiredAt = new Date();
            status = 0;
        } else if(type == CacheKey.TYPE_PAYMENT_OR_REGISTER) {
            status = 1;
            registrationAt = new Date();
            expiredAt = getExpiredDate(registrationAt, mpsPackage.getCycle());
        } else if (type == CacheKey.TYPE_EXTENSION) {
            renewAt = new Date();
            expiredAt = getExpiredDate(renewAt, mpsPackage.getCycle());

            if(paymentLog.getStatus() == 404)
                status = 2;
            else
                status = 1;
        } else
            log.error("Unknown type|{}", type);
    }

    private Date getExpiredDate(Date startDate, int cycle) {
        LocalDateTime localDateTime = startDate.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        LocalDateTime expiredLocalDateTime = localDateTime.plusDays(cycle);
        return Date.from(expiredLocalDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}
