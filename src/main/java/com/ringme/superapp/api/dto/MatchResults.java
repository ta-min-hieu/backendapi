package com.ringme.superapp.api.dto;

import java.util.List;

public class MatchResults {

	private String desc;
	private String code;
    private List<Data> data;
    
	public String getDesc() {
		return desc;
	}

	public void setDesc(String desc) {
		this.desc = desc;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public List<Data> getData() {
		return data;
	}

	public void setData(List<Data> data) {
		this.data = data;
	}


	class Data {
		private Integer id;
		private String name;
		private String desc;
		private String time;
		private Integer type;
		private Integer is_live;
		private String link_live;
		private String endTimeMatch;
		private List<Detail> detail;
		public String getDesc() {
			return desc;
		}

		public Integer getId() {
			return id;
		}

		public void setId(Integer id) {
			this.id = id;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getTime() {
			return time;
		}

		public void setTime(String time) {
			this.time = time;
		}

		public Integer getType() {
			return type;
		}

		public void setType(Integer type) {
			this.type = type;
		}

		public Integer getIs_live() {
			return is_live;
		}

		public void setIs_live(Integer is_live) {
			this.is_live = is_live;
		}

		public String getLink_live() {
			return link_live;
		}

		public void setLink_live(String link_live) {
			this.link_live = link_live;
		}

		public void setDesc(String desc) {
			this.desc = desc;
		}

		public List<Detail> getDetail() {
			return detail;
		}

		public void setDetail(List<Detail> detail) {
			this.detail = detail;
		}

		public String getEndTimeMatch() {
			return endTimeMatch;
		}

		public void setEndTimeMatch(String endTimeMatch) {
			this.endTimeMatch = endTimeMatch;
		}
		

	}

	class Detail {

		private Integer id;
		private String name;

		public Integer getId() {
			return id;
		}

		public void setId(Integer id) {
			this.id = id;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

	}
}
