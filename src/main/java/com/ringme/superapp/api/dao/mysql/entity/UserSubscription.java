package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.Date;

@Data
public class UserSubscription {
	private String users_username;
	private int sub_id;
	private String chatDomain;
	private String fileDomain;
	private String description;

	private String kservice;
	private String kmedia;
	private String kimage;
	private String country;
	private Date sub_end_date;

	private int status;

	private String domain_on_media;


}
