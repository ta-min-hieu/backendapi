package com.ringme.superapp.api.dao.mysql.entity;

public class BirthdayStickerItem {
	private int itemId;
	private String packageId;
	private int itemType;
	private String itemImageUrl;
	private String itemVoiceUrl;
	public int getItemId() {
		return itemId;
	}
	public void setItemId(int itemId) {
		this.itemId = itemId;
	}
	
	
	public String getPackageId() {
		return packageId;
	}
	public void setPackageId(String packageId) {
		this.packageId = packageId;
	}
	public int getItemType() {
		return itemType;
	}
	public void setItemType(int itemType) {
		this.itemType = itemType;
	}
	public String getItemImageUrl() {
		return itemImageUrl;
	}
	public void setItemImageUrl(String itemImageUrl) {
		this.itemImageUrl = itemImageUrl;
	}
	public String getItemVoiceUrl() {
		return itemVoiceUrl;
	}
	public void setItemVoiceUrl(String itemVoiceUrl) {
		this.itemVoiceUrl = itemVoiceUrl;
	}
	
}
