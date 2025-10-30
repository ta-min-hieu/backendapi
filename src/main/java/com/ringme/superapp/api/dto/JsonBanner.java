package com.ringme.superapp.api.dto;

import com.ringme.superapp.api.dao.mysql.entity.CmsBanner;
import com.ringme.superapp.api.utils.ReengCode;

import java.util.List;

public class JsonBanner extends JsonBase {

	private List<CmsBanner> listBanner;

	public JsonBanner() {

	}

	public JsonBanner(ReengCode reengCode) {
		this.code = ReengCode.SUCCESSFUL.getValue();
		this.desc = ReengCode.SUCCESSFUL.getDesc();
	}

	public List<CmsBanner> getListBanner() {
		return listBanner;
	}

	public void setListBanner(List<CmsBanner> listBanner) {
		this.listBanner = listBanner;
	}
	
}
