package com.ringme.superapp.api.dao.mysql.entity;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Game_Category {
    private int id;
    private String name;
    private String created_date;
    private String uploaded_date;
    private String order;
    private String icon;
    private int status;

}
