package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;

@Data
@CompoundIndexes(value = {
		@CompoundIndex(name = "uname_avatar_idx", def = "{'uname' : 1, 'lavatar': -1}")
})
public class UsersAvatar implements Serializable {
	private static final long serialVersionUID = 1L;

	@Id
	private String id;
	@Field
	private String uname;
	@Field
	private long lavatar;
	@Field
	private String path;
	@Field
	private String mediasrv;

	private String imageUrl;

	private String onmediaId;

	}
