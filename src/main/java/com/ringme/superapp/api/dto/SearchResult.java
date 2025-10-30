package com.ringme.superapp.api.dto;

public class SearchResult {
	private String msisdn;
	private String name;
	private String status;
	private int gender;
	private String birthdayStr;
	private int age;
	private String lastChangeAvatar;
	public String getMsisdn() {
		return msisdn;
	}
	public void setMsisdn(String msisdn) {
		this.msisdn = msisdn;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public int getGender() {
		return gender;
	}
	public void setGender(int gender) {
		this.gender = gender;
	}
	public String getBirthdayStr() {
		return birthdayStr;
	}
	public void setBirthdayStr(String birthdayStr) {
		this.birthdayStr = birthdayStr;
	}
	public int getAge() {
		return age;
	}
	public void setAge(int age) {
		this.age = age;
	}
	public String getLastChangeAvatar() {
		return lastChangeAvatar;
	}
	public void setLastChangeAvatar(String lastChangeAvatar) {
		this.lastChangeAvatar = lastChangeAvatar;
	}
	
}
