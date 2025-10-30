package com.ringme.superapp.api.dto;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SearchResultJsonUserInfo {
	@SerializedName("listSearch")
	private List<SearchResult> listSearch;

	@SerializedName("code")
	private String code;

	public List<SearchResult> getListSearch() {
		return listSearch;
	}

	public void setListSearch(List<SearchResult> listSearch) {
		this.listSearch = listSearch;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public SearchResultJsonUserInfo() {
		super();
		this.code = "200";
	}

	public SearchResultJsonUserInfo(List<SearchResult> listStrangerSearch) {
		super();
		this.listSearch = listStrangerSearch;
	}

	public String toJson() {
		return new Gson().toJson(this);
	}
}
