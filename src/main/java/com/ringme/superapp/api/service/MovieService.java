package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.NameValuePair;
import org.apache.commons.httpclient.methods.GetMethod;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Log4j2
public class MovieService {
    private HttpClient httpclient;
    private MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
    public static final String WSTOKEN = "7da353b8a3246f851e0ee436d898a26d";
    @Autowired
    private Configuration4Kakoak configuration4Timor;

    @Autowired
    private RedisService redisService;

    @PostConstruct
    public void init() {
        HttpConnectionManagerParams params = connectionManager.getParams();
        params.setConnectionTimeout(10000);
        params.setMaxTotalConnections(200);
        params.setDefaultMaxConnectionsPerHost(100);
        connectionManager.setParams(params);
        httpclient = new HttpClient(this.connectionManager);
    }


    public String getMovieCategoryResult(String msisdn) {
        String result = "";
        String LOG_NAME = "getMovieCategoryResult";
        String key = "Movie:Category";
        String redisResult = "";
        
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = getMovieCategory(msisdn);
                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                if (jsonObject.get("errorCode").getAsString().equals("0")) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info(LOG_NAME + "|ToRedis");
                } else {
                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
                }
            } else {
                result = redisResult;
                log.info(LOG_NAME + "|FromRedis");
            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getMovieCategory(String msisdn) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_CATEGORY();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            httpclient.executeMethod(getMethod);
            log.info("getMovieCategory|Msisdn|" + msisdn + "|Code|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
        } catch (Exception e) {
            log.error("getMovieCategory|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getHomePageResult(String msisdn) {
        String result = "";
        String LOG_NAME = "getHomePageResult";
        String key = "Movie:HomePage";
        String redisResult = "";
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = getHomePage(msisdn);
                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                if (jsonObject.get("errorCode").getAsString().equals("0")) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info(LOG_NAME + "|ToRedis");
                } else {
                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
                }
            } else {
                result = redisResult;
                log.info(LOG_NAME + "|FromRedis");
            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getHomePage(String msisdn) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_HOME();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            getMethod.setQueryString(new NameValuePair[]{new NameValuePair("msisdn", msisdn)});
            httpclient.executeMethod(getMethod);
            log.info("getHomePage|Msisdn|" + msisdn + "|Code|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
        } catch (Exception e) {
            log.error("getHomePage|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getListByCateResult(String msisdn, String cateId, String lang, int page, int size) {
        String result = "";
        String LOG_NAME = "getListByCateResult";
        String key = "Movie:%s:%s:%s:%s";
        key = String.format(key, cateId, lang, page, size);
        String redisResult = "";
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = getListByCate(msisdn, cateId, lang, page, size);
                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                if (jsonObject.get("errorCode").getAsString().equals("0")) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info(LOG_NAME + "|ToRedis");
                } else {
                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
                }
            } else {
                result = redisResult;
                log.info(LOG_NAME + "|FromRedis");
            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getListByCate(String msisdn, String cateId, String lang, int page, int size) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_LIST_BY_CATE();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            getMethod.setQueryString(new NameValuePair[]{new NameValuePair("msisdn", URLEncoder.encode(msisdn)),
                    new NameValuePair("categoryId", cateId),
                    new NameValuePair("language", lang),
                    new NameValuePair("page", page + ""),
                    new NameValuePair("size", size + "")});
            httpclient.executeMethod(getMethod);
            log.info("getListByCate|Msisdn|" + msisdn + "|Cate|" + cateId + "|Lang|" + lang + "|Page|" + page + "|size|" + size + "|statusCode|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
//            log.info("DATA|" + result);
        } catch (Exception e) {
            log.error("getListByCate|Msisdn|" + msisdn + "|Cate|" + cateId + "|Lang|" + lang + "|Page|" + page + "|size|" + size + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String searchMovieResult(String keySearch, int page, int size, String msisdn) {
        String result = "";
        String LOG_NAME = "searchMovieResult";
        String key = "Movie:%s:%s:%s";
        key = String.format(key, keySearch, page, size);
        String redisResult = "";
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = searchMovie(keySearch, page, size, msisdn);
                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                if (jsonObject.get("errorCode").getAsString().equals("0")) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info(LOG_NAME + "|ToRedis");
                } else {
                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
                }
            } else {
                result = redisResult;
                log.info(LOG_NAME + "|FromRedis");
            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String searchMovie(String key, int page, int size, String msisdn) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_SEARCH();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            getMethod.setQueryString(new NameValuePair[]{new NameValuePair("keySearch", key),
                    new NameValuePair("page", page + ""),
                    new NameValuePair("size", size + "")});
            httpclient.executeMethod(getMethod);
            log.info("searchMovie|Msisdn|" + msisdn + "|Key|" + key + "|Page|" + page + "|Size|" + size + "|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
//            log.info("DATA|" + result);
        } catch (Exception e) {
            log.error("searchMovie|Msisdn|" + msisdn + "|Key|" + key + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getMovieRelatedResult(String msisdn, String categoryId, String language, int page, int size) {
        String result = "";
        String LOG_NAME = "getMovieRelatedResult";
        String key = "Movie:Related:%s:%s:%s:%s";
        key = String.format(key, categoryId, language, page, size);
        String redisResult = "";
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = getMovieRelated(msisdn, categoryId, language, page, size);
                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
                if (jsonObject.get("errorCode").getAsString().equals("0")) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info(LOG_NAME + "|ToRedis");
                } else {
                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
                }
            } else {
                result = redisResult;
                log.info(LOG_NAME + "|FromRedis");
            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getMovieRelated(String msisdn, String categoryId, String language, int page, int size) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_HOME();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            getMethod.setQueryString(new NameValuePair[]{new NameValuePair("msisdn", URLEncoder.encode(msisdn)),
                    new NameValuePair("categoryId", categoryId),
                    new NameValuePair("language", language),
                    new NameValuePair("page", page + ""),
                    new NameValuePair("size", size + "")});
            httpclient.executeMethod(getMethod);
            log.info("getListMovieRelated|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|statusCode|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
//            log.info("DATA|" + result);
        } catch (Exception e) {
            log.error("getListMovieRelated|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getMovieDetailResult(String msisdn, String filmId) {
        String result = "";
        String LOG_NAME = "getMovieDetailResult";
        String key = "Movie:Detail:%s";
        key = String.format(key, filmId);
        String redisResult = "";
        try {
            result = getMovieDetail(msisdn, filmId);
//            redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
//            if (StringUtils.isEmpty(redisResult)) {
//                result = getMovieDetail(msisdn, filmId);
//                JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
//                if (jsonObject.get("errorCode").getAsString().equals("0")) {
//                    redisService.getRedisUICluster().opsForValue().set(key, result);
//                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
//                    log.info(LOG_NAME + "|ToRedis");
//                } else {
//                    log.info(LOG_NAME + "|" + jsonObject.get("message").getAsString());
//                }
//            } else {
//                result = redisResult;
//                log.info(LOG_NAME + "|FromRedis");
//            }
        } catch (Exception e) {
            log.error(LOG_NAME + "|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getMovieDetail(String msisdn, String filmId) {
        String result = "";
        String url = configuration4Timor.get_MOVIE_DETAIL();
        GetMethod getMethod = null;
        try {
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            getMethod.setRequestHeader("wsToken", WSTOKEN);
            getMethod.setRequestHeader("sec-api", "");
            getMethod.setQueryString(new NameValuePair[]{new NameValuePair("filmId", filmId), new NameValuePair("msisdn", msisdn)});
            httpclient.executeMethod(getMethod);
            log.info("getMovieDetail|Msisdn|" + msisdn + "|filmId|" + filmId + "|statusCode|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }

//            log.info("DATA|" + result);
        } catch (Exception e) {
            log.error("getMovieDetail|Msisdn|" + msisdn + "|filmId|" + filmId + "|Exception|" + e.getMessage(), e);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public Set<String> deletekeys(String s) {
        try {
            Set<String> strings = redisService.getRedisUICluster().keys(s);
            redisService.getRedisUICluster().delete(strings);
            return strings;
        } catch (Exception e) {
            log.error("deletekeys|Key|" + e + "|Exception|" + e.getMessage(), e);
        }
        return new HashSet<>();
    }
}
