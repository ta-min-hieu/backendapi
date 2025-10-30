package com.ringme.superapp.api.dto;

import lombok.Data;

@Data
public class AndroidEntity {
	private String app;
	private String title;
	private String body;
	private String regid;
	private String msisdn;
	private String msgid;
	private String action;
	private String payload_code;
	private String payload_receiver;
	private int revision;
}
