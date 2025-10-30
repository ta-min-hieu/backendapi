package com.ringme.superapp.api.dto;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class Song implements Serializable {
	@SerializedName("songid")
	private String songid;

	@SerializedName("songname")
	private String songname;

	@SerializedName("singername")
	private String singername;

	@SerializedName("songurl")
	private String songurl;

	@SerializedName("mediaurl")
	private String mediaurl;

	@SerializedName("songthumb")
	private String songthumb;

	@SerializedName("crbt_code")
	private String crbt_code;

	@SerializedName("crbt_price")
	private String crbt_price;

	public Song() {
		this.crbt_code = "";
		this.crbt_price = "";
	}

	public Song(String songid, String songname, String singername, String songurl, String mediaurl, String songthumb,
			String crbt_code, String crbt_price) {
		super();
		this.songid = songid;
		this.songname = songname;
		this.singername = singername;
		this.songurl = songurl;
		this.mediaurl = mediaurl;
		this.songthumb = songthumb;
		this.crbt_code = crbt_code;
		this.crbt_price = crbt_price;
	}

	public String getSongid() {
		return songid;
	}

	public void setSongid(String songid) {
		this.songid = songid;
	}

	public String getSongname() {
		return songname;
	}

	public void setSongname(String songname) {
		this.songname = songname;
	}

	public String getSingername() {
		return singername;
	}

	public void setSingername(String singername) {
		this.singername = singername;
	}

	public String getSongurl() {
		return songurl;
	}

	public void setSongurl(String songurl) {
		this.songurl = songurl;
	}

	public String getMediaurl() {
		return mediaurl;
	}

	public void setMediaurl(String mediaurl) {
		this.mediaurl = mediaurl;
	}

	public String getSongthumb() {
		return songthumb;
	}

	public void setSongthumb(String songthumb) {
		this.songthumb = songthumb;
	}

	public String getCrbt_code() {
		return crbt_code;
	}

	public void setCrbt_code(String crbt_code) {
		this.crbt_code = crbt_code;
	}

	public String getCrbt_price() {
		return crbt_price;
	}

	public void setCrbt_price(String crbt_price) {
		this.crbt_price = crbt_price;
	}

	public String toJson() {
		return new Gson().toJson(this);
	}
}
