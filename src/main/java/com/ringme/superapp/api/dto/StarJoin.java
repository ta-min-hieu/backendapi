package com.ringme.superapp.api.dto;

import java.util.ArrayList;
import java.util.List;

public class StarJoin extends JsonBase {

	private List<SongInfo> playList = new ArrayList<SongInfo>();
	private String msgPoster;
	private int roomOnline = 0;
	private Long follow;
	private String background;

	public List<SongInfo> getPlayList() {
		return playList;
	}

	public void setPlayList(List<SongInfo> playList) {
		this.playList = playList;
	}

	public void addPlayList(SongInfo songInfo) {
		this.playList.add(songInfo);
	}

	public int getRoomOnline() {
		return roomOnline;
	}

	public void setRoomOnline(int roomOnline) {
		this.roomOnline = roomOnline;
	}

	public String getMsgPoster() {
		return msgPoster;
	}	

	public void setMsgPoster(String msgPoster) {
		this.msgPoster = msgPoster;
	}

	public Long getFollow() {
		return follow;
	}

	public void setFollow(Long follow) {
		this.follow = follow;
	}

	public String getBackground() {
		return background;
	}

	public void setBackground(String background) {
		this.background = background;
	}
	

}
