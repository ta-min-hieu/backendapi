package com.ringme.superapp.api.dto.payment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ringme.superapp.api.utils.SecurityUtil;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MiniappPaymentDto {
    private String saUser;
    private String partnerId;
    private int appId;
    private String transaction;
    private int type;
    private String packageCode;
    private Double amount;
    private long ts;
    private String action;
    private int displayLayout;
    private String signature;

    private String saToken;

    private String partnerToken;

    public String getSignature() {
        return SecurityUtil.md5Encrypt(saUser + partnerId + appId + transaction + type + packageCode + amount + ts + partnerToken);
    }
}
