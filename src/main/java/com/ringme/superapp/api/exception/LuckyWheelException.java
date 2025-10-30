package com.ringme.superapp.api.exception;

import lombok.Data;

@Data
public class LuckyWheelException extends RuntimeException {

    private Integer code;
    private String link;
    //
    private String btnLable;
    private String btnAction;

    //
    public LuckyWheelException() {
        super();
    }

    public LuckyWheelException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

    public LuckyWheelException(String message, Throwable cause) {
        super(message, cause);
    }

    public LuckyWheelException(int code, String message) {
        super(message);
        this.code = code;
    }

    public LuckyWheelException(int code, String message, String link) {
        super(message);
        this.code = code;
        this.link = link;
    }

    public LuckyWheelException(Throwable cause) {
        super(cause);
    }
}
