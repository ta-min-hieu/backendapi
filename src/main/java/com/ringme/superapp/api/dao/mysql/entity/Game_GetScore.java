package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Setter @Getter
public class Game_GetScore {
    private String id;
    private int game_id;
    private String user_id;
    private int score;
    private String date;
}
