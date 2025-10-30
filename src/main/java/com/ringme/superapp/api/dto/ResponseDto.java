package com.ringme.superapp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResponseDto {
    private String code;
    private String message;
    private Object data;

    public ResponseDto(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
