package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;

@Document(collection = "superapp_cover")
@Data
public class SuperappCover {
	@Id
	private String id;
	@Field
	private String uname;
	@Field
	private String path;
	@Field
	private Date created;
	@Field
	private String mediasrv;
	@Field
	private Integer status;
}
