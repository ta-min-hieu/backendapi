package com.ringme.superapp.api.service.merchant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AddDataRequest {
    private String phoneNumber;
    private int numDay;
    private String numData;
}
