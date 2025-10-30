package com.ringme.superapp.api.dao.mysql.entity;

import java.util.Date;

/*
 * poup videotab
 */
public class AdsMainTab {
	private int campId;
	// popup
	private String title;
	private String content;
	private String pendingDesc;
	private String deeplink;
	private String btnOk;
	private String btnCancel;
	private String btnConfirmOk;
	private String btnConfirmCancel;
	//
	private String confirmString;
	private String command;
	//
	private int isSMS; // 0: fakemo; 1: sms; 2: popup (chi hien popup với button
						// deeplink)
	private String smsCommand;
	private String smsCodes;
	private Date startTime;
	private Date endTime;
	private Long lStartTime;
	private Long lEndTime;
	private int sub_id;
	private int status_dk;
	private String tab_type;// videos,social, news,movies,dating, music

	public AdsMainTab() {

	}

	public AdsMainTab(AdsMainTab input) {
		this.campId = input.getCampId();
		// popup
		this.title = input.getTitle();
		this.content = input.getContent();
		this.pendingDesc = input.getPendingDesc();
		this.deeplink = input.getDeeplink();
		this.btnOk = input.getBtnOk();
		this.btnCancel = input.getBtnCancel();
		this.btnConfirmOk = input.getBtnConfirmOk();
		this.btnConfirmCancel = input.getBtnConfirmCancel();
		this.btnOk = input.getBtnOk();
		//
		this.confirmString = input.getConfirmString();
		this.command = input.getCommand();
		//
		this.isSMS = input.getIsSMS(); // 0: fakemo; 1: sms; 2: popup (chi hien
										// popup với button deeplink)
		this.smsCommand = input.getSmsCommand();
		this.smsCodes = input.getSmsCodes();
		//
		this.startTime = input.startTime;
		this.endTime = input.endTime;
		this.tab_type = input.tab_type;
		this.lStartTime = input.lStartTime;
		this.lEndTime = input.lEndTime;
	}

	public String getBtnOk() {
		return btnOk;
	}

	public void setBtnOk(String btnOk) {
		this.btnOk = btnOk;
	}

	public String getBtnCancel() {
		return btnCancel;
	}

	public void setBtnCancel(String btnCancel) {
		this.btnCancel = btnCancel;
	}

	public String getBtnConfirmOk() {
		return btnConfirmOk;
	}

	public void setBtnConfirmOk(String btnConfirmOk) {
		this.btnConfirmOk = btnConfirmOk;
	}

	public String getBtnConfirmCancel() {
		return btnConfirmCancel;
	}

	public void setBtnConfirmCancel(String btnConfirmCancel) {
		this.btnConfirmCancel = btnConfirmCancel;
	}

	public int getCampId() {
		return campId;
	}

	public void setCampId(int campId) {
		this.campId = campId;
	}

	public Date getStartTime() {
		return startTime;
	}

	public void setStartTime(Date startTime) {
		if (startTime != null)
			this.lStartTime = startTime.getTime();

		this.startTime = startTime;
	}

	public Date getEndTime() {
		return endTime;
	}

	public void setEndTime(Date endTime) {
		if (endTime != null)
			this.lEndTime = endTime.getTime();

		this.endTime = endTime;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	 

	public String getConfirmString() {
		return confirmString;
	}

	public void setConfirmString(String confirmString) {
		this.confirmString = confirmString;
	}

	public String getCommand() {
		return command;
	}

	public void setCommand(String command) {
		this.command = command;
	}

	public int getIsSMS() {
		return isSMS;
	}

	public void setIsSMS(int isSMS) {
		this.isSMS = isSMS;
	}

	public String getSmsCommand() {
		return smsCommand;
	}

	public void setSmsCommand(String smsCommand) {
		this.smsCommand = smsCommand;
	}

	public String getSmsCodes() {
		return smsCodes;
	}

	public void setSmsCodes(String smsCodes) {
		this.smsCodes = smsCodes;
	}

	public String getPendingDesc() {
		return pendingDesc;
	}

	public void setPendingDesc(String pendingDesc) {
		this.pendingDesc = pendingDesc;
	}

	public String getDeeplink() {
		return deeplink;
	}

	public void setDeeplink(String deeplink) {
		this.deeplink = deeplink;
	}

	public String getTab_type() {
		return tab_type;
	}

	public void setTab_type(String tab_type) {
		this.tab_type = tab_type;
	}

	public int getSub_id() {
		return sub_id;
	}

	public void setSub_id(int sub_id) {
		this.sub_id = sub_id;
	}

	public Long getlStartTime() {
		return lStartTime;
	}

	public void setlStartTime(Long lStartTime) {
		this.lStartTime = lStartTime;
	}

	public Long getlEndTime() {
		return lEndTime;
	}

	public void setlEndTime(Long lEndTime) {
		this.lEndTime = lEndTime;
	}

	public int getStatus_dk() {
		return status_dk;
	}

	public void setStatus_dk(int status_dk) {
		this.status_dk = status_dk;
	}

}
