package com.ringme.superapp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Response {
    private int code;
    private String message;
    private Object data;

    public Response(int code, String message) {
        this.code = code;
        this.message = message;
        this.data = null;
    }
}
