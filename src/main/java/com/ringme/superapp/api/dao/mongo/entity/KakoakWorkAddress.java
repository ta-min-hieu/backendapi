package com.ringme.superapp.api.dao.mongo.entity;

import java.io.Serializable;

public class KakoakWorkAddress implements Serializable {

	KakoakWorkCountry country;
	private String address;

	public KakoakWorkCountry getCountry() {
		return country;
	}

	public void setCountry(KakoakWorkCountry country) {
		this.country = country;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

}
