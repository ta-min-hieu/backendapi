package com.ringme.superapp.api.task;

import com.ringme.superapp.api.service.RedisService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.TimeUnit;

public class SyncTask implements Runnable {
	private static final Logger logger = LogManager.getLogger(SyncTask.class);
	private int action;
	private String musicRoomId;
	private RedisService redisService;
	private String msisdn;

	private static final String KEY_SUB_TOGETHER = "music:sub:";

	public SyncTask(RedisService redisService, String musicRoomId, String msisdn, int action) {
		this.action = action;
		this.redisService = redisService;
		this.musicRoomId = musicRoomId;
		this.msisdn = msisdn;
	}

	@Override
	public void run() {
		switch (action) {
		case 1:
			redisService.getRedisUICluster().opsForSet().add(KEY_SUB_TOGETHER + musicRoomId, msisdn);
			Long expire = redisService.getRedisUICluster().getExpire(KEY_SUB_TOGETHER + musicRoomId);
			if (expire == null || expire.longValue() <= 0) {
				redisService.getRedisUICluster().expire(KEY_SUB_TOGETHER + musicRoomId, 1, TimeUnit.HOURS);
			}
			break;
		default:
			break;
		}
	}

}
