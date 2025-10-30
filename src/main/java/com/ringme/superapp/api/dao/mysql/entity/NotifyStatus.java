package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class NotifyStatus {
	private int id;
	private String from_notify;
	private String to_notify;
	private String type_notify;
	private int status;
}
