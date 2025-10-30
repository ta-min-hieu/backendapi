package com.ringme.superapp.api.feature.luckywheel.dao.model;

import com.ringme.superapp.api.feature.luckywheel.dao.SecretCell;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WheelCell {
    private int id;
    private String rewardKey;
    private float percent;
    private float percent_special;
    private String rewardName;
    private String rewardType;
    private float rewardValue;
    private int rewardPerDay;
    private int totalReward;
    private String popupIcon;
    private String popupTitle;
    private String popupDesc;
    private String popupCloseLabel;
    private SecretCell secretCell;
    private String link;
    private int priority;
    private int prizeId;
    private String prizeCode;
    private String note;
    private double odd;
    private String popupDesc_fr;
    private String popupDesc_rn;
    private int curReward;
}
