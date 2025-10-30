package com.ringme.superapp.api.dto;

import lombok.Data;

@Data
public class IOSEntity {
	private String app;
	private String from;
	private String body;
	private String regid;
	private String msisdn;
	private String name;
	private String messageType;
	private String unread;
	private String msgid;
	private String profile;
	private int revision;
	private String title;
	private String os_version;
	private String feed_id;
	private int mask;
	private String action;
}
