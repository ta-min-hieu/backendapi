package com.ringme.superapp.api.dto;

import java.util.List;

public class OfficalAccResponseSearch {
	private int numFound;
	private int start;
	private List<OfficalAccountDocument> docs;

	public int getNumFound() {
		return numFound;
	}

	public void setNumFound(int numFound) {
		this.numFound = numFound;
	}

	public int getStart() {
		return start;
	}

	public void setStart(int start) {
		this.start = start;
	}

	public List<OfficalAccountDocument> getDocs() {
		return docs;
	}

	public void setDocs(List<OfficalAccountDocument> docs) {
		this.docs = docs;
	}

}
