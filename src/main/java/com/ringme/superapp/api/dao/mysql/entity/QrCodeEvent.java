package com.ringme.superapp.api.dao.mysql.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QrCodeEvent {
    private Long id;
    private String nameEvent;
    private Date startEvent;
    private Date endEvent;

    private String messageBefore;
    private String messageAfter;
}
