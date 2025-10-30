package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
//superapp_cms.tbl_partner
public class Partner implements Serializable {
    private Integer id;
    private String name;
    private Integer status;
    private String token;
//    private String callbackUrl;
    private String description;
}
