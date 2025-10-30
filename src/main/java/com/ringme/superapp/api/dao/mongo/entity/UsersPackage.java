package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Document(collection = "users_package")
public class UsersPackage {
	public static final int PACKAGE_ID_DEACTIVE = 0;
	public static final int PACKAGE_ID_ACTIVE = 1;
	public static final int PACKAGE_ID_PENDING = 2;

	public static final int ROOT_PACKAGE_ID = 0;
	public static final int HSSV_PACKAGE_ID = 1;
	public static final int USA_PACKAGE_ID = 2;
	public static final int EXTERNAL_PACKAGE_ID = 3;
	
	public static final int INTERNATION_GIFT = 4;
	public static final int INTERNATION_VIETTEL_1 = 5;
	public static final int INTERNATION_VIETTEL_2 = 6;
	public static final int INTERNATION_VIETTEL_3 = 7;
	public static final int INTERNATION_VIETNAM = 8;

	public static final int ROAMING_10 = 11;
	public static final int ROAMING_11 = 12;
	public static final int ROAMING_12 = 13;
	public static final int ROAMING_13 = 14;
	public static final int ROAMING_14 = 15;

	public static final String USD_UNIT = "USD";
	public static final String VND_UNIT = "VND";
	public static final String SECOND_UNIT = "SECOND";

	private int packageId;
	private String title_vi;
	private String desc_vi;
	private String desc_vi_v3;
	private String desc_en_v3;
	private String title_en;
	private String desc_en;
	private String alert_vi;
	private String alert_en;
	private String avatar;
	private Double amount;
	private Double price;
	private String convert_unit;
	private int duration;
	private String market;
	private Date createdAt;
	private Integer regFreeNum;
	private Integer priority;
	private Integer called_limited;
	private Double external_amount;
	private String alert_fakemo_en;
	private String alert_fakemo_vi;
	private String fakemo_cmd;

	/* KB CALLOUT GLOBAL */
	private String mins_vi;
	private String mins_en;
	private String number_vi;
	private String number_en;
	private String price_vi;
	private String price_en;
	private Integer hot;
	private Integer gift;

	public int getPackageId() {
		return packageId;
	}

	public void setPackageId(int packageId) {
		this.packageId = packageId;
	}

	public String getTitle_vi() {
		return title_vi;
	}

	public void setTitle_vi(String title_vi) {
		this.title_vi = title_vi;
	}

	public String getDesc_vi() {
		return desc_vi;
	}

	public void setDesc_vi(String desc_vi) {
		this.desc_vi = desc_vi;
	}

	public String getTitle_en() {
		return title_en;
	}

	public void setTitle_en(String title_en) {
		this.title_en = title_en;
	}

	public String getDesc_en() {
		return desc_en;
	}

	public void setDesc_en(String desc_en) {
		this.desc_en = desc_en;
	}

	public int getDuration() {
		return duration;
	}

	public void setDuration(int duration) {
		this.duration = duration;
	}

	public String getMarket() {
		return market;
	}

	public void setMarket(String market) {
		this.market = market;
	}

	public Date getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Date createdAt) {
		this.createdAt = createdAt;
	}

	public Double getAmount() {
		return amount;
	}

	public void setAmount(Double amount) {
		this.amount = amount;
	}

	public Double getPrice() {
		return price;
	}

	public void setPrice(Double price) {
		this.price = price;
	}

	public String getConvert_unit() {
		return convert_unit;
	}

	public void setConvert_unit(String convert_unit) {
		this.convert_unit = convert_unit;
	}

	public String getAlert_vi() {
		return alert_vi;
	}

	public void setAlert_vi(String alert_vi) {
		this.alert_vi = alert_vi;
	}

	public String getAlert_en() {
		return alert_en;
	}

	public void setAlert_en(String alert_en) {
		this.alert_en = alert_en;
	}

	public String getAvatar() {
		return avatar;
	}

	public void setAvatar(String avatar) {
		this.avatar = avatar;
	}

	public Integer getRegFreeNum() {
		return regFreeNum;
	}

	public void setRegFreeNum(Integer regFreeNum) {
		this.regFreeNum = regFreeNum;
	}

	public Integer getPriority() {
		return priority;
	}

	public void setPriority(Integer priority) {
		this.priority = priority;
	}

	public Integer getCalled_limited() {
		return called_limited;
	}

	public void setCalled_limited(Integer called_limited) {
		this.called_limited = called_limited;
	}

	public Double getExternal_amount() {
		return external_amount;
	}

	public void setExternal_amount(Double external_amount) {
		this.external_amount = external_amount;
	}

	public boolean isRoamingPkg() {
		return packageId >= ROAMING_10 && packageId <= ROAMING_14;
	}

	public boolean isInternationalPkg() {
		return (packageId >= INTERNATION_VIETTEL_1 && packageId <= INTERNATION_VIETNAM);
	}

	public boolean isWhitelistInternationLimitedCalled() {
		return (packageId == UsersPackage.INTERNATION_VIETTEL_1
				|| packageId == UsersPackage.INTERNATION_VIETTEL_2
				|| packageId == UsersPackage.INTERNATION_VIETTEL_3);
	}

	public boolean isAllowCancelPkg() {
		return !(isInternationalPkg()) && !(isRoamingPkg());
	}

	public String getDesc_vi_v3() {
		return desc_vi_v3;
	}

	public void setDesc_vi_v3(String desc_vi_v3) {
		this.desc_vi_v3 = desc_vi_v3;
	}

	public String getDesc_en_v3() {
		return desc_en_v3;
	}

	public void setDesc_en_v3(String desc_en_v3) {
		this.desc_en_v3 = desc_en_v3;
	}

	public String getAlert_fakemo_en() {
		return alert_fakemo_en;
	}

	public void setAlert_fakemo_en(String alert_fakemo_en) {
		this.alert_fakemo_en = alert_fakemo_en;
	}

	public String getAlert_fakemo_vi() {
		return alert_fakemo_vi;
	}

	public void setAlert_fakemo_vi(String alert_fakemo_vi) {
		this.alert_fakemo_vi = alert_fakemo_vi;
	}

	public String getFakemo_cmd() {
		return fakemo_cmd;
	}

	public void setFakemo_cmd(String fakemo_cmd) {
		this.fakemo_cmd = fakemo_cmd;
	}

	public String getMins_vi() {
		return mins_vi;
	}

	public void setMins_vi(String mins_vi) {
		this.mins_vi = mins_vi;
	}

	public String getMins_en() {
		return mins_en;
	}

	public void setMins_en(String mins_en) {
		this.mins_en = mins_en;
	}

	public String getNumber_vi() {
		return number_vi;
	}

	public void setNumber_vi(String number_vi) {
		this.number_vi = number_vi;
	}

	public String getNumber_en() {
		return number_en;
	}

	public void setNumber_en(String number_en) {
		this.number_en = number_en;
	}

	public Integer getHot() {
		return hot;
	}

	public void setHot(Integer hot) {
		this.hot = hot;
	}

	public Integer getGift() {
		return gift;
	}

	public void setGift(Integer gift) {
		this.gift = gift;
	}

	public boolean isGift() {
		return (gift != null && gift == 1);
	}

	public boolean isHot() {
		return (hot != null && hot == 1);
	}

	public String getPrice_vi() {
		return price_vi;
	}

	public void setPrice_vi(String price_vi) {
		this.price_vi = price_vi;
	}

	public String getPrice_en() {
		return price_en;
	}

	public void setPrice_en(String price_en) {
		this.price_en = price_en;
	}
	
	
}
