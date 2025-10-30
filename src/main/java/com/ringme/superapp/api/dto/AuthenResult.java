package com.ringme.superapp.api.dto;

/**
 * 
 * @author huybq10
 *
 *         DEFAULT, ERROR: clientTokent, clientMd5 is empty
 */
public class AuthenResult {
	public static enum Authen {

		SUCCESS(2, "Success"), FAILURE(1, "Failure"), ERROR(-1, "Error"), DEFAULT(0, "Default");

		private int value;
		private String desc;

		Authen(int value, String desc) {
			this.value = value;
			this.desc = desc;
		}
	}

	private Authen result = Authen.DEFAULT;
	private String clientToken;
	private String clientMd5;
	private String serverToken;
	private String serverMd5;

	public Authen getResult() {
		return result;
	}

	public void setResult(Authen result) {
		this.result = result;
	}

	public String getClientToken() {
		return clientToken;
	}

	public void setClientToken(String clientToken) {
		this.clientToken = clientToken;
	}

	public String getClientMd5() {
		return clientMd5;
	}

	public void setClientMd5(String clientMd5) {
		this.clientMd5 = clientMd5;
	}

	public String getServerToken() {
		return serverToken;
	}

	public void setServerToken(String serverToken) {
		this.serverToken = serverToken;
	}

	public String getServerMd5() {
		return serverMd5;
	}

	public void setServerMd5(String serverMd5) {
		this.serverMd5 = serverMd5;
	}

}
