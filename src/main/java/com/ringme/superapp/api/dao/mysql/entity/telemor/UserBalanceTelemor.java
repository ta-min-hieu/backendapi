package com.ringme.superapp.api.dao.mysql.entity.telemor;

import java.util.Date;

public class UserBalanceTelemor {

    private String user;
    private int package_id;
    private Date start_charge_date;
    private Date end_charge_date;
    private int call_remaining;
    private int sms_remaining;
    private int active;

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public int getPackage_id() {
        return package_id;
    }

    public void setPackage_id(int package_id) {
        this.package_id = package_id;
    }

    public Date getStart_charge_date() {
        return start_charge_date;
    }

    public void setStart_charge_date(Date start_charge_date) {
        this.start_charge_date = start_charge_date;
    }

    public Date getEnd_charge_date() {
        return end_charge_date;
    }

    public void setEnd_charge_date(Date end_charge_date) {
        this.end_charge_date = end_charge_date;
    }

    public int getCall_remaining() {
        return call_remaining;
    }

    public void setCall_remaining(int call_remaining) {
        this.call_remaining = call_remaining;
    }

    public int getSms_remaining() {
        return sms_remaining;
    }

    public void setSms_remaining(int sms_remaining) {
        this.sms_remaining = sms_remaining;
    }

    public int getActive() {
        return active;
    }

    public void setActive(int active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "UserBalanceTelemor{" +
                "user='" + user + '\'' +
                ", package_id=" + package_id +
                ", start_charge_date=" + start_charge_date +
                ", end_charge_date=" + end_charge_date +
                ", call_remaining=" + call_remaining +
                ", sms_remaining=" + sms_remaining +
                ", active=" + active +
                '}';
    }
}
