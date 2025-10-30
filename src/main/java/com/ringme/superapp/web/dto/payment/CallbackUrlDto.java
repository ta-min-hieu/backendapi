package com.ringme.superapp.web.dto.payment;

import lombok.Data;

@Data
public class CallbackUrlDto {
    private String callbackUrl;
    private String data;
}
