package com.ringme.superapp.api.dto;

import java.util.List;

/**
 * @author huybq7
 *
 */
public class 	UserInfo {

	private String msisdn;
	private String name;
	private String status;
	private String avatar;
	private Integer gender;
	private String birthdayStr;
	private String locationId;
	private Integer age;
	private String lastChangeAvatar;
	private Integer isStar;
	private Long follow;
	private List<LanguageDto> messageSticky;

	//
	private String coverSId;
	private String cover;
	private List<Album> albums;
	//
	private Integer groupId;
	private Integer hideStrangleHistory;
	//
	private Double distance;
	private Long geoHash;
	private String strDistance;;
	private String info;
	private SongInfo songInfo;
	private String strAge;
	private int autoConvertSms;
	private int isCover;

	private String prize;

	public String getPrize() {
		return prize;
	}

	public void setPrize(String prize) {
		this.prize = prize;
	}

	public String getAvatar() {
		return avatar;
	}

	public void setAvatar(String avatar) {
		this.avatar = avatar;
	}

	public String getMsisdn() {
		return msisdn;
	}

	public void setMsisdn(String msisdn) {
		this.msisdn = msisdn;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public Integer getGender() {
		return gender;
	}

	public void setGender(Integer gender) {
		this.gender = gender;
	}

	public Integer getAge() {
		return age;
	}

	public void setAge(Integer age) {
		this.age = age;
	}

	public String getLastChangeAvatar() {
		return lastChangeAvatar;
	}

	public void setLastChangeAvatar(String lastChangeAvatar) {
		this.lastChangeAvatar = lastChangeAvatar;
	}

	public void setBirthdayStr(String birthdayStr) {
		this.birthdayStr = birthdayStr;
	}

	public String getBirthdayStr() {
		return birthdayStr;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Integer getIsStar() {
		return isStar;
	}

	public void setIsStar(Integer isStar) {
		this.isStar = isStar;
	}

	public Long getFollow() {
		return follow;
	}

	public void setFollow(Long follow) {
		this.follow = follow;
	}

	public String getCover() {
		return cover;
	}

	public void setCover(String cover) {
		this.cover = cover;
	}

	public List<Album> getAlbums() {
		return albums;
	}

	public void setAlbums(List<Album> albums) {
		this.albums = albums;
	}

	public List<LanguageDto> getMessageSticky() {
		return messageSticky;
	}

	public void setMessageSticky(List<LanguageDto> messageSticky) {
		this.messageSticky = messageSticky;
	}

	public Integer getGroupId() {
		return groupId;
	}

	public void setGroupId(Integer groupId) {
		this.groupId = groupId;
	}

	public String getCoverSId() {
		return coverSId;
	}

	public void setCoverSId(String coverSId) {
		this.coverSId = coverSId;
	}

	public Integer getHideStrangleHistory() {
		return hideStrangleHistory;
	}

	public void setHideStrangleHistory(Integer hideStrangleHistory) {
		this.hideStrangleHistory = hideStrangleHistory;
	}

	public Double getDistance() {
		return distance;
	}

	public void setDistance(Double distance) {
		this.distance = distance;
	}

	public Long getGeoHash() {
		return geoHash;
	}

	public void setGeoHash(Long geoHash) {
		this.geoHash = geoHash;
	}

	public String getStrDistance() {
		return strDistance;
	}

	public void setStrDistance(String strDistance) {
		this.strDistance = strDistance;
	}

	public String getInfo() {
		return info;
	}

	public void setInfo(String info) {
		this.info = info;
	}

	public SongInfo getSongInfo() {
		return songInfo;
	}

	public void setSongInfo(SongInfo songInfo) {
		this.songInfo = songInfo;
	}

	public String getStrAge() {
		return strAge;
	}

	public void setStrAge(String strAge) {
		this.strAge = strAge;
	}

	public int getAutoConvertSms() {
		return autoConvertSms;
	}

	public void setAutoConvertSms(int autoConvertSms) {
		this.autoConvertSms = autoConvertSms;
	}

	public int getIsCover() {
		return isCover;
	}

	public void setIsCover(int isCover) {
		this.isCover = isCover;
	}

	public String getLocationId() {
		return locationId;
	}

	public void setLocationId(String locationId) {
		this.locationId = locationId;
	}

}
