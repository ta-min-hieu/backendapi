package com.ringme.superapp.api.dto;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;

@Data
@XmlRootElement(name = "advertisement")
@XmlAccessorType(XmlAccessType.FIELD)
public class Advertisement {

	@XmlElement(name = "name")
	private String name;

	@XmlElement(name = "id")
	private Integer id;

	@XmlElement(name = "payment")
	private Integer payment;

	@XmlElement(name = "period")
	private Integer period;

	@XmlElement(name = "point")
	private Integer point;

	@XmlElement(name = "requisite")
	private Integer requisite;


}
