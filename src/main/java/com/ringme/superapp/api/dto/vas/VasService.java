package com.ringme.superapp.api.dto.vas;

import com.google.gson.JsonObject;
import lombok.Data;

import java.util.List;
@Data
public class VasService {
    private String id;
    private String code;
    private String title;
    private String status;
    private String groupCode;
    private String groupType;
    private String regType;
    private String iconUrl;
    private String bannerListUrl;
    private String shortContent;
    private String fullContent;
    private String refVal1;
    private String refVal2;
    private List<Package> packages;
    private boolean registered;
    private JsonObject discountInfo;

    private String groupId;
    private String groupNameStr;
    private String price;
}
