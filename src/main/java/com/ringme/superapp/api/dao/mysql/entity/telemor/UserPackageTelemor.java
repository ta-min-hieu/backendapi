package com.ringme.superapp.api.dao.mysql.entity.telemor;

public class UserPackageTelemor {
    private int id;
    private int package_id;
    private int call_time;
    private int sms_number;


    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPackage_id() {
        return package_id;
    }

    public void setPackage_id(int package_id) {
        this.package_id = package_id;
    }

    public int getCall_time() {
        return call_time;
    }

    public void setCall_time(int call_time) {
        this.call_time = call_time;
    }

    public int getSms_number() {
        return sms_number;
    }

    public void setSms_number(int sms_number) {
        this.sms_number = sms_number;
    }

    @Override
    public String toString() {
        return "UserPackageTelemor{" +
                "id=" + id +
                ", package_id=" + package_id +
                ", call_time=" + call_time +
                ", sms_number=" + sms_number +
                '}';
    }
}
