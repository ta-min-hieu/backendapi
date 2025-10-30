package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;

@Data
public class ProfileMessage {
	
	@Id
	private String id;
	@Field
	private String sid;
	@Field
	private String uname;
	@Field
	private Date created;
	@Field
	private String path;
	@Field
	private String mediasrv;
	@Field
	private String thumb;

}
