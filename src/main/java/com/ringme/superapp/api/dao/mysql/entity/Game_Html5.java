package com.ringme.superapp.api.dao.mysql.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import org.springframework.data.annotation.Id;

@NoArgsConstructor
@AllArgsConstructor
@Getter@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Game_Html5 {

    // `id` int(11) NOT NULL AUTO_INCREMENT,
    // `title` varchar(1000) DEFAULT NULL,
    // `desc` varchar(1000) DEFAULT NULL,
    // `link_game` varchar(1000) DEFAULT '0',
    // `game_type` varchar(400) DEFAULT NULL,
    // `thumb` varchar(1000) DEFAULT NULL,
    // `orientation` int(1) DEFAULT '0',
    // `created_date` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    // `coutry_code` varchar(512) NOT NULL,
    // `status` int(1) DEFAULT '0',
    // `client_type` varchar(1000) DEFAULT NULL
    @Id
    private Integer id;
    private String name;
    private String link;
    private String description;
    private String created_date;
    private String uploaded_date;
    private String category;
    private int recommend;
    private String banner;
    private String icon;
    private int visible;
    private String order;
    private String font;
}
