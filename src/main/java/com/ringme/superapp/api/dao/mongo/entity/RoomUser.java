package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@Document(collection = "room_user")
public class RoomUser {
	private String user;
	private String server;
	private String room;
	private String resource;
	private String host;
	private String jid;
	private String role;
	private Date create_date;
}
