package com.ringme.superapp.api.dto.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DataConfirmOtp {
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    private String RequestId;
    private String partnerId;
    private String userId;
    private String userPhone;
    private String transactionId;
    private String ServiceId;
    private String type;
    private String amount;
    private String CreatedDate;
    private String description;
    private String signature;
}
