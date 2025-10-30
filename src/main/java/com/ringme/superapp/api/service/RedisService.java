package com.ringme.superapp.api.service;

import com.ringme.superapp.api.dao.mysql.entity.User;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisService {

	public static final String CALLOUT_CACHE_PREFIX = "callout:%s:%s";

	public static final String SMSOUT_CACHE_PREFIX = "smsout:%s:%s";

	public static final String CACHE_PKG_FIELD = "pkg:%s";

	@Autowired
	UserInfoService userInfoService;

	@Getter
	@Setter
	@Autowired
	@Qualifier("redisTemplate")
	private RedisTemplate<String, Object> redisUICluster;

//	@Getter
//	@Setter
//	@Autowired
//	@Qualifier("redisTemplate2")
//	private RedisTemplate<String, Object> redisService2Cluster;



	public String getLanguage(String username) {
		User user = userInfoService.getUserInfo(username);
		if(user != null) {
			return user.getLanguageCode();
		}
		return "BI";
	}

	public String getActive(String username) {
		User user = userInfoService.getUserInfo(username);
		if(user != null) {
			return user.getActive().toString();
		}
		return "0";
	}

	public String getUserToken(String username) {
		User user = userInfoService.getUserInfo(username);
		if(user != null) {
			return user.getToken();
		}
		return "user-not-found";
	}


	public String getUsername(String msisdn) {
		User user = userInfoService.getUserInfo(msisdn);
		if(user != null) {
			return user.getName();
		}
		return "Unknown";
	}


}
