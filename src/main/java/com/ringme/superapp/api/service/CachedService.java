package com.ringme.superapp.api.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@Service
public class CachedService {
	private static final Logger logger = LogManager.getLogger(CachedService.class);

	private ConcurrentMap<String, Object> packetDataReg = null;
	// @PostConstruct
	public void init() {
		logger.info("START_INIT_CACHE");

		Cache<String, Object> _packetDataReg = CacheBuilder.newBuilder().expireAfterWrite(6, TimeUnit.HOURS).build();
		packetDataReg = _packetDataReg.asMap();

		logger.info("FINISHED_INIT_CACHE");

	}

	public ConcurrentMap<String, Object> getPacketDataReg() {
		return packetDataReg;
	}

}
