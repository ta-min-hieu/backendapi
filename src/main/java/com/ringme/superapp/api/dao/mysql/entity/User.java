package com.ringme.superapp.api.dao.mysql.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.google.gson.JsonObject;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Document(collection = "users")
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class User implements Serializable {
	@Id
	private String id;
	private String username;
	private String password;
	private String password_web;
	private String token;

	private Integer active;
	private String status;
	private Long last_avatar;
	private String lavatar;
	private String name;

	//
	private Integer gender;
	// private Long lastOnline;
	private Long lastOffline;
	@Field("birthday")
	private Date birthday;
	private Long lastseen;

	private Date password_expired;
	private Integer notification_view;
	private Integer newuser_notification;
	private Date created_at;
	private String revision;
	private String department;
	private String organizations;
	private String position;
	private String email;
	private String org_id;

	@Field("platform")
	private String client_type;
	private String device_id;

	@Field("device_name")
	private String deviceName;

	private String app_version;
	private String os_version;

	@Field("country_code")
	private String countryCode;

	@Field("language")
	private String languageCode;

	private Integer permission;

	private String uuid;
	private Long last_contact;
	private String regid;
	private String v_regid;
	private Date last_login;

	// HungNQ - 08/06/2017 - block sponsor
	private boolean block_vqmm;
	private boolean block_sponsor;
	private int sponsor_size;

	@Field("call_free")
	private List<String> call_free;

	private Integer callout;
	private Integer hssv;
	private Integer is_vip;

	private String virtualNumber;
	private String ic_1;
	private String ic_2;

	// Nhungnt - config birthday reminder
	private Integer birthday_reminder;
	private Integer birthday_notification;
	private Integer active_count;
	private JsonObject object;

	private String enableAVNO;

	private Integer registeredAVNO;

	private String currOperator;
	private Integer desktop;
	private String e2e_prekey;

	public User(String username, String password) {
		this.username = username;
		this.password = password;
	}

	public User(String username) {
		this.username = username;
		this.active = 0;
	}

	public User() {
	}
	public boolean usingDesktop() {
		return (desktop != null && desktop == 1);
	}

	public String getBirthdayString() {
		if(birthday == null)
			return "";
		return birthday.toString();
	}
}