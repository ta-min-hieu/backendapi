package com.ringme.superapp.api.dto;

public class Album { 

	private int imageId;
	private String imageSId;
	private String imageUrl;
	private String thumbUrl;
	private long like;
	private boolean isLike;
	
	
	
	public boolean isLike() {
		return isLike;
	}

	public void setLike(boolean isLike) {
		this.isLike = isLike;
	}

	public long getLike() {
		return like;
	}

	public void setLike(long like) {
		this.like = like;
	}

	public int getImageId() {
		return imageId;
	}

	public void setImageId(int imageId) {
		this.imageId = imageId;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public String getImageSId() {
		return imageSId;
	}

	public void setImageSId(String imageSId) {
		this.imageSId = imageSId;
	}

	public String getThumbUrl() {
		return thumbUrl;
	}

	public void setThumbUrl(String thumbUrl) {
		this.thumbUrl = thumbUrl;
	}

	
}
