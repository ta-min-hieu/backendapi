package com.ringme.superapp.api.dto;

import lombok.Data;

import java.util.List;

@Data
public class IQGameQuestion {

	private Integer id;
	private Integer matchId;
	private Integer parentId;
	private Integer questInx;
	private String content;
	private Integer stat;
	private Integer isCorrect;
	private Integer useHeart;
	private List<IQGameQuestion> listResponse;

}
