package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.dao.mongo.BlockCollection;
import com.ringme.superapp.api.dao.mongo.entity.Blocked;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.dto.JsonBlock;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.RabbitMqUtils;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.XXTea;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.ConverterNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequestMapping("/block")
@Controller
public class BlockController {
    private static Logger logger = LogManager.getLogger(BlockController.class);

    @Autowired
    private BlockCollection blockCollection;
    @Autowired
    private RSAService rsaService;
    @Autowired
    private RedisService redisService;

    @Autowired
    private RabbitMqUtils rabbitmq;
    @Autowired
    AuthenticationService authService;

    @RequestMapping(value = "/addBlockList/v4", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject addBlocklistV4(@RequestParam("blocklist") String blocklist, //
                                     @RequestParam("type") String type, //
                                     @RequestParam("timestamp") String timeStamp, //
                                     @RequestParam(required = false, value = "security") String dataEncrypt, //
                                     HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String logInfo = "[BLOCKLIST ADD V4] msisdn=" + msisdn + " timeStamp=" + timeStamp + " blockList=" + blocklist
                + "|type=" + type;
        logger.info(logInfo);
        long start = System.currentTimeMillis();
        JsonObject result = new JsonObject();
        try {
            if (!ReengUtils.isPhoneNumberNational(msisdn))
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();

            JSecurityObj secObj = rsaService.getObj(dataEncrypt);
            if (secObj == null) {
                logger.warn("[BLOCKLIST ADD V4] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }

            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + blocklist + type + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, secObj)) {
                logger.error("[BLOCKLIST ADD V4] - msisdn NOT_AUTHORIZED " + msisdn + " token =" + token);
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
            }

            String tokenClient = secObj.getToken();

            // end authen
            //
            JsonObject data = processAddBlocklist(msisdn, blocklist);

            String dataEnc = XXTea.encryptToBase64String(data.toString(), tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            result = obj;
            pushToQueue(msisdn, blocklist);
        } catch (ConverterNotFoundException e) {
            logger.error("[BLOCKLIST ADD V4] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("[BLOCKLIST ADD V4] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[BLOCKLIST ADD V4] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        return result;
    }

    @RequestMapping(value = "/removeBlockList/v3", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject removeBlocklistV3(
                                        @RequestParam("blocklist") String blocklist, //
                                        @RequestParam("timestamp") String timeStamp, //
                                        @RequestParam(required = false, value = "security") String dataEncrypt, //
                                        HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String logInfo = "[BLOCKLIST REMOVE V3] msisdn=" + msisdn + " timeStamp=" + timeStamp + " blockList="
                + blocklist;
        logger.info(logInfo);
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (!ReengUtils.isPhoneNumberNational(msisdn))
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();

            JSecurityObj secObj = rsaService.getObj(dataEncrypt);
            if (secObj == null) {
                logger.warn("[BLOCKLIST REMOVE V3] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }

            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + blocklist + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, secObj))
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();

            String tokenClient = secObj.getToken();
            //
            JsonObject data = processRemoveBlocklist(msisdn, blocklist);

            String dataEnc = XXTea.encryptToBase64String(data.toString(), tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            result = obj;

        } catch (ConverterNotFoundException e) {
            logger.error("[BLOCKLIST REMOVE V3] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("[BLOCKLIST REMOVE V3] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[BLOCKLIST REMOVE V3] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        return result;
    }

    //////////////////////////

    @RequestMapping(value = "/getBlockList/v5", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getBlockListV5(
                                     @RequestParam("clientType") String clientType, //
                                     @RequestParam("timestamp") String timeStamp, //
                                     @RequestParam(required = false, value = "security") String dataEncrypt, //
                                     HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String logInfo = "[BLOCKLIST GET V5] msisdn=" + msisdn;
        logger.info(logInfo);
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (!ReengUtils.isPhoneNumberNational(msisdn))
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();

            JSecurityObj secObj = rsaService.getObj(dataEncrypt);
            if (secObj == null) {
                logger.warn("[BLOCKLIST GET V5] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }

            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + clientType + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, secObj))
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();

            String tokenClient = secObj.getToken();
            // end authen

            String data = processGetBlocklistV2(msisdn);

            String dataEnc = XXTea.encryptToBase64String(data, tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            result = obj;
            //
        } catch (ConverterNotFoundException e) {
            logger.error("[BLOCKLIST GET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("[BLOCKLIST GET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[BLOCKLIST GET V5] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        return result;
    }


    @RequestMapping(value = "/setBlockChat/v5", method = {
            RequestMethod.POST}, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setBlockChatV5(
                                     @RequestParam("blocklist") String blocklist, //
                                     @RequestParam("clientType") String clientType, //
                                     @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                     @RequestParam(value = "languageCode", required = false, defaultValue = "") String language, //
                                     @RequestParam(value = "countryCode", required = false, defaultValue = "") String country, //
                                     @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                     @RequestParam("timestamp") String timeStamp, //
                                     @RequestParam(required = false, value = "security") String dataEncrypt, //
                                     HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String logInfo = "[BLOCKCHAT SET V5] msisdn=" + msisdn + " timeStamp=" + timeStamp + "|blocklist=" + blocklist
                + "|desktop=" + desktop;
        logger.info(logInfo);
        JsonObject result = new JsonObject();
        String tokenClient = "";
        long start = System.currentTimeMillis();
        try {
            if (!ReengUtils.isPhoneNumberNational(msisdn) || StringUtils.isEmpty(blocklist))
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();

            JSecurityObj secObj = rsaService.getObj(dataEncrypt);
            if (secObj == null) {
                logger.warn("[BLOCKCHAT SET V5] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(
                    msisdn + clientType + blocklist + revision + language + country + desktop + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, secObj))
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();

            tokenClient = secObj.getToken();
            // end authen
            JsonObject data = processSetBlockV2(msisdn, blocklist, "blockChat");
            String dataEnc = XXTea.encryptToBase64String(data.toString(), tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            result = obj;

            /* SEND NOTIFY TO OTHER PLATFORM UPDATE BLOCK LIST */
            //sendEventConfig(msisdn, clientType, desktop);

        } catch (ConverterNotFoundException e) {
            logger.error("[BLOCKCHAT SET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("[BLOCKCHAT SET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[BLOCKCHAT SET V5] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        return result;
    }

    @RequestMapping(value = "/setBlockPush/v5", method = {
            RequestMethod.POST}, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setBlockPushV5(
                                     @RequestParam("clientType") String clientType, //
                                     @RequestParam("blocklist") String blocklist, //
                                     @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                     @RequestParam(value = "languageCode", required = false, defaultValue = "") String language, //
                                     @RequestParam(value = "countryCode", required = false, defaultValue = "") String country, //
                                     @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                     @RequestParam("timestamp") String timeStamp, //
                                     @RequestParam(required = false, value = "security") String dataEncrypt, //
                                     HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String logInfo = "[BLOCKPUSH SET V5] msisdn=" + msisdn + " timeStamp=" + timeStamp + "|blocklist=" + blocklist
                + "|desktop=" + desktop;
        logger.info(logInfo);
        JsonObject result = new JsonObject();
        String tokenClient = "";
        long start = System.currentTimeMillis();
        try {
            if (!ReengUtils.isPhoneNumberNational(msisdn) || StringUtils.isEmpty(blocklist))
                return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();

            JSecurityObj secObj = rsaService.getObj(dataEncrypt);
            if (secObj == null) {
                logger.warn("[BLOCKPUSH SET V5] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
                return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(
                    msisdn + clientType + blocklist + revision + language + country + desktop + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, secObj))
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();

            tokenClient = secObj.getToken();

            // end authen
            JsonObject data = processSetBlockV2(msisdn, blocklist, "blockPush");

            String dataEnc = XXTea.encryptToBase64String(data.toString(), tokenClient);
            JsonObject obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("data", dataEnc);
            result = obj;

            /* SEND NOTIFY TO OTHER PLATFORM UPDATE BLOCK LIST */
            //sendEventConfig(msisdn, clientType, desktop);

        } catch (ConverterNotFoundException e) {
            logger.error("[BLOCKPUSH SET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        } catch (Exception e) {
            logger.error("[BLOCKPUSH SET V5] msisdn=" + msisdn, e);
            result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        logger.info("[BLOCKPUSH SET V5] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
        return result;
    }

    private JsonObject processRemoveBlocklist(String msisdn, String blocklist) {
        msisdn = ReengUtils.convertNumberold2new(msisdn);
        List<String> blockList = parserJson(blocklist);
        try {
            // remove or update
            for (String buser : blockList) {
                blockCollection.removeBlockChatV3(msisdn, buser);
                // remove cache
                redisService.getRedisUICluster().delete("blockv2:" + msisdn + ":" + buser);
            }
        } catch (Exception e) {
            logger.error("[BLOCK REMOVE] msisdn=" + msisdn, e);
        }
        //
        return ReengCode.SUCCESSFUL.getOtpJsonObj();
    }

    // old version - block chat
    private JsonObject processAddBlocklist(String subscriber, String blocklist) {
        subscriber = ReengUtils.convertNumberold2new(subscriber);
        List<String> blockList = parserJson(blocklist);
        try {
            for (String buser : blockList) {
                blockCollection.addBlockChatV3(subscriber, buser);
            }
        } catch (Exception e) {
            logger.error("[BLOCK ADD] msisdn=" + subscriber, e);
        }
        return ReengCode.SUCCESSFUL.getOtpJsonObj();
    }


    private String processGetBlocklistV2(String msisdnIn) throws Exception {
        Gson gson = new Gson();
        String msisdn = ReengUtils.convertNumberold2new(msisdnIn);

        List<String> blockChat = new ArrayList<String>();
        List<String> blockPush = new ArrayList<String>();
        //
        List<Blocked> bmV2 = blockCollection.getBlockBySubscriberV3(msisdn);
        if (CollectionUtils.isNotEmpty(bmV2)) {
            for (Blocked b : bmV2) {
                if (b.getBlockChat() != null && b.getBlockChat() == 1)
                    blockChat.add(b.getMsisdn());

                if (b.getBlockPush() != null && b.getBlockPush() == 1)
                    blockPush.add(b.getMsisdn());
            }
        }

        //
        JsonBlock jsonBlock = new JsonBlock(ReengCode.SUCCESSFUL);
        jsonBlock.setBlockChat(blockChat);
        jsonBlock.setBlockPush(blockPush);

        return gson.toJson(jsonBlock);
    }


    private JsonObject processSetBlockV2(String sub, String blocklist, String type) {
        String subscriber = ReengUtils.convertNumberold2new(sub);
        Map<String, Integer> blockChat = parserJsonToMap(blocklist);
        // remove new v
        try {
            for (Map.Entry<String, Integer> entry : blockChat.entrySet()) {
                if (entry.getValue() != null && entry.getValue() == 1) {
                    if ("blockChat".equals(type)) {
                        blockCollection.addBlockChatV3(subscriber, entry.getKey());
                    } else if ("blockPush".equals(type)) {
                        blockCollection.addBlockPushV3(subscriber, entry.getKey());
                    }
                } else {
                    if ("blockChat".equals(type)) {
                        blockCollection.removeBlockChatV3(subscriber, entry.getKey());
                    } else if ("blockPush".equals(type)) {
                        blockCollection.removeBlockPushV3(subscriber, entry.getKey());
                    }
                }
                redisService.getRedisUICluster().delete("blockv2:" + subscriber + ":" + entry.getKey());
            }

        } catch (Exception e) {
            logger.error("[SET BLOCKLIST V2] msisdn=" + subscriber, e);
        }
        /////////
        return ReengCode.SUCCESSFUL.getOtpJsonObj();
    }

    private List<String> parserJson(String blocklist) {
        List<String> blockList = new ArrayList<String>();
        JsonParser jsonParser = new JsonParser();
        JsonArray jsonArray = (JsonArray) jsonParser.parse(blocklist);

        for (int i = 0; i < jsonArray.size(); i++) {
            String msisdn = jsonArray.get(i).getAsString();
            blockList.add(ReengUtils.convertNumberold2new(msisdn));
        }
        return blockList;
    }

    private Map<String, Integer> parserJsonToMap(String blocklist) {
        Map<String, Integer> blockList = new HashMap<>();
        JsonParser jsonParser = new JsonParser();
        JsonArray jsonArray = (JsonArray) jsonParser.parse(blocklist);

        for (int i = 0; i < jsonArray.size(); i++) {
            JsonObject block_ = jsonArray.get(i).getAsJsonObject();
            String msisdn = block_.get("msisdn").getAsString();
            blockList.put(ReengUtils.convertNumberold2new(msisdn), block_.get("status").getAsInt());
        }
        return blockList;
    }

    private void pushToQueue(String msisdn, String block) {
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("msisdn", msisdn);
        map.put("block", block);
        String msg = ReengUtils.toJson(map);
        rabbitmq.sendMessage2Queue("block_notify", msg);
        logger.info("pushToQueue block_notify msisdn=" + msisdn + "|msg=" + msg);

    }

}
