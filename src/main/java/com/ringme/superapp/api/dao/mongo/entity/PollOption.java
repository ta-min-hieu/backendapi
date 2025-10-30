package com.ringme.superapp.api.dao.mongo.entity;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.List;

@Document(collection = "options")
public class PollOption {
	@Id
	private String id;
	@Field
	private String title;
	@Field
	private long result;
	@Field
	private List<String> voters;
	
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public long getResult() {
		return result;
	}

	public void setResult(long result) {
		this.result = result;
	}

	public List<String> getVoters() {
		return voters;
	}

	public void setVoters(List<String> voters) {
		this.voters = voters;
	}

	public PollOption(String title, int result) {
		this.id = ObjectId.get().toHexString();
		this.title = title;
		this.result = result;
	}

	public PollOption(String id) {
		this.id = id;
	}

	public PollOption() {
		this.id = ObjectId.get().toHexString();
	}

	public PollOption(String id, String title, int result) {
		super();
		this.id = id;
		this.title = title;
		this.result = result;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((id == null) ? 0 : id.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		PollOption other = (PollOption) obj;
		if (id == null) {
			if (other.id != null)
				return false;
		} else if (!id.equals(other.id))
			return false;
		return true;
	}

	@Override
	public String toString() {
		return "PollOption [id=" + id + ", title=" + title + ", result=" + result + ", voters=" + voters + "]";
	}


}
