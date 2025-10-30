package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.MovieService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Set;

@Controller
@RequestMapping("/api/v1")
public class MovieController {
    @Autowired
    private MovieService movieService;
    @Autowired
    AuthenticationService authService;

    private static final Logger logger = LogManager.getLogger(MovieController.class);

    /*
     * Get list movie home page
     * */
    @RequestMapping(value = "/get-home-films", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getHomePage(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        String result = "{}";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            //TODO tam thoi comment do chua trien khai burundi
//            result = movieService.getHomePageResult(msisdn);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getHomePage|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getHomePage|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    /*
     * Search movie
     * */
    @RequestMapping(value = "/search-films", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject searchMovie(HttpServletRequest request,
                              @RequestParam(value = "keySearch", required = true) String keySearch,
                              @RequestParam(value = "page", required = true) int page,
                              @RequestParam(value = "size", required = true) int size) {
        String result = "";
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            result = movieService.searchMovieResult(keySearch, page, size, msisdn);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("searchMovie|Msisdn|" + msisdn + "|Key|" + keySearch + "|Page|" + page + "|Size|" + size + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("searchMovie|Msisdn|" + msisdn + "|Key|" + keySearch + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    /*
     * Get list movie categories
     * */
    @RequestMapping(value = "/get-film-category-list", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getListCategory(HttpServletRequest request) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            result = movieService.getMovieCategoryResult(msisdn);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListCategoryMovie|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListCategoryMovie|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    /*
     * Get list moive by category
     * */
    @RequestMapping(value = "/get-films-by-category", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getListCategoryMovie(HttpServletRequest request,
                                       @RequestParam(value = "categoryId", required = true) String categoryId,
                                       @RequestParam(value = "language", required = true) String language,
                                       @RequestParam(value = "page", required = true) int page,
                                       @RequestParam(value = "size", required = true) int size) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            result = movieService.getListByCateResult(msisdn, categoryId, language, page, size);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListCategoryMovie|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListCategoryMovie|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    /*
     * Get moive detail
     * */
    @RequestMapping(value = "/get-film-detail", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getMovieDetail(HttpServletRequest request,
                                 @RequestParam(value = "filmId", required = true) String filmId) {
        String result = "";
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            result = movieService.getMovieDetailResult(msisdn, filmId);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getMovieDetail|Msisdn|" + msisdn + "|FilmId|" + filmId + "|ExecuteTime|" + proc);
            // write log
//            JsonObject jsonObject = new Gson().fromJson(result, JsonObject.class);
//            if (jsonObject.get("errorCode").getAsString().equals("0")) {
//                String timeLog = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
//                String logInfo = timeLog + "|" + msisdn + "|FILM|" + filmId;
//                filmLog.info(logInfo);
//            }
        } catch (Exception e) {
            logger.error("getMovieDetail|Msisdn|" + msisdn + "|FilmId|" + filmId + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    /*
     * Get list related movies
     * */
    @RequestMapping(value = "/get-related-film", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject getListMovieRelated(HttpServletRequest request,
                                      @RequestParam(value = "categoryId", required = true) String categoryId,
                                      @RequestParam(value = "language", required = true) String language,
                                      @RequestParam(value = "page", required = true) int page,
                                      @RequestParam(value = "size", required = true) int size) {
        String result = "";
        String msisdn = authService.getUserNameFromHttpRequest(request);
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        try {
            result = movieService.getMovieRelatedResult(msisdn, categoryId, language, page, size);
            jsonObject = new Gson().fromJson(result,JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListMovieRelated|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getListMovieRelated|Msisdn|" + msisdn + "|Cate|" + categoryId + "|Lang|" + language + "|Page|" + page + "|size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }
    @PostMapping("/by/prefix")
    @ResponseBody
    public ResponseEntity<?> deleteCacheByPrefix(@RequestParam("key") String key) {
        try {
            long start = System.currentTimeMillis();
            Set<String> strings = movieService.deletekeys(key + "*");
            long proc = System.currentTimeMillis() - start;
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", new Gson().toJsonTree(strings));
            logger.info("deleteCacheByPrefix|Key|" + key + "|ExecuteTime|" + proc);
            return ResponseEntity.ok().body(jsonObject);
        } catch (Exception e) {
            logger.error("deleteCacheByPrefix|Key|" + key + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok().body("Delete no key");
    }
}
