package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@Document(collection = "muc_room_v2")
public class MucRoomV2 {

	private String name;
	private String host;
	private Date last_active;
	private Date create_date;
	private String type;
	private boolean allow_change_subj;
	private boolean allow_query_users;
	private boolean allow_user_invites;
	private int max_users;
	private boolean persistent;
	private int interval_check_room_active;
	private int max_time_room_no_active;
	private String subject;
	private int keep_private;
	private String avatar_server;
	private String avatar_created;
	private String avatar_path;
	private long avatar_num;
	private Integer channel_id;
	private String gcare_id;
	private String gcare_title;
	private String gdesc;

}
