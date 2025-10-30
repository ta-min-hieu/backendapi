package com.ringme.superapp.api.exception;

import com.ringme.superapp.api.utils.ReengCode;

public class ReengNotAuthorizedException extends Exception {
	private ReengCode reengCode = ReengCode.NOT_AUTHORIZED;

	public ReengNotAuthorizedException(String message) {
		super(message);
	}

	public ReengCode getReengCode() {
		return reengCode;
	}

}
