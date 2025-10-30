package com.ringme.superapp.api.dao.mysql.entity;

import lombok.Data;

import java.io.Serializable;
import java.sql.Date;

@Data
public class Message implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private int message_id;
	private String message_sid;
	private String urlpath;
	private int type;
	private String filename;
	private Date datesend;
	private String zone;
	private String cachepath;
	
	
	public Message(int message_id, String urlpath, byte type, String filename, Date datesend) {
		this.message_id = message_id;
		this.urlpath = urlpath;
		this.type = type;
		this.filename = filename;
		this.datesend = datesend;
	}

	public Message() {
	}
	
}
