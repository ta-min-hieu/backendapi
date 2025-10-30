package com.ringme.superapp.api.dao.mysql.entity.telemor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppBanner {
    private Integer id;
    private String bnPosition;
    private String imageUrl;
    private String deepLink;
    private String btnLabel;
}
