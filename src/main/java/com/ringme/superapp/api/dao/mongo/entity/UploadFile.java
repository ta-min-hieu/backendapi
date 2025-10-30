package com.ringme.superapp.api.dao.mongo.entity;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class UploadFile {
	private String token;
	private String msisdn;
	private String type;
	private String content;
	private MultipartFile uploadfile;
}
