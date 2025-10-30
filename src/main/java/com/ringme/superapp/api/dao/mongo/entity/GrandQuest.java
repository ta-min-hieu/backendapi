package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class GrandQuest {
    private boolean claimable;
    private int mb;
    private int point;
    private List<Mission> missions;
}
