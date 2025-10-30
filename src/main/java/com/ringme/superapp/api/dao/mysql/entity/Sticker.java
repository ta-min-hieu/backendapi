package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.Date;
@Data
public class Sticker {
	private int id;
	private String name;
	private String sticker_url;
	private String icon_url;
	private String preview_url;
	private int item_total;
	private int type;
	private int tick;
	private int isNew;
	private int order;
	private int active;
	private int general;
	private Date modifyDate;
	private Date modifyItem;


}
