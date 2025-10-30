package com.ringme.superapp.api.dto;

public class JsonSms {

	private String token;
	private String md5Str;

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public String getMd5Str() {
		return md5Str;
	}

	public void setMd5Str(String md5Str) {
		this.md5Str = md5Str;
	}
}
