package com.ringme.superapp.api.dao.mysql.entity.telemor;

import java.util.List;

public class CmsTelemorBanner {
    private String id;
    private String href;
    private String deepLink;
    private String imgUrl;
    private List<BannerDesItem> description;

    public List<BannerDesItem> getDescription() {
        return description;
    }

    public void setDescription(List<BannerDesItem> description) {
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getHref() {
        return href;
    }

    public void setHref(String href) {
        this.href = href;
    }

    public String getDeepLink() {
        return deepLink;
    }

    public void setDeepLink(String deepLink) {
        this.deepLink = deepLink;
    }

    public String getImgUrl() {
        return imgUrl;
    }

    public void setImgUrl(String imgUrl) {
        this.imgUrl = imgUrl;
    }


}
