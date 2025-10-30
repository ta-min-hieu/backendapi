package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;

@Data
public class BackupMessage {
	@Id
	private String id;
	@Field
	private String username;
	@Field
	private String path;
	@Field
	private String mediasrv;
	@Field
	private Long capacity;
	@Field
	private int status;
	@Field
	private Date create_date;
}
