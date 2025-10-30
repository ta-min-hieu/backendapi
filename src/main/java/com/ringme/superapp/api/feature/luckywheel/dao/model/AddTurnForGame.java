package com.ringme.superapp.api.feature.luckywheel.dao.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class AddTurnForGame {
    private String msisdn;
    private String game_id;
    private int turn;
}
