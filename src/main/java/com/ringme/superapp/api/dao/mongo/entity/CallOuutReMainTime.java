package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "call_out_remaintime")
public class CallOuutReMainTime {
	private String username;
	private Long remain;
	private Integer money;
}
