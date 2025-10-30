package com.ringme.superapp.api.service.merchant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TopUpRequest {
    private Integer actionType;
    private String msisdn;
    private String amount;
}
