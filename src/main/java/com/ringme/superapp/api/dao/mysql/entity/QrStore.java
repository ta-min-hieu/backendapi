package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.Date;
@Data
public class QrStore {
	public static final String TABLE_NAME = "qr_store";

	private int idStore;
	private String nameStore;
	private String descStore;
	private int typeStore;
	private Date timeCreate;
	private Date timeStart;
	private Date timeEnd;
	private int percentDisc;
	private String textStore;
	private String username;
	private String note;
	private String textThanks;

}
