package com.ringme.superapp.api.dto;

import java.util.List;

public class JsonStickerCollection {

	private String storeName;
	private int storeNumber;
	private String storeAvatar;
	private String storeIcon;
	private List<Integer> newCollections;
	private List<Integer> deletedCollections;
	private List<Integer> disabledCollections;

	public String getStoreName() {
		return storeName;
	}

	public void setStoreName(String storeName) {
		this.storeName = storeName;
	}

	public int getStoreNumber() {
		return storeNumber;
	}

	public void setStoreNumber(int storeNumber) {
		this.storeNumber = storeNumber;
	}

	public String getStoreAvatar() {
		return storeAvatar;
	}

	public void setStoreAvatar(String storeAvatar) {
		this.storeAvatar = storeAvatar;
	}

	public String getStoreIcon() {
		return storeIcon;
	}

	public void setStoreIcon(String storeIcon) {
		this.storeIcon = storeIcon;
	}

	public List<Integer> getNewCollections() {
		return newCollections;
	}

	public void setNewCollections(List<Integer> newCollections) {
		this.newCollections = newCollections;
	}

	public List<Integer> getDeletedCollections() {
		return deletedCollections;
	}

	public void setDeletedCollections(List<Integer> deletedCollections) {
		this.deletedCollections = deletedCollections;
	}

	public List<Integer> getDisabledCollections() {
		return disabledCollections;
	}

	public void setDisabledCollections(List<Integer> disabledCollections) {
		this.disabledCollections = disabledCollections;
	}

}
