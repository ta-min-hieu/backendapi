package com.ringme.superapp.api.dao.hbase.entity;

public class HistoryInvite {
	private String from;
	private String to;
	private String source;
	private String name;
	private String avatar;
	
	public HistoryInvite(String from, String to, String source, String name,
			String avatar) {
		super();
		this.from = from;
		this.to = to;
		this.source = source;
		this.name = name;
		this.avatar = avatar;
	}
	public HistoryInvite() {
	}
	public String getFrom() {
		return from;
	}
	public void setFrom(String from) {
		this.from = from;
	}
	public String getTo() {
		return to;
	}
	public void setTo(String to) {
		this.to = to;
	}
	public String getSource() {
		return source;
	}
	public void setSource(String source) {
		this.source = source;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getAvatar() {
		return avatar;
	}
	public void setAvatar(String avatar) {
		this.avatar = avatar;
	}
	
}
