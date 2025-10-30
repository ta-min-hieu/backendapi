package com.ringme.superapp.api.dto.vas;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RingmeVasDetailResponse<T> {
    private int code;
    private String desc;
    private String message;
    private T data;
}
