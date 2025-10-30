package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "blocked_v4")
public class Blocked {
	@Id
	private String id;
	private String subscriber;
	private String msisdn;
	private Integer blockChat;
	private Integer blockPush;
}
