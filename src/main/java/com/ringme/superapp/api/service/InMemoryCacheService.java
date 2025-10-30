package com.ringme.superapp.api.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.ringme.superapp.api.dao.mysql.entity.CmsStickyBannerImage;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class InMemoryCacheService {
	private Cache<String, List<CmsStickyBannerImage>> stickyImageCache;

	private Cache<String, String> countryWithBannersV2;
	private Cache<String, String> globalConfiguration;
	private Cache<String, String> cinemaCachedResult;

	private static Object lock = new Object();
	private static InMemoryCacheService instance;
	private InMemoryCacheService() {

		stickyImageCache = CacheBuilder.newBuilder().maximumSize(1000).expireAfterAccess(5, TimeUnit.MINUTES).build();
		countryWithBannersV2 = CacheBuilder.newBuilder().maximumSize(100).expireAfterWrite(1, TimeUnit.HOURS).build();
		globalConfiguration = CacheBuilder.newBuilder().maximumSize(50).expireAfterWrite(6, TimeUnit.HOURS).build();
		cinemaCachedResult = CacheBuilder.newBuilder().maximumSize(1).expireAfterWrite(1, TimeUnit.HOURS).build();
	}

	public static InMemoryCacheService getInstance() {
		if (instance == null) {
			synchronized (lock) {
				if (instance == null) {
					instance = new InMemoryCacheService();
				}
			}
		}
		return instance;

	}


	public void clearStickyImageBannerList() {
		stickyImageCache.asMap().clear();
	}

	public void clearGlobalConfiguration() {
		globalConfiguration.asMap().clear();
	}

	public void clearCountryWithBanners() {
		countryWithBannersV2.asMap().clear();
	}

	public String getGlobalConfiguration(String key) {
		return globalConfiguration.asMap().get(key);
	}

	public void putGlobalConfiguration(String key, String value) {
		globalConfiguration.put(key, value);
	}

	public String getCinemaCachedResult() {
		return cinemaCachedResult.asMap().get("cinemaRS");
	}

	public void setCinemaCachedResult(String cinemaCachedResult) {
		this.cinemaCachedResult.put("cinemaRS", cinemaCachedResult);
	}
}
