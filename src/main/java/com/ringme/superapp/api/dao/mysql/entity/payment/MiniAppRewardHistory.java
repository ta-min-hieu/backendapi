package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.dto.lumicash.Request;
import com.ringme.superapp.api.dto.lumicash.Response;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MiniAppRewardHistory {
    private Long id;
    private String partnerTransaction;
    private int partnerId;
    private int miniappId;
    private int status;
    private String requestId;
    private String desMobile;
    private double transAmount;
    private String content;
    private String description;
    private String response;

    public MiniAppRewardHistory(MiniappRewardDto reward) {
        setHistoryBase(reward);
    }

    public MiniAppRewardHistory(MiniappRewardDto reward, Request request, Response response) {
        setHistoryBase(reward);

        requestId = request.getRequestId();

        if(response != null) {
            this.response = response.toString();
            if(response.getResponseCode().equals("01"))
                status = CacheKey.STATUS_CODE_SUCCESS;
        }
    }

    private void setHistoryBase(MiniappRewardDto reward) {
        partnerTransaction = reward.getTransactionId();
        partnerId = reward.getPartnerId();
        miniappId = reward.getAppId();
        status = CacheKey.STATUS_CODE_ERROR;
        desMobile = reward.getDesMobile();
        transAmount = reward.getTransAmountDouble();
        content = reward.getContent();
        description = reward.getDescription();
    }
}
