package com.ringme.superapp.web.dto.payment;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

@Data
public class PlainDto {
    @SerializedName("uid")
    private String userId;
    @SerializedName("appid")
    private int miniAppId;
    private int type;
    private double amount;
    @SerializedName("pkg")
    private String packageCode;
    private String sub;
    @SerializedName("tid")
    private String partnerTransaction;
    @SerializedName("t")
    private long timestamp;
    @SerializedName("pid")
    private int partnerId;
    private String action; // command: charge || cancel
    private Integer displayLayout;
    private String language;

    public String getLanguage() {
        if(language != null && (language.equalsIgnoreCase("en") || language.equalsIgnoreCase("fr") || language.equalsIgnoreCase("rn")))
            return language;
        return "en";
    }
}
