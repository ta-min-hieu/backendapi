package com.ringme.superapp.api.dto.lumicash;

import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Request {
    private String RequestId;
    private String RequestDate;
    private String PartnerCode;
    private String DesMobile;
    private double TransAmount;
    private String Content;
    private String Description;
    private String Signature;

    public Request(MiniappRewardDto reward, MiniApp miniapp) {
        DesMobile = reward.getDesMobile();
        TransAmount = reward.getTransAmountDouble();
        Content = reward.getContent();
        Description = reward.getDescription();
        PartnerCode = miniapp.getEwalletCode();
    }
}
