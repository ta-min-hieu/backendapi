package com.ringme.superapp.api.controller.v21;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.StickerDao;
import com.ringme.superapp.api.dao.mysql.entity.Sticker;
import com.ringme.superapp.api.dao.mysql.entity.StickerItem;
import com.ringme.superapp.api.dao.mysql.entity.StickerResult;
import com.ringme.superapp.api.dto.JsonStickerCollection;
import com.ringme.superapp.api.utils.ReengCode;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.io.FilenameUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author nhungnt19
 */
@Log4j2
@RequestMapping("/sticker")
@Controller
class StickerController22 {
    @Autowired
    private StickerDao stickerDao;
    @Autowired
    private AppConfig config;

    @RequestMapping(value = "/getAllCollection/v2.2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> getAllCollection(@RequestParam("msisdn") String msisdn, //
                                       @RequestParam("reqTime") String reqTime, //
                                       @RequestParam("dataEncrypt") String dataEncrypt, //
                                       @RequestParam("countryCode") String countryCode, HttpServletRequest httpServletRequest) {
        long start = System.currentTimeMillis();
        String logInfo = "getAllCollectionV2.2|msisdn=" + msisdn + "|" + reqTime + "|" + countryCode + "|";// +
        // dataEncrypt;
        //logger.info(logInfo);
        try {
            if (StringUtils.isEmpty(msisdn) || StringUtils.isEmpty(reqTime) || StringUtils.isEmpty(countryCode)) {
                return ResponseEntity.ok(ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj());
            }

            String supportContryCode = config.getStickerCountryCode();
            if (!supportContryCode.contains(countryCode.toUpperCase())) {
                log.info(logInfo + " Replace to US");
                countryCode = "US";
            }

            StickerResult resultSticker = stickerDao.getStickerStickyv22New();
            JsonArray stArray = new JsonArray();
            List<Sticker> lsSticker = resultSticker.getLsSticker();
            List<Integer> listNew = resultSticker.getListNew();
            long storeNumber = resultSticker.getStoreNumber();

            convertListToJsonArray(lsSticker, stArray, countryCode);

            JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
            // add sticker collection info
            jobj.add("stickerCollection", stArray);

            StickerResult resultStickerDelAndDis = stickerDao.getStickerCollecDeletedAndDisabled(countryCode);
            List<Integer> listDisabled = resultStickerDelAndDis.getListDisabled();
            List<Integer> listDeleted = resultStickerDelAndDis.getListDeleted();

            JsonElement jStickerStoreInfo = getStickerStoreJObj(storeNumber, listNew, listDeleted,
                    listDisabled);
            jobj.add("storeInfo", jStickerStoreInfo);


            log.info("msisdn: " + msisdn + ", ExecuteTime: " + (System.currentTimeMillis() - start));
            return ResponseEntity.ok(jobj);
        } catch (Exception e) {
            log.error("getAllCollectionV2.2|msisdn=" + msisdn + "|" + reqTime + "|" + countryCode + "|"
                    + dataEncrypt + "|ex=" + e.toString(), e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
    }

    private void convertListToJsonArray(List<Sticker> lsSticker, JsonArray stArray, String countryCode) {
        for (Sticker sticker : lsSticker) {

            JsonObject obj = stickerCollectionToJson(sticker, null, countryCode);

            stArray.add(obj);
        }
    }


    private JsonObject stickerCollectionToJson(Sticker stickerCollection, List<StickerItem> listStickerItem,
                                               String countryCode) {
        JsonObject obj = new JsonObject();

        obj.addProperty("collectionId", stickerCollection.getId());
        // if ("HT".equalsIgnoreCase(countryCode) && 47 ==
        // stickerCollection.getId()) {
        // obj.addProperty("collectionName", "Joyeux Anniversaire");
        // } else {
        obj.addProperty("collectionName", stickerCollection.getName());
        // }

        obj.addProperty("numberSticker", stickerCollection.getItem_total());
        //
        String avatarUrl = stickerCollection.getIcon_url() + "?t=" + stickerCollection.getModifyDate().getTime();
        obj.addProperty("collectionAvatar", avatarUrl);
        String previewUrl = stickerCollection.getPreview_url() + "?t=" + stickerCollection.getModifyDate().getTime();
        obj.addProperty("collectionPreview", previewUrl);
        //
        obj.addProperty("type", stickerCollection.getType());
        obj.addProperty("tick", stickerCollection.getTick());
        obj.addProperty("order", stickerCollection.getOrder());
        obj.addProperty("general", stickerCollection.getGeneral());
        obj.addProperty("modifyDate", stickerCollection.getModifyDate().getTime());
        obj.addProperty("modifyItem", stickerCollection.getModifyItem().getTime());
        //
        //String prefix = String.format(STICKER_PREFIX, stickerCollection.getId());
        String prefix = stickerCollection.getSticker_url().substring(0, stickerCollection.getSticker_url().lastIndexOf("/"));
        obj.addProperty("prefix", prefix); // subpath of sticker
        //
        if (listStickerItem != null && listStickerItem.size() > 0) {
            JsonArray stArray = new JsonArray();
            for (StickerItem stickerItem : listStickerItem) {
                JsonObject jItem = stickerItemToJson(stickerItem);
                stArray.add(jItem);
            }
            obj.add("stickers", stArray);
        }
        //
        return obj;
    }

    private JsonObject stickerItemToJson(StickerItem stickerItem) {
        JsonObject obj = new JsonObject();

        obj.addProperty("stickerId", stickerItem.getStickerItemId());
        obj.addProperty("name", stickerItem.getStickerItemName());
        obj.addProperty("type", stickerItem.getItemType());
        obj.addProperty("img", getName(stickerItem.getImageUrl()));
        obj.addProperty("voice", getName(stickerItem.getVoiceUrl()));
        obj.addProperty("order", (stickerItem.getiOrder()));
        return obj;
    }

    private String getName(String path) {
        return FilenameUtils.getName(path);
    }

    private JsonElement getStickerStoreJObj(long storeNumber, List<Integer> listNew, List<Integer> listDeleted,
                                            List<Integer> listDisabled) {

        JsonStickerCollection json = new JsonStickerCollection();
        json.setStoreName(config.getStickerStoreName());
        json.setStoreNumber((int) storeNumber);
        json.setStoreAvatar(config.getStickerStoreAvatar());
        json.setStoreIcon(config.getStickerStoreIcon());
        json.setNewCollections(listNew);
        json.setDeletedCollections(listDeleted);
        json.setDisabledCollections(listDisabled);
        Gson gson = new Gson();
        return gson.toJsonTree(json, JsonStickerCollection.class);

    }


}
