package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter@Setter
public class Game_By_Category {
    private int id;
    private Game_Html5 gameHtml5;
    private Game_Category category;
}
