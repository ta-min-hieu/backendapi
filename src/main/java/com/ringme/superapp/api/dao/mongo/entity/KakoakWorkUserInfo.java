package com.ringme.superapp.api.dao.mongo.entity;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class KakoakWorkUserInfo implements Serializable {
	private String msisdn;
	ArrayList<KakoakWorkOccupations> occupations;
	ArrayList<KakoakWorkSpecialist> specialist;
	ArrayList<KakoakWorkAddress> address;
	ArrayList<KakoakWorkAreaOfCare> area_of_care;

	public String getMsisdn() {
		return msisdn;
	}

	public void setMsisdn(String msisdn) {
		this.msisdn = msisdn;
	}

	public List<KakoakWorkOccupations> getOccupations() {
		return occupations;
	}

	public ArrayList<KakoakWorkSpecialist> getSpecialist() {
		return specialist;
	}

	public void setSpecialist(ArrayList<KakoakWorkSpecialist> specialist) {
		this.specialist = specialist;
	}

	public ArrayList<KakoakWorkAddress> getAddress() {
		return address;
	}

	public void setAddress(ArrayList<KakoakWorkAddress> address) {
		this.address = address;
	}

	public ArrayList<KakoakWorkAreaOfCare> getArea_of_care() {
		return area_of_care;
	}

	public void setArea_of_care(ArrayList<KakoakWorkAreaOfCare> area_of_care) {
		this.area_of_care = area_of_care;
	}

	public void setOccupations(ArrayList<KakoakWorkOccupations> occupations) {
		this.occupations = occupations;
	}

}
