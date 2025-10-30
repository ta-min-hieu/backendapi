package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@Document(collection = "anonymous_regid")
public class AnonymousRegId {
	private String uuid;
	private String regid;
	private String packageId;
	private Integer active;
	private String language;
	private String country;
	private Integer revision;
	private String platform;
	private String provision;
	private String os_version;
	private Date lastUpdate;
}
