package com.ringme.superapp.api.dao.mysql.entity;

import java.util.Date;

public class PrizeVQMM {
	private int id;
	private String name;
	private int max_total_prize;
	private int total_prize;
	private Date modification_date;
	private String content;
	private int percent;
	private String properties;
	
	public PrizeVQMM(){}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public int getMax_total_prize() {
		return max_total_prize;
	}

	public void setMax_total_prize(int max_total_prize) {
		this.max_total_prize = max_total_prize;
	}

	public int getTotal_prize() {
		return total_prize;
	}

	public void setTotal_prize(int total_prize) {
		this.total_prize = total_prize;
	}

	public Date getModification_date() {
		return modification_date;
	}

	public void setModification_date(Date modification_date) {
		this.modification_date = modification_date;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public int getPercent() {
		return percent;
	}

	public void setPercent(int percent) {
		this.percent = percent;
	}

	public String getProperties() {
		return properties;
	}

	public void setProperties(String properties) {
		this.properties = properties;
	}
	
	
	

}
