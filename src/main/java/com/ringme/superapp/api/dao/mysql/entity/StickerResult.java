package com.ringme.superapp.api.dao.mysql.entity;

import java.util.List;

public class StickerResult {
	private List<Sticker> lsSticker;
	List<Integer> listNew;
	List<Integer> listDisabled;
	List<Integer> listDeleted;
	long storeNumber = 0;

	public List<Sticker> getLsSticker() {
		return lsSticker;
	}

	public void setLsSticker(List<Sticker> lsSticker) {
		this.lsSticker = lsSticker;
	}

	public List<Integer> getListNew() {
		return listNew;
	}

	public void setListNew(List<Integer> listNew) {
		this.listNew = listNew;
	}

	public List<Integer> getListDisabled() {
		return listDisabled;
	}

	public void setListDisabled(List<Integer> listDisabled) {
		this.listDisabled = listDisabled;
	}

	public List<Integer> getListDeleted() {
		return listDeleted;
	}

	public void setListDeleted(List<Integer> listDeleted) {
		this.listDeleted = listDeleted;
	}

	public long getStoreNumber() {
		return storeNumber;
	}

	public void setStoreNumber(long storeNumber) {
		this.storeNumber = storeNumber;
	}

}
