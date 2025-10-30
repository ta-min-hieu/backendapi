package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
//superapp.tbl_mini_app_package
public class MpsPackage {
    private Long id;
    private String name;
    private Integer type;   // 0: mps, 1: wallet
    private String code;
    private Double price;
    private Integer status; // -1: deleted, 0: in-active; 1: submitted, 2: active
    private Integer sms; // co gui sms-otp? 0: no, 1: otp sa, 2: otp mps
    private Integer autoRenew; // 0: no, 1: yes
    private String description;
    private Integer partnerId;
    private Integer appId;
    private String ser;
    private String sub;
    private String command;
    private String cate;
    private Integer cycle;
    private Long createdBy;
    private Long updatedBy;
    private Date createdAt;
    private Date updatedAt;
    private Date submittedAt;
}
