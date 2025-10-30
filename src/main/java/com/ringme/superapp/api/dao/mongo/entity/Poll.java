package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Document(collection = "polls")
public class Poll {
	@Id
	private String id;
	@Field
	private String groupId;
	@Field
	private String title;
	@Field
	private String description;
	@Field
	private int choice;
	@Field
	private Date expireTime;
	@Field
	private Long createdAt;
	@Field
	private Long updatedAt;
	@Field
	private String creator;
	@Field
	private String updator;

	// version 2
	private Integer anonymous;
	private Integer enableAddVote;
	private Long expireAt;

	// @DBRef()
	@Field(value = "options")
	private List<PollOption> options = new ArrayList<PollOption>();

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getGroupId() {
		return groupId;
	}

	public void setGroupId(String groupId) {
		this.groupId = groupId;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public List<PollOption> getOptions() {
		return options;
	}

	public void setOptions(List<PollOption> options) {
		this.options = options;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public int getChoice() {
		return choice;
	}

	public void setChoice(int choice) {
		this.choice = choice;
	}

	public Long getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Long createdAt) {
		this.createdAt = createdAt;
	}

	public Long getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Long updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getCreator() {
		return creator;
	}

	public void setCreator(String creator) {
		this.creator = creator;
	}

	public Date getExpireTime() {
		return expireTime;
	}

	public void setExpireTime(Date expireTime) {
		this.expireTime = expireTime;
	}

	public String getUpdator() {
		return updator;
	}

	public void setUpdator(String updator) {
		this.updator = updator;
	}

	public Integer getAnonymous() {
		return anonymous;
	}

	public void setAnonymous(Integer anonymous) {
		this.anonymous = anonymous;
	}

	public Integer getEnableAddVote() {
		return enableAddVote;
	}

	public void setEnableAddVote(Integer enableAddVote) {
		this.enableAddVote = enableAddVote;
	}

	public Long getExpireAt() {
		return expireAt;
	}

	public void setExpireAt(Long expireAt) {
		this.expireAt = expireAt;
	}

	@Override
	public String toString() {
		return "Poll [id=" + id + ", groupId=" + groupId + ", title=" + title + ", description=" + description
				+ ", choice=" + choice + ", expireTime=" + expireTime + ", createdAt=" + createdAt + ", updatedAt="
				+ updatedAt + ", creator=" + creator + ", updator=" + updator + ", options=" + options + "]";
	}

}
