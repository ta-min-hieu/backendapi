package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.List;

@Data
public class IntroFuncPopup {

	private Integer ref;
	private String title;
	private String labelBtn;
	private String deeplinkBtn;

	private List<IntroFuncDetail> intro;



}
