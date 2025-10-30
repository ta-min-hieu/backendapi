package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;

@Data
public class DownloadSticker {
	private String msisdn;
	private String token;
	private int stickerid;
	private String timestamp;
	private String security;

}
