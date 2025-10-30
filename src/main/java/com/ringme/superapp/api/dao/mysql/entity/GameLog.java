package com.ringme.superapp.api.dao.mysql.entity;

import lombok.*;

import java.util.Date;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class GameLog {
    private int id;
    private int gameId;
    private String userId;
    private int score;
    private Date time;

}
