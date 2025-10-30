package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

@Data
public class VoteContent implements Comparable<VoteContent> {
    private int id;
    private String title;
    private String avatar;
    private String media_path;
    private String type;
    private int event_id;
    private int total;
    private long created_at;
    private long updated_at;
    private int is_voted;
    private int duration;

    public VoteContent(int id, int total, long updated_at) {
        this.id = id;
        this.total = total;
        this.updated_at = updated_at;
    }

    public VoteContent() {
    }

    @Override
    public int compareTo(VoteContent o) {
        if (total > o.total) {
            return -1;
        } else if (total < o.total) {
            return 1;
        } else {
            if (updated_at < o.updated_at) {
                return -1;
            } else if (updated_at > o.updated_at) {
                return 1;
            } else {
                return 0;
            }
        }
    }
}
