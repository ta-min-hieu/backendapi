package com.ringme.superapp.api.feature.luckywheel.dao;

import lombok.Builder;
import lombok.Data;


@Data
@Builder
public class SecretCell {
    private String rewardKey;
    private float percent;
    private String rewardName;
    private String rewardType;
    private float rewardValue;
    private int rewardPerDay;
    private String popupIcon;
    private String popupTitle;
    private String popupDesc;
    private String popupCloseLabel;

}
