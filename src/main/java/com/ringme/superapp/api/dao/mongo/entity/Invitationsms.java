package com.ringme.superapp.api.dao.mongo.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.text.ParseException;
import java.util.Date;

@Document(collection = "invitationsms_v2")
public class Invitationsms {
    @Id
    private String id;
    @Field(value = "from")
    private String from;
    @Field(value = "to")
    private String to;
    @Field(value = "createdDate")
    private Date createdDate;
    @Field(value = "acceptedDate")
    private Date acceptedDate;
    @Field(value = "status")
    private int status;


    public Invitationsms() {
    }

    public Invitationsms(String from, String to, Date createdDate, Date acceptedDate, int status) {
        this.from = from;
        this.to = to;
        this.createdDate = createdDate;
        this.acceptedDate = acceptedDate;
        this.status = status;
    }

    public Date getAcceptedDate() {
        return acceptedDate;
    }

    public void setAcceptedDate(Date acceptedDate) throws ParseException {
        this.acceptedDate = acceptedDate;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) throws ParseException {
        this.createdDate = createdDate;
    }

    public String getId() {
        return id;
    }
}
