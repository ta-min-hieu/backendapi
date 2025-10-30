package com.ringme.superapp.api.dto.vas;

import com.google.gson.JsonObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang.StringUtils;

import java.util.List;
import java.util.Locale;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PackageElement {
    private String groupid = "2";
    private String vasType;
    private String productName;
    private String vasCode;
    private String description;
    private String fee = "";
    private String validityUnit = "";
    private String priority = "1";
    private String promotion = "1";
    private String shortCode;
    private String sortDesc;
    private String pathImageShow;
    private boolean isRegistered;
    private String regType;
    private JsonObject discountInfo = new JsonObject();

    public PackageElement(VasService v) {
        vasType = v.getGroupType();
        productName = v.getTitle();
        vasCode = v.getCode();
        description = v.getShortContent();

        List<Package> packages = v.getPackages();
        if(packages != null && !packages.isEmpty()) {
            Package p = packages.get(0);

            fee = p.getPrice();
            validityUnit = p.getValidityUnit();

            if (validityUnit.equalsIgnoreCase("Month"))
                validityUnit = "MONTHLY";
        }

        shortCode = v.getId();
        sortDesc = v.getShortContent();
        pathImageShow = v.getIconUrl();
        isRegistered = v.isRegistered();

        if (v.getDiscountInfo() != null)
            discountInfo = v.getDiscountInfo();

        regType = v.getRegType();
    }

    public PackageElement(String groupid, String validityUnit, String vasIconDomain, JsonObject discountInfo, Package p) {
        this.groupid = groupid;
        this.validityUnit = validityUnit;

        vasType = p.getServiceCode();
        productName = p.getShortName();
        vasCode = p.getCode();
        description = p.getDescription();
        fee = p.getPrice();
        shortCode = p.getId();
        sortDesc = p.getDescription();

        String url = p.getUrl();
        if (StringUtils.isNotEmpty(url) && !url.startsWith("http"))
            url = vasIconDomain + url;
        pathImageShow = url;

        isRegistered = false;

        this.discountInfo = discountInfo;
    }
}
