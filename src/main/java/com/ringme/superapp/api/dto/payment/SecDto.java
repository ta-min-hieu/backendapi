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
public class SecDto {
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    private String uId;
    private String partnerId;
    private String serviceId;
    private String type;
    private String amount;
    private String packageId;
    private String transactionId;
    private String timestamp;
}
