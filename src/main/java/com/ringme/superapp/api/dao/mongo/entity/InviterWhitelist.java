package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;

@Data
public class InviterWhitelist {
	private String msisdn;
	private String[] flag;


}
