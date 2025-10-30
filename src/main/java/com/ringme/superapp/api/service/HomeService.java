package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.dao.mysql.HomepageDao;
import com.ringme.superapp.api.dao.mysql.entity.HomePageCategoryItem;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.HomeCategory;
import com.ringme.superapp.api.dao.mysql.payment.MiniAppDao;
import com.ringme.superapp.api.dto.layout.LayoutMiniApp;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@Log4j2
public class HomeService {
    @Autowired
    private HomepageDao homepageDao;

    @Autowired
    MiniAppDao miniAppDao;

    @Autowired
    UserInfoService userInfoService;

    public JsonArray getHomePage() {
        JsonArray jsonElements = new JsonArray();
        try {
            List<HomeCategory> category = homepageDao.getListHomeCategory();
            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<HomeCategory>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("getHomePage|Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

    public JsonArray getHomePageCategoryItem(String language, String clientType, String revision) {
        JsonArray jsonElements = new JsonArray();
        try {
            List<HomePageCategoryItem> category = new ArrayList<>();
            String valueCompareAndroid = homepageDao.getRevisionReview("ANDROID_VERSION_IN_REVIEW");
            String valueCompareIOS = homepageDao.getRevisionReview("IOS_VERSION_IN_REVIEW");
            if (clientType != null && revision != null && clientType.equalsIgnoreCase("ios") && revision.equals(valueCompareIOS)) {
                category = homepageDao.getListHomeCategoryItemForReview(language, Arrays.asList(1L, 4L, 5L));
            } else if (clientType != null && revision != null && clientType.equalsIgnoreCase("android") && revision.equals(valueCompareAndroid)) {
                category = homepageDao.getListHomeCategoryItemForReview(language, Arrays.asList(1L, 4L, 5L));
            } else {
                category = homepageDao.getListHomeCategoryItem(language);
            }
            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<HomePageCategoryItem>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("getHomePage|Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

//    public JsonArray getFunctionCategory(List<Integer> statuses) {
//        JsonArray jsonElements = new JsonArray();
//        try {
//            List<FunctionCategory> category = homepageDao.getListFunctionCategory(statuses);
//            Gson gson = new Gson();
//            JsonElement element = gson.toJsonTree(category, new TypeToken<List<FunctionCategory>>() {
//            }.getType());
//            if (!element.isJsonArray()) {
//                throw new JsonParseException("Json Parse Exception!");
//            }
//            jsonElements = element.getAsJsonArray();
//            return jsonElements;
//        } catch (Exception e) {
//            log.error("getFunctionCategory|Exception|" + e.getMessage(), e);
//        }
//        return new JsonArray();
//    }


    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category-items'")
    })
    public void clearCache() {

    }

    public boolean isMiniAppReviewer(String msisdn) {
        return userInfoService.isReviewUser(msisdn);
    }

    public JsonArray getAllMiniApps() {
        JsonArray jsonElements = new JsonArray();
        try {
            List<MiniApp> category = miniAppDao.getAllMiniApps();
            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<MiniApp>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("getFunctionCategory|Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

    public JsonArray getMiniAppHaveStatusIsApproveInreview() {
        JsonArray jsonElements = new JsonArray();
        try {
            List<MiniApp> category = miniAppDao.getAllMiniApps();

            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<MiniApp>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

    public JsonArray getApprovedMiniApps() {
        JsonArray jsonElements = new JsonArray();
        try {
            List<MiniApp> category = miniAppDao.getApprovedMiniApps();
            category.stream()
                    .filter(app -> app.getType() > 1)
                    .forEach(app -> app.setType(2));

            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<MiniApp>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("getFunctionCategory|Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

    public JsonArray getApprovedMiniAppsV2() {
        JsonArray jsonElements = new JsonArray();
        try {
            List<MiniApp> category = miniAppDao.getApprovedMiniApps();
            Gson gson = new Gson();
            JsonElement element = gson.toJsonTree(category, new TypeToken<List<MiniApp>>() {
            }.getType());
            if (!element.isJsonArray()) {
                throw new JsonParseException("Json Parse Exception!");
            }
            jsonElements = element.getAsJsonArray();
            return jsonElements;
        } catch (Exception e) {
            log.error("getFunctionCategory|Exception|" + e.getMessage(), e);
        }
        return new JsonArray();
    }

    public Map<String, Object> getMiniAppsByConditions(List<String> status, List<String> type, List<Long> ids, Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<LayoutMiniApp> layoutMiniApps = miniAppDao.getMiniAppsByConditions(status, type, page, size);
            if (ids != null && !ids.isEmpty() && page == 0) {
                List<LayoutMiniApp> layoutMiniAppsAddition = miniAppDao.getMiniAppsAddition(status, ids);
                layoutMiniApps.addAll(layoutMiniAppsAddition);
            }
            result.put("code", 200);
            result.put("message", "Success");
            result.put("data", layoutMiniApps);
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "Error in server");
        }
        return result;
    }

}
