package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class MiniApp {
    private Integer id;
    private String icon;
    private String title;
    private Integer type;
    private Integer priority;
    private Integer status; //0: New 1: InReview 2: Approved -1: Rejected -2: Deleted
    private String url;
    private Integer partnerId;
    private Integer enable = 1;
    private String deeplink;
    private Long serviceId;
    private int ios_back_touch;
    private int is_horizontal;
    private int screentype;
    private int ic_header_style;
    private double prepaidAmount;
    private String ewalletCode;
    private String walletUser;
    private String walletPass;
    private String walletMackey;
    private String callbackUrl;

    public String getEwalletCode() {
        if(ewalletCode != null && ewalletCode.isEmpty())
            return null;
        return ewalletCode;
    }

    public String getWalletUser() {
        if(walletUser != null && walletUser.isEmpty())
            return null;
        return walletUser;
    }

    public String getWalletPass() {
        if(walletPass != null && walletPass.isEmpty())
            return null;
        return walletPass;
    }

    public String getWalletMackey() {
        if(walletMackey != null && walletMackey.isEmpty())
            return null;
        return walletMackey;
    }
}
