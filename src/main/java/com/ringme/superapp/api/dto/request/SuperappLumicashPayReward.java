package com.ringme.superapp.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SuperappLumicashPayReward {
    private Long partnerId;
    private Long appId;
    private String transactionId;
    @JsonProperty("DesMobile")
    private String desMobile;
    @JsonProperty("TransAmount")
    private Double transAmount;
    @JsonProperty("Content")
    private String content;
    @JsonProperty("Description")
    private String description;
    private Long timestamp;
    private String signature;
}
