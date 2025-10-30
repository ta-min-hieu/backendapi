package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.util.List;

@Data
public class VoteEvent {
    private int id;
    private String title;
    private String avatar;
    private int total;
    private long created_at;
    private long updated_at;
    private long started_at;
    private long ended_at;
    private int status;
    private int vote_number;
    private int vote_block;
    private String start_button;
    private String end_button;
    private int enable_edit;
    private List<VoteContent> list_vote;
}
