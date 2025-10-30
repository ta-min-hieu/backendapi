package com.ringme.superapp.api.dto.vas;

import lombok.Data;

import java.util.List;

@Data
public class VasDetailResponse {
    private boolean success;
    private String message;
    private String errorCode;
    private VasService data;
    private List<String> errors;
}
