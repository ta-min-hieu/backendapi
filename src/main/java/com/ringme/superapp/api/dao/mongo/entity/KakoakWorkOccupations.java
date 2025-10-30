package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.annotation.Id;

import java.io.Serializable;

public class KakoakWorkOccupations implements Serializable {

	@Id
	private String id;

	private String wk_id;
	private String name;

	public String getWk_id() {
		return wk_id;
	}

	public void setWk_id(String wk_id) {
		this.wk_id = wk_id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

}
