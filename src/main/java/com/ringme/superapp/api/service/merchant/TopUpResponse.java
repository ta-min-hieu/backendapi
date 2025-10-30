package com.ringme.superapp.api.service.merchant;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TopUpResponse implements Serializable {
    @JsonProperty(value = "responseCode")
    private Integer responseCode;
    @JsonProperty(value = "message")
    private String message;
    @JsonProperty(value = "errorCode")
    private String errorCode;
    @JsonProperty(value = "transId")
    private String transId;
}
