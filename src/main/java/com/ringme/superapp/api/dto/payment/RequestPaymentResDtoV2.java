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
public class RequestPaymentResDtoV2 {
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    private String ResponseCode;
    private String ResponseMessage;
}
