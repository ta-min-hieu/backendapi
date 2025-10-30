package com.ringme.superapp.api.queue.dto;

import lombok.Data;

import java.util.Date;

@Data
public class ListenLog {
    private String userId;
    private String clientType;
    private Integer revision;
    private Long songId;
    private String mediaLink;
    private Date createdDate;
}
