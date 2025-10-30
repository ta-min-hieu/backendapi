package com.ringme.superapp.api.feature.luckywheel.queue;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OAMessageDto {
    private String service;
    private String from;
    private String body;
}
