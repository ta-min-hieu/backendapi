package com.ringme.superapp.api.exception;

public class RecordExistException extends Exception {

	public RecordExistException() {
		super();
	}

	public RecordExistException(String message, Throwable cause, boolean enableSuppression,
			boolean writableStackTrace) {
		super(message, cause, enableSuppression, writableStackTrace);
	}

	public RecordExistException(String message, Throwable cause) {
		super(message, cause);
	}

	public RecordExistException(String message) {
		super(message);
	}

	public RecordExistException(Throwable cause) {
		super(cause);
	}

}
