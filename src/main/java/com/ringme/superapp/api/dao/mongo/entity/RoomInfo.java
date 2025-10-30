package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class RoomInfo implements Serializable {
	private String _id;
	private String user;
	private String server;
	private String room;
	private String resource;
	private String host;
	private String jid;
	private String role;
	private List<RoomInfo> top_three;

}
