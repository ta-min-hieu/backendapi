package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Document(collection = "call_out_charging")
public class CallOutChargringMPS {

	private String username;
	private int charge_amount;
	private Date charge_time;
	private String charge_result;
	private String charge_reason;
	private String charge_duration;
	private String request;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public int getCharge_amount() {
		return charge_amount;
	}

	public void setCharge_amount(int charge_amount) {
		this.charge_amount = charge_amount;
	}

	public Date getCharge_time() {
		return charge_time;
	}

	public void setCharge_time(Date charge_time) {
		this.charge_time = charge_time;
	}

	public String getCharge_result() {
		return charge_result;
	}

	public void setCharge_result(String charge_result) {
		this.charge_result = charge_result;
	}

	public String getCharge_reason() {
		return charge_reason;
	}

	public void setCharge_reason(String charge_reason) {
		this.charge_reason = charge_reason;
	}

	public String getCharge_duration() {
		return charge_duration;
	}

	public void setCharge_duration(String charge_duration) {
		this.charge_duration = charge_duration;
	}

	public String getRequest() {
		return request;
	}

	public void setRequest(String request) {
		this.request = request;
	}

}
