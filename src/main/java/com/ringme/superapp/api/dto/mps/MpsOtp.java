package com.ringme.superapp.api.dto.mps;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

@Getter
@Setter
public class MpsOtp {
    private int code;
    private String requestID;
    private String type;
    private String sub;
    private String msisdn;
    @NotBlank( message = "Otp code may not blank")
    private String otp;
    private String packCode;
    private String price;

}
