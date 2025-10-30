package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection="voters")
public class PollVoter {
	@Id
	private String id;
	@Field
	private String msisdn;
	@Field
	private String pollId;
	@Field
	private String optionId;
	@Field
	private Long timestamp;
	
	public String getId() {
		return id;
	}
	public void setId(String id) {
		this.id = id;
	}
	public String getMsisdn() {
		return msisdn;
	}
	public void setMsisdn(String msisdn) {
		this.msisdn = msisdn;
	}
	public String getPollId() {
		return pollId;
	}
	public void setPollId(String pollId) {
		this.pollId = pollId;
	}
	public String getOptionId() {
		return optionId;
	}
	public void setOptionId(String optionId) {
		this.optionId = optionId;
	}
	public Long getTimestamp() {
		return timestamp;
	}
	public void setTimestamp(Long timestamp) {
		this.timestamp = timestamp;
	}
	public PollVoter(String msisdn, String pollId, String optionId, Long timestamp) {
		super();
		this.msisdn = msisdn;
		this.pollId = pollId;
		this.optionId = optionId;
		this.timestamp = timestamp;
	}
	
		
}
