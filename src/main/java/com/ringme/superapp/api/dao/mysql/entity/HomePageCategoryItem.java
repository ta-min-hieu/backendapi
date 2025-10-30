package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HomePageCategoryItem {
    private Integer id;
    private String api;
    private String deeplink;
    private Integer layout;
    private String title;
    private Integer position;
}
