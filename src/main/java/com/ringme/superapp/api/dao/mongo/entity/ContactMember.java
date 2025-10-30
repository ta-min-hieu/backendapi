package com.ringme.superapp.api.dao.mongo.entity;

import java.io.Serializable;

public class ContactMember implements Serializable {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public ContactMember() {
		
	}
	public ContactMember(String name, String msisdn) {
		this.name = name;
		this.msisdn = msisdn;
	}
	
	private String name;
	private String msisdn;
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getMsisdn() {
		return msisdn;
	}
	public void setMsisdn(String msisdn) {
		this.msisdn = msisdn;
	}
	
	
}
