package com.ringme.superapp.api.feature.luckywheel.queue;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddTurnDto {
    private String src;
    private String msisdn;
    private Integer turn;
    private String note;
    private String vasPackage;
    private String price;
}
