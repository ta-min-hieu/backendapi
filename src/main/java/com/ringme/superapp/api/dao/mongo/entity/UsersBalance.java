package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;
import java.util.List;

@Document(collection = "users_balance")
public class UsersBalance {
	private String username;
	private int packageId;
	private Double balance;
	private String unit;
	private String market;
	private int status;
	private int priority;
	private Date startDate;
	private Date endDate;
	private Integer whitelist_status = 0;
	private Integer regFreeNum;
	private String freeNum;
	private List<String> called_allow;
	private Integer called_limited;

	@Field(value = "external_balance")
	private Double externalBalance;

	private String title_vi;
	private String title_en;
	private Integer total_sms;
	private Integer gift;
	private Integer hot;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public int getPackageId() {
		return packageId;
	}

	public void setPackageId(int packageId) {
		this.packageId = packageId;
	}

	public Double getBalance() {
		return balance;
	}

	public void setBalance(Double balance) {
		this.balance = balance;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public int getPriority() {
		return priority;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public String getMarket() {
		return market;
	}

	public void setMarket(String market) {
		this.market = market;
	}

	public Date getStartDate() {
		return startDate;
	}

	public void setStartDate(Date startDate) {
		this.startDate = startDate;
	}

	public Date getEndDate() {
		return endDate;
	}

	public void setEndDate(Date endDate) {
		this.endDate = endDate;
	}

	public String getFreeNum() {
		return freeNum;
	}

	public void setFreeNum(String freeNum) {
		this.freeNum = freeNum;
	}

	public int getStatus() {
		return status;
	}

	public void setStatus(int status) {
		this.status = status;
	}

	public Integer getWhitelist_status() {
		return whitelist_status;
	}

	public void setWhitelist_status(Integer whitelist_status) {
		this.whitelist_status = whitelist_status;
	}

	public Integer getRegFreeNum() {
		return regFreeNum;
	}

	public void setRegFreeNum(Integer regFreeNum) {
		this.regFreeNum = regFreeNum;
	}

	public List<String> getCalled_allow() {
		return called_allow;
	}

	public void setCalled_allow(List<String> called_allow) {
		this.called_allow = called_allow;
	}

	public Integer getCalled_limited() {
		return called_limited;
	}

	public void setCalled_limited(Integer called_limited) {
		this.called_limited = called_limited;
	}

	public Double getExternalBalance() {
		return externalBalance;
	}

	public void setExternalBalance(Double externalBalance) {
		this.externalBalance = externalBalance;
	}

	public boolean isPkgInternationOnlyAllowSetViettelNumber() {
		return ((packageId >= UsersPackage.INTERNATION_VIETTEL_1) && (packageId <= UsersPackage.INTERNATION_VIETTEL_3));
	}

	public boolean isPkgInternationAllowSetVNNumber() {
		return packageId == UsersPackage.INTERNATION_VIETNAM;
	}

	public boolean isGlobalPkg() {
		return (packageId >= UsersPackage.INTERNATION_VIETTEL_1 && packageId <= UsersPackage.INTERNATION_VIETNAM);
	}

	public boolean isCalledListContaint(String msisdn) {
		return (called_allow != null && called_allow.contains(msisdn));
	}

	public boolean isRoamingPkg() {
		return packageId >= UsersPackage.ROAMING_10 && packageId <= UsersPackage.ROAMING_14;
	}

	public String getTitle_vi() {
		return title_vi;
	}

	public void setTitle_vi(String title_vi) {
		this.title_vi = title_vi;
	}

	public String getTitle_en() {
		return title_en;
	}

	public void setTitle_en(String title_en) {
		this.title_en = title_en;
	}

	public Integer getTotal_sms() {
		return total_sms;
	}

	public void setTotal_sms(Integer total_sms) {
		this.total_sms = total_sms;
	}

	public Integer getGift() {
		return gift;
	}

	public void setGift(Integer gift) {
		this.gift = gift;
	}

	public Integer getHot() {
		return hot;
	}

	public void setHot(Integer hot) {
		this.hot = hot;
	}

	public boolean isGift() {
		return gift != null && gift == 1;
	}

	public boolean isHot() {
		return hot != null && hot == 1;
	}
}
