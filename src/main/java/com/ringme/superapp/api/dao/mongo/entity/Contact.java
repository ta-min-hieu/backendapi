package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection="new_contacts")
public class Contact {
	@Id
	private String id;
	private String subscriber;
	public List<ContactMember> contacts;


	public Contact() {
		contacts = new ArrayList<ContactMember>();
	}
	public Contact(String subscriber) {
		this.subscriber = subscriber;
		contacts = new ArrayList<ContactMember>();
	}

	public String getSubcriber() {
		return subscriber;
	}
	public void setSubcriber(String subcriber) {
		this.subscriber = subcriber;
	}

	public List<ContactMember> getContacts() {
		return contacts;
	}
	public void setContacts(List<ContactMember> contacts) {
		this.contacts = contacts;
	}

	public void addContactMember(ContactMember member) {
		if (contacts == null) {
			contacts = new ArrayList<ContactMember>();
		}
		contacts.add(member);
	}
}
