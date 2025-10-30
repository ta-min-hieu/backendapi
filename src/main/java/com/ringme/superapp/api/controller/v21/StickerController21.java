//package com.ringme.superapp.api.controller.v21;
//
//import com.google.gson.Gson;
//import com.google.gson.JsonArray;
//import com.google.gson.JsonElement;
//import com.google.gson.JsonObject;
//import com.ringme.superapp.api.config.AppConfig;
//import com.ringme.superapp.api.dao.mysql.StickerDao;
//import com.ringme.superapp.api.dao.mysql.entity.Sticker;
//import com.ringme.superapp.api.dao.mysql.entity.StickerItem;
//import com.ringme.superapp.api.dto.JsonStickerCollection;
//import com.ringme.superapp.api.service.AuthenticationService;
//import com.ringme.superapp.api.service.RedisService;
//import com.ringme.superapp.api.utils.ReengCode;
//import com.ringme.superapp.api.utils.ReengNotAuthorizedException;
//import org.apache.commons.io.FilenameUtils;
//import org.apache.commons.lang.StringUtils;
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Controller;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestMethod;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.ResponseBody;
//
//import java.util.List;
//
///**
// * @author nhungnt19
// */
//@RequestMapping("/v2.1/sticker")
//@Controller
//class StickerController21 {
//
//    private static final Logger logger = LogManager.getLogger(StickerController21.class);
//
//    @Autowired
//    private StickerDao stickerDao;
//    //
//    @Autowired
//    private RedisService redisService;
//    //
//    @Autowired
//    private AuthenticationService authService;
//    @Autowired
//    private AppConfig config;
//    //
//    private static final String STICKER_PREFIX = "/sticker/%s";
//    //
//    private static final String KEY_2_STICKER_COLLECTION_INFO = "GLOBAL_STICKER:STICKER_COLLECTION_INFO_%s";
//    private static final String KEY_2_ALL_COLLECTION = "GLOBAL_STICKER:STICKER_ALL_COLLECTION_%s";
//    private static final String KEY_2_COLLECTION_INFO = "GLOBAL_STICKER:COLLECTION_INFO_%s";
//
//    //
//    @RequestMapping(value = "/getStickerCollectionInfo", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    @ResponseBody
//    public JsonObject getStickerCollectionInfo(@RequestParam("msisdn") String msisdn, //
//                                               @RequestParam("token") String token, //
//                                               @RequestParam("countryCode") String countryCode) {
//        String logInfo = "[GET STICKER COLLECTION 2.1]|msisdn=" + msisdn + " | " + countryCode;
//        logger.info(logInfo);
//        JsonObject result = new JsonObject();
//        try {
//            long start = System.currentTimeMillis();
//            if (StringUtils.isEmpty(msisdn) || StringUtils.isEmpty(token) || StringUtils.isEmpty(countryCode)) {
//                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
//            }
//
//            authService.authen(msisdn, token);
//
//            String supportContryCode = config.getStickerCountryCode();
//            if (!supportContryCode.contains(countryCode.toUpperCase())) {
//                logger.info(logInfo + " Replace to US");
//                countryCode = "US";
//            }
//
//            String cacheKey = String.format(KEY_2_STICKER_COLLECTION_INFO, countryCode);
//
//            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(cacheKey);
////            result = new Gson().fromJson(redisResult, JsonObject.class);
//            if (StringUtils.isEmpty(redisResult)) {
//                List<Sticker> lsSticker = stickerDao.getStickerStickyByCountryCode(countryCode);
//
//                JsonArray stArray = new JsonArray();
//                //
//                convertListToJsonArray(lsSticker, stArray, countryCode);
//
//                JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//                // add sticker collection info
//                jobj.add("stickerCollection", stArray);
//
//                long storeNumber = stickerDao.countAllSticker(countryCode);
//                List<Integer> listNew = stickerDao.getNewStickerCollection(countryCode);
//                // add Sticker Store Info
//                JsonElement jStickerStoreInfo = getStickerStoreJObj(storeNumber, listNew);
//                jobj.add("storeInfo", jStickerStoreInfo);
//
//                //
//                result = jobj;
//
//                redisService.getRedisUICluster().opsForValue().set(cacheKey, result);
//            }
//            logger.info("[GET STICKER COLLECTION 2.1] msisdn: " + msisdn + "|ExecuteTime: "
//                    + (System.currentTimeMillis() - start));
//        } catch (ReengNotAuthorizedException re) {
//            logger.error("[GET STICKER COLLECTION 2.1]|msisdn=" + msisdn + "|" + token + "|ex=" + re.toString(), re);
//            logger.error(re.getReengCode().getOtpJsonObj());
//            return re.getReengCode().getOtpJsonObj();
//        } catch (Exception e) {
//            logger.error("[GET STICKER COLLECTION 2.1]|" + msisdn + "|" + token, e);
//            logger.error(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
//            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//        }
//
//        return result;
//    }
//
//    @RequestMapping(value = "/getAllStickerCollection", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    @ResponseBody
//    public JsonObject getAllStickerCollection(@RequestParam("msisdn") String msisdn, //
//                                              @RequestParam("token") String token, //
//                                              @RequestParam("countryCode") String countryCode) {
//        String logInfo = "[GET ALL STICKER 2.1]|" + msisdn + "|" + countryCode;
//        logger.info(logInfo);
//        JsonObject result = new JsonObject();
//        try {
//            long start = System.currentTimeMillis();
//            if (StringUtils.isEmpty(msisdn) || StringUtils.isEmpty(token) || StringUtils.isEmpty(countryCode)) {
//                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
//            }
//            authService.authen(msisdn, token);
//
//            String supportContryCode = config.getStickerCountryCode();
//            if (!supportContryCode.contains(countryCode.toUpperCase())) {
//                logger.info(logInfo + " Replace to US");
//                countryCode = "US";
//            }
//            String cacheKey = String.format(KEY_2_ALL_COLLECTION, countryCode);
//
//            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(cacheKey);
//
//            if (StringUtils.isEmpty(redisResult)) {
//
//                List<Sticker> lsSticker = stickerDao.getStickerCollection(countryCode);
//                JsonArray stArray = new JsonArray();
//
//                convertListToJsonArray(lsSticker, stArray, countryCode);
//
//                JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//                jobj.add("stickerCollection", stArray);
//
//                // addd StoreInfo
//                long storeNumber = stickerDao.countAllSticker(countryCode);
//
//                List<Integer> listNew = stickerDao.getNewStickerCollection(countryCode);
//
//                // add Sticker Store Info
//                JsonElement jStickerStoreInfo = getStickerStoreJObj(storeNumber, listNew);
//                jobj.add("storeInfo", jStickerStoreInfo);
//
//                //
//                result = jobj;
//                redisService.getRedisUICluster().opsForValue().set(cacheKey, result);
//
//            }
//            logger.info("[GET ALL STICKER 2.1] msisdn: " + msisdn + "|ExecuteTime: "
//                    + (System.currentTimeMillis() - start));
//        } catch (ReengNotAuthorizedException re) {
//            logger.error("[GETALL STICKER 2.1]|" + msisdn + "|" + token, re);
//            logger.error(re.getReengCode().getOtpJsonObj());
//            return re.getReengCode().getOtpJsonObj();
//        } catch (Exception e) {
//            logger.error("[GETALL STICKER 2.1]|" + msisdn + "|" + token, e);
//            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//
//        }
//
//        return result;
//    }
//
//    @RequestMapping(value = "/getCollectionInfo", params = {
//            "collectionId"}, method = RequestMethod.GET, produces = "application/json; charset=utf-8")
//    @ResponseBody
//    public JsonObject getCollectionInfo(@RequestParam("msisdn") String msisdn, //
//                                        @RequestParam("token") String token, //
//                                        @RequestParam("countryCode") String countryCode, //
//                                        @RequestParam("collectionId") String collectionId) {
//        String logInfo = "[GET COLLECTION 2.1]|" + msisdn + "|" + countryCode + "|" + collectionId;
//        logger.info(logInfo);
//        JsonObject result = new JsonObject();
//        try {
//            long start = System.currentTimeMillis();
//            if (StringUtils.isEmpty(msisdn) || StringUtils.isEmpty(token) || StringUtils.isEmpty(countryCode)
//                    || StringUtils.isEmpty(collectionId)) {
//                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
//            }
//
//            authService.authen(msisdn, token);
//
//            String cacheKey = String.format(KEY_2_COLLECTION_INFO, collectionId);
//
//            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(cacheKey);
//
//            if (StringUtils.isEmpty(redisResult)) {
//                result = getJsonCollecitonInfo(collectionId, countryCode);
//
//                if (result != null) {
//
//                    redisService.getRedisUICluster().opsForValue().set(cacheKey, result);
//
//                } else {
//                    JsonObject obj = new JsonObject();
//
//                    obj.addProperty("code", 404);
//                    obj.addProperty("desc", "Sticker Not found");
//
//                    return obj;
//                }
//            }
//            logger.info(
//                    "[GET COLLECTION 2.1] msisdn: " + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
//        } catch (ReengNotAuthorizedException re) {
//            logger.error("[GET COLLECTION 2.1]|" + msisdn + "|" + countryCode + "|" + collectionId, re);
//            return re.getReengCode().getOtpJsonObj();
//        } catch (Exception e) {
//            logger.error("[GET COLLECTION 2.1]|" + msisdn + "|" + countryCode + "|" + collectionId, e);
//            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//
//        }
//
//        return result;
//    }
//
//    private JsonObject getJsonCollecitonInfo(String collectionId, String countryCode) {
//
//
//        List<Sticker> lsSticker = stickerDao.getSticker(collectionId);
//        if (lsSticker.size() > 0) {
//            JsonArray stArray = new JsonArray();
//            Sticker sticker = lsSticker.get(0);
//            // get listStickerItem
//            List<StickerItem> list = stickerDao.getStickerItem(collectionId);
//            //
//            convertColectionToJson(stArray, sticker, list, countryCode);
//
//            JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//            jobj.add("stickerCollection", stArray);
//
//            return jobj;
//        }
//        return new JsonObject();
//    }
//
//    private void convertListToJsonArray(List<Sticker> lsSticker, JsonArray stArray, String countryCode) {
//        for (Sticker sticker : lsSticker) {
//
//            JsonObject obj = stickerCollectionToJson(sticker, null, countryCode);
//
//            stArray.add(obj);
//        }
//    }
//
//    private void convertColectionToJson(JsonArray stArray, Sticker sticker, List<StickerItem> listStickerItem,
//                                        String countryCode) {
//
//        JsonObject obj = stickerCollectionToJson(sticker, listStickerItem, countryCode);
//
//        stArray.add(obj);
//    }
//
//    /**
//     * @param stickerCollection
//     * @param listStickerItem   : null neu khong co
//     * @return
//     */
//    private JsonObject stickerCollectionToJson(Sticker stickerCollection, List<StickerItem> listStickerItem,
//                                               String countryCode) {
//        JsonObject obj = new JsonObject();
//
//        obj.addProperty("collectionId", stickerCollection.getId());
//        // if ("HT".equalsIgnoreCase(countryCode) && 47 ==
//        // stickerCollection.getId()) {
//        // obj.addProperty("collectionName", "Joyeux Anniversaire");
//        // } else {
//        obj.addProperty("collectionName", stickerCollection.getName());
//        // }
//
//        obj.addProperty("numberSticker", stickerCollection.getItem_total());
//        String avatarUrl = stickerCollection.getIcon_url() + "?t=" + stickerCollection.getModifyDate().getTime();
//        obj.addProperty("collectionAvatar", avatarUrl);
//        String previewUrl = stickerCollection.getPreview_url() + "?t=" + stickerCollection.getModifyDate().getTime();
//        obj.addProperty("collectionPreview", previewUrl);
//        //
//        obj.addProperty("type", stickerCollection.getType());
//        obj.addProperty("tick", stickerCollection.getTick());
//        obj.addProperty("general", stickerCollection.getGeneral());
//        //
//        String prefix = String.format(STICKER_PREFIX, stickerCollection.getId());
//        obj.addProperty("prefix", prefix); // subpath of sticker
//        //
//        if (listStickerItem != null && listStickerItem.size() > 0) {
//            JsonArray stArray = new JsonArray();
//            for (StickerItem stickerItem : listStickerItem) {
//                JsonObject jItem = stickerItemToJson(stickerItem);
//                stArray.add(jItem);
//            }
//            obj.add("stickers", stArray);
//        }
//        //
//        return obj;
//    }
//
//    private JsonObject stickerItemToJson(StickerItem stickerItem) {
//        JsonObject obj = new JsonObject();
//
//        obj.addProperty("stickerId", stickerItem.getStickerItemId());
//        obj.addProperty("name", stickerItem.getStickerItemName());
//        obj.addProperty("type", stickerItem.getItemType());
//        obj.addProperty("img", getName(stickerItem.getImageUrl()));
//        obj.addProperty("voice", getName(stickerItem.getVoiceUrl()));
//        obj.addProperty("order", (stickerItem.getiOrder()));
//
//        return obj;
//    }
//
//    private String getName(String path) {
//        return FilenameUtils.getName(path);
//    }
//
//    private JsonElement getStickerStoreJObj(long storeNumber, List<Integer> listNew) {
//
//        JsonStickerCollection json = new JsonStickerCollection();
//        json.setStoreName(config.getStickerStoreName());
//        json.setStoreNumber((int) storeNumber);
//        json.setStoreAvatar(config.getStickerStoreAvatar());
//        json.setStoreIcon(config.getStickerStoreIcon());
//        json.setNewCollections(listNew);
//        Gson gson = new Gson();
//        return gson.toJsonTree(json, JsonStickerCollection.class);
//
//    }
//
//}
