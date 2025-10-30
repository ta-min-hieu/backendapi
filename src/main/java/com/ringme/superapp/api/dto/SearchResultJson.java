package com.ringme.superapp.api.dto;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SearchResultJson  {
	@SerializedName("listStrangerSearch")
	private List<SearchResult> listStrangerSearch;
	
	@SerializedName("code")
	private String code;
	
	public List<SearchResult> getListStrangerSearch() {
		return listStrangerSearch;
	}
	public void setListStrangerSearch(List<SearchResult> listStrangerSearch) {
		this.listStrangerSearch = listStrangerSearch;
	}
	public SearchResultJson() {
		super();
		this.code = "200";
	}

	public SearchResultJson(List<SearchResult> listStrangerSearch) {
		super();
		this.listStrangerSearch = listStrangerSearch;
	}
	public String toJson() {
		return new Gson().toJson(this);
	}
}
