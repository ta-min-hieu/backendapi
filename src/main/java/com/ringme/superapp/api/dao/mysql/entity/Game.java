package com.ringme.superapp.api.dao.mysql.entity;

public class Game {
	private int id;
	private String name;
	private int status;
	private int banner_enable;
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
	public int getStatus() {
		return status;
	}
	public void setStatus(int status) {
		this.status = status;
	}
	public int getBanner_enable() {
		return banner_enable;
	}
	public void setBanner_enable(int banner_enable) {
		this.banner_enable = banner_enable;
	}
	
	
	

}
