package com.ringme.superapp.api.dto;
	
public class NumberRouting {
	private int code;
	private String desc;
	private NumberRoutingBean numberRoutingBean;

	public int getCode() {
		return code;
	}

	public void setCode(int code) {
		this.code = code;
	}

	public String getDesc() {
		return desc;
	}

	public void setDesc(String desc) {
		this.desc = desc;
	}

	public NumberRoutingBean getNumberRoutingBean() {
		return numberRoutingBean;
	}

	public void setNumberRoutingBean(NumberRoutingBean numberRoutingBean) {
		this.numberRoutingBean = numberRoutingBean;
	}

	public static class NumberRoutingBean {
		public String isdn;
		public int isHome;
		public String currOperator;
		public String description;

	}
}
