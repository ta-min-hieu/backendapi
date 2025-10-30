package com.ringme.superapp.api.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.Configuration4Burundi;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.TimeUnit;

@Service
@Log4j2
public class LumitelLoyaltyService {
    @Autowired
    private Configuration4Burundi configuration4Burundi;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    @Qualifier("redisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    public JsonObject getCustomerInfo(String msisdn) {
        try {
            long start = System.currentTimeMillis();
            log.info("getCustomerInfo|Msisdn|" + msisdn + "|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_account_customer_info() + "?isdn=" + msisdn;
            log.info("getCustomerInfo|Msisdn|" + msisdn + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getCustomerInfo|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getCustomerInfo|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return jsonObject;
        } catch (Exception e) {
            log.error("getCustomerInfo|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'loyalty:ranks'")
    public String getLoyaltyRanks() {
        try {
            long start = System.currentTimeMillis();
            JsonObject jsonObject;
            //
            jsonObject = getRanks();
            JsonObject result = new JsonObject();
            if (jsonObject.has("code")) {
                String code = jsonObject.get("code").getAsString();
                if (code.equals("000")) {
                    result.addProperty("code", 200);
                    result.addProperty("message", "Get loyalty tier success");
                    JsonArray data = new JsonArray();
                    JsonArray listRankDefine = jsonObject.get("listRankDefine").getAsJsonArray();
                    // get & add rank first
                    JsonObject rankFirst = listRankDefine.get(0).getAsJsonObject();
                    JsonObject d1 = new JsonObject();
                    d1.addProperty("type", rankFirst.get("rankName").getAsString());
                    d1.addProperty("content", rankFirst.get("description").getAsString());
                    d1.addProperty("point", "<=" + rankFirst.get("maxPoint").getAsInt());
                    data.add(d1);
                    for (int i = 1; i < listRankDefine.size() - 1; i++) {
                        JsonObject rank = listRankDefine.get(i).getAsJsonObject();
                        JsonObject d = new JsonObject();
                        d.addProperty("type", rank.get("rankName").getAsString());
                        d.addProperty("content", rank.get("description").getAsString());
                        d.addProperty("point", rank.get("minPoint").getAsInt() + " - " + rank.get("maxPoint").getAsInt());
                        data.add(d);
                    }
                    // get & add rank last
                    JsonObject rankLast = listRankDefine.get(listRankDefine.size() - 1).getAsJsonObject();
                    JsonObject d2 = new JsonObject();
                    d2.addProperty("type", rankLast.get("rankName").getAsString());
                    d2.addProperty("content", rankLast.get("description").getAsString());
                    d2.addProperty("point", ">=" + rankLast.get("minPoint").getAsInt());
                    data.add(d2);
                    result.add("data", data);

                }
            }
            long proc = System.currentTimeMillis() - start;
            log.info("getLoyaltyRanks|ExecuteTime|" + proc);
            return result.toString();
        } catch (Exception e) {
            log.error("getLoyaltyRanks|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getRanks() {
        try {
            long start = System.currentTimeMillis();
            log.info("getRanks|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_rank_get();
            log.info("getRanks|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getRanks|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getRanks|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return jsonObject;
        } catch (Exception e) {
            log.error("getRanks|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getCustomerRank(String msisdn) {
        try {
            long start = System.currentTimeMillis();
            log.info("getCustomerRank|Msisdn|" + msisdn + "|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_rank_account_rank() + "?isdn=" + msisdn;
            log.info("getCustomerRank|Msisdn|" + msisdn + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getCustomerRank|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getCustomerRank|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return jsonObject;
        } catch (Exception e) {
            log.error("getCustomerRank|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'loyalty:gifts'")
    public String getLoyaltyGifts() {
        JsonObject jsonObject = getGifts();
        try {
//            String key = appConfig.get_redis_key_loyalty_gifts;
//            Object redisResult = redisTemplate.opsForValue().get(key);
//            if (ObjectUtils.isEmpty(redisResult)) {
//                JsonObject jsonObject = getGifts();
//                if (jsonObject != null) {
//                    redisTemplate.opsForValue().set(key, jsonObject.toString());
//                    redisTemplate.expire(key, 1, TimeUnit.DAYS);
//                    log.info("getLoyaltyGifts|To Redis");
//                }
//            } else {
//                JsonObject jsonObject = new Gson().fromJson(redisResult.toString(), JsonObject.class);
            return jsonObject.toString();
//            }
        } catch (Exception e) {
            log.error("getGifts|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getGifts() {
        try {
            long start = System.currentTimeMillis();
            log.info("getGifts|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_reward_gift() + "?status=1";
            log.info("getGifts|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getGifts|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getGifts|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return jsonObject;
        } catch (Exception e) {
            log.error("getGifts|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getCustomerPoint(String msisdn) {
        try {
            long start = System.currentTimeMillis();
            log.info("getCustomerPoint|Msisdn|" + msisdn + "|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_point_account_point() + "?isdn=" + msisdn;
            log.info("getCustomerPoint|Msisdn|" + msisdn + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getCustomerPoint|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getCustomerPoint|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return jsonObject;
        } catch (Exception e) {
            log.error("getCustomerPoint|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getTransferHistory(String msisdn) {
        try {
            long start = System.currentTimeMillis();
            log.info("getTransferHistory|Msisdn|" + msisdn + "|START");
            // header
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            // url
            String url = configuration4Burundi.getApi_loyalty_point_transfer_history() + "?isdn=" + msisdn;
            log.info("getTransferHistory|Msisdn|" + msisdn + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            log.info("getTransferHistory|Msisdn|" + msisdn + "|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            log.info("getTransferHistory|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            //
            if (jsonObject.has("code")) {
                String code = jsonObject.get("code").getAsString();
                if (code.equals("000")) {
                    JsonObject result = new JsonObject();
                    JsonArray data = jsonObject.get("listPointTransferHistory").getAsJsonArray();
                    result.addProperty("code", 200);
                    result.addProperty("desc", "Success");
                    result.add("data", data);
                    return result;
                }
            }
        } catch (Exception e) {
            log.error("getTransferHistory|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject redeemPoint(String msisdn, int amount, String type) {
        try {
            long start = System.currentTimeMillis();
            log.info("redeemPoint|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|START|");
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("pointAmount", String.valueOf(amount));
            jsonObject.addProperty("transferType", "POINT");
            jsonObject.addProperty("pointId", 1000001);
            jsonObject.addProperty("staffUser", "viettelStaff");
            if (type.equalsIgnoreCase("DATA")) {
                jsonObject.addProperty("datatype", "DATA");
            } else {
                jsonObject.addProperty("datatype", "CHARGE");
                jsonObject.addProperty("option", 1);
            }
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("redeemPoint|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_loyalty_point_redeem(), entity, String.class);
            long proc = System.currentTimeMillis() - start;
            log.info("redeemPoint|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Response|" + response);
            log.info("redeemPoint|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|ExecuteTime|" + proc);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return result;
        } catch (Exception e) {
            log.error("redeemPoint|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject redeemPointAll(String msisdn, int amount, String type) {
        try {
            long start = System.currentTimeMillis();
            log.info("redeemPointAll|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|START|");
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Type", "application/json");
            headers.set("apikey", configuration4Burundi.getApi_loyalty_apikey());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("pointAmount", String.valueOf(amount));
            jsonObject.addProperty("transferType", "POINT");
            jsonObject.addProperty("pointId", 1000001);
            jsonObject.addProperty("staffUser", "viettelStaff");
            if (type.equalsIgnoreCase("DATA")) {
                jsonObject.addProperty("datatype", "DATA");
            } else {
                jsonObject.addProperty("datatype", "CHARGE");
                jsonObject.addProperty("option", 1);
            }
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            log.info("redeemPointAll|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Request|" + entity.toString().replace(configuration4Burundi.getApi_loyalty_apikey(), "*****"));
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_loyalty_point_redeem_all(), entity, String.class);
            long proc = System.currentTimeMillis() - start;
            log.info("redeemPointAll|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Response|" + response);
            log.info("redeemPointAll|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|ExecuteTime|" + proc);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return result;
        } catch (Exception e) {
            log.error("redeemPointAll|Msisdn|" + msisdn + "|Amount|" + amount + "|Type|" + type + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int getMaxpoint(String rankName) {
        int result = 0;
        try {
            String rank_name_format = rankName.replace(" ", "");
            String key = configuration4Burundi.getLoyalty_maxpoint_rank() + rank_name_format;
            Object redisResult = redisTemplate.opsForValue().get(key);
            if (ObjectUtils.isEmpty(redisResult)) {
                JsonObject ranks = getRanks();
                JsonArray listRankDefine = ranks.get("listRankDefine").getAsJsonArray();
                for (int i = 0; i < listRankDefine.size(); i++) {
                    String name = listRankDefine.get(i).getAsJsonObject().get("rankName").getAsString();
                    if (name.equals("Well come") && rankName.equalsIgnoreCase("Welcome")) {
                        String point = listRankDefine.get(i).getAsJsonObject().get("maxPoint").getAsString();
                        redisTemplate.opsForValue().set(key, point);
                        redisTemplate.expire(key, 1, TimeUnit.DAYS);
                        return Integer.parseInt(point) + 1;
                    }
                    if (rankName.equals(name)) {
                        String point = listRankDefine.get(i).getAsJsonObject().get("maxPoint").getAsString();
                        redisTemplate.opsForValue().set(key, point);
                        redisTemplate.expire(key, 1, TimeUnit.DAYS);
                    }
                }
            } else {
                result = Integer.parseInt(redisResult.toString()) + 1;
            }
        } catch (Exception e) {
            log.error("getMaxpoint|RankName|" + rankName + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

}
