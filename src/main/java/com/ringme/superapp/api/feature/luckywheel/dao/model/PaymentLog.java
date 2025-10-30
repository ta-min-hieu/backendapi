package com.ringme.superapp.api.feature.luckywheel.dao.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import lombok.Data;
import org.springframework.lang.Nullable;

@Data
public class PaymentLog {
    private String transaction;
    private String type;
    private String saUser;
    @SerializedName("package")
    @JsonProperty("package")
    private String package_code;
    private String appId;
    private String amount;
    private String status;
    private String time;
    private String detail;
    @Nullable
    private String expired;
}
