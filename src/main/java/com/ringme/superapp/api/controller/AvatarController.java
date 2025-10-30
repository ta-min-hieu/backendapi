package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.UploadFile;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.service.*;
import com.ringme.superapp.api.utils.JsonResult;
import com.ringme.superapp.api.utils.ReengUtils;

import net.coobird.thumbnailator.Thumbnails;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.ConverterNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RequestMapping("/upload")
@Controller
public class AvatarController {

    private static final Logger logger = LogManager.getLogger(AvatarController.class);

    @Autowired
    private AppConfig config;

    @Autowired
    private UserInfoService userInfoService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private RSAService rsaService;

    @Autowired
    private UserInfoCollection userInfoCollection;
    @Autowired
    private AuthenticationService authService;
    @Autowired
    private AppConfig appConfig;

    @RequestMapping(value = "/avatar/v3", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject uploadAvatarV3(@ModelAttribute UploadFile uf, @RequestParam("timestamp") String timeStamp,
                                     @RequestParam(required = false, value = "security") String dataEncrypt, HttpServletRequest request) throws IOException {

        JsonObject result = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            Date now = new Date();
            MultipartFile uploadfile = uf.getUploadfile();
            if (uploadfile == null) {
                logger.warn("[UPLOAD AVATAR V3]|FAIL|" + uf.getMsisdn() + "|upload file null");
                return new JsonResult(-1, "upload fail").toStringNew();
            }
            // buoc 1:
            logger.info("[UPLOAD AVATAR V3]|REQUEST|" + uf.getMsisdn() + "|File|" + uf.getUploadfile().getOriginalFilename());
//            String msisdn = uf.getMsisdn();
            if (uploadfile.getSize() > Long.parseLong(config.getMaxSizeFile()) * 1024 * 1024) {
                logger.info(
                        "[UPLOAD AVATAR V3]|FAIL|" + msisdn + "|" + uploadfile.getOriginalFilename() + " too large");
                return new JsonResult(-4, "file upload too large").toStringNew();
            }
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                JSecurityObj seObj = rsaService.getObj(dataEncrypt);
                if (seObj == null) {
                    logger.warn("[UPLOAD AVATAR V3]|FAIL|" + uf.getMsisdn() + "|not decry with security: " + dataEncrypt);
                    return new JsonResult(-1, "upload fail").toStringNew();
                }
                String token = redisService.getUserToken(msisdn);
                String md5String = ReengUtils.encryptMD5(msisdn + token + timeStamp);
                if (!rsaService.validate2(msisdn, token, md5String, seObj)) {
                    logger.warn("[UPLOAD AVATAR V3]|AUTHEN_FAIL|" + uf.getMsisdn() + "|srvToken=" + token + "|srvMd5="
                            + md5String + "|clientToken=" + seObj.getToken() + "|clientMd5=" + seObj.getMd5());
                    return new JsonResult(-1, "upload fail").toStringNew();
                }
            }


            if (!ReengUtils.isPhoneNumberNational(msisdn)) {
                logger.warn("[UPLOAD AVATAR V3]|FAIL|" + uf.getMsisdn() + "|Msisdn is invalid");
                return new JsonResult(-1, "upload fail").toStringNew();
            }


            String userPath = "";
            String msisdn_md5 = ReengUtils.encryptMD5(msisdn);
            String msisdn_folder = msisdn_md5.substring(msisdn_md5.length() - 6);
            for (int i = 0; i < 6; i = i + 2) {
                userPath += "/" + msisdn_folder.subSequence(i, i + 2);
            }
            // buoc 3:
            Path absoluteCacheFolder = Paths.get(appConfig.getMediaRootPath() + "/" + appConfig.getUserCachedAvatarRelativePath() + "/" + userPath);
            Path absoluteAvatarFolder = Paths.get(appConfig.getMediaRootPath() + "/" + config.getUserAvatarRelativePath() + "/" + userPath);
            String cacheFilePath = absoluteCacheFolder.resolve(msisdn_md5 + ".jpg").toString();
            String avatarPath = absoluteAvatarFolder.resolve(msisdn_md5 + ".jpg").toString();
            String avatarRelativePath = Paths.get("/" + config.getUserAvatarRelativePath() + "/" + userPath).resolve(msisdn_md5 + ".jpg").toString();

            File foderFile = new File(absoluteAvatarFolder.toString());
            if (!foderFile.exists()) {
                foderFile.mkdirs();
            }

            // buoc 5
            String file1 = absoluteAvatarFolder.resolve(msisdn_md5 + ".jpg").toString();
            String file2 = absoluteAvatarFolder.resolve(msisdn_md5 + "_" + now.getTime() + ".jpg").toString();

            uploadfile.transferTo(new File(file1));
            uploadfile.transferTo(new File(file2));

            File[] files = foderFile.listFiles((dir, name) -> name.startsWith(msisdn_md5 + "_") && !name.endsWith("_" + now.getTime() + ".jpg"));

            Arrays.stream(files).forEach(f -> {
                logger.info("DEBUG OLD AVATAR {} {} => {}", now.getTime(), msisdn, f.getAbsolutePath());
                f.delete();
            });

            // buoc 6
            File cachedAvatarDir = new File(absoluteCacheFolder.toString());

            if (cachedAvatarDir.exists()) {
                try {
                    FileUtils.deleteDirectory(cachedAvatarDir);
                } catch (Exception ex) {
                    logger.info("[Exception]", ex);
                }
            } else {
                cachedAvatarDir.mkdirs();
            }
            try {

                Integer targetWidth = 160;
                Integer targetHeight = 160;

                Thumbnails.of(new File(file1)).size(targetWidth, targetHeight).outputFormat("jpg").outputQuality(0.65)
                        .toFile(avatarPath);

                logger.info("[UPLOAD AVATAR V3]CREATE CACHE|" + avatarPath);
                //
            } catch (Exception ioe) {
                logger.info("[Exception]", ioe);
            }

            UsersAvatar ua = new UsersAvatar();
            ua.setUname(msisdn);
            ua.setLavatar(now.getTime());
            ua.setMediasrv(config.getServerName());
            ua.setPath(avatarRelativePath);

            userInfoCollection.saveUsersAvatar(ua);

            // update last_avatar trong bang user vaf broadcast ban tin presence
            //userDAO.updateLavatar4User(msisdn, now.getTime());

            //changeManagerService.addChangeInfo(msisdn, ChangeManagerService.lavatar, String.valueOf(now.getTime()), String.valueOf(now.getTime()));
            userInfoService.updateAvatarInfo(msisdn, now.getTime());
            // return
            JsonObject obj = new JsonObject();
            obj.addProperty("code", 0);
            obj.addProperty("desc", "upload successful");
            obj.addProperty("lavatar", now.getTime());
            obj.addProperty("avatar", appConfig.getCdnDomainUrl() + avatarRelativePath + "?timestamp=" + now.getTime());

            logger.info("[UPLOAD AVATAR V3]|SUCCESS|" + msisdn + "|" + avatarPath);
            result = obj;
        } catch (Exception e) {
            logger.error("[UPLOAD AVATAR V3]|FAIL|" + uf.getMsisdn() + "|", e);
            result = new JsonResult(-1, "upload fail").toStringNew();
        }
        return result;
    }

    @RequestMapping(value = "/avatar/remove", method = {RequestMethod.POST,
            RequestMethod.GET}, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public JsonObject avatarRemove(//@RequestParam("msisdn") String msisdn, //
                                   @RequestParam("lavatar") Long lavatar, @RequestParam("timestamp") Long timestamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest request) {
        String LOG_PFIX = "[AVATAR|REMOVE]";
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOG_PFIX + "|msisdn=" + msisdn + "|lavatar|" + lavatar);
        JsonObject result = new JsonObject();
        JsonObject obj = new JsonObject();
        Long lastAvatarDB = 0L;
        try {
            long start = System.currentTimeMillis();
            if (StringUtils.isNotEmpty(dataEncrypt)) {
                authService.checkAuthorizationV2(LOG_PFIX, request, timestamp, dataEncrypt, msisdn, lavatar);
            }
            // userInfoCollection.removeUsersAvatar(msisdn, lavatar);

            //lastAvatarDB = procces(LOG_PFIX, lavatar, msisdn);
            obj = new JsonObject();
            obj.addProperty("code", "200");
            obj.addProperty("lavatar", lastAvatarDB);
            obj.addProperty("desc", "Successfull");
            result = obj;
            logger.info(LOG_PFIX + "|msisdn=" + msisdn + "|lavatar|" + lavatar
                    + "|ExecuteTime: " + (System.currentTimeMillis() - start) + "|result|" + result);
        } catch (ConverterNotFoundException e) {
            logger.error(LOG_PFIX + "|msisdn=" + msisdn, e);
            obj = new JsonObject();
            obj.addProperty("code", "99");
            obj.addProperty("desc", "ConverterNotFoundException");
            result = obj;
        } catch (Exception e) {
            logger.error(LOG_PFIX + "|msisdn=" + msisdn, e);
            obj = new JsonObject();
            obj.addProperty("code", "99");
            obj.addProperty("desc", "Exception:" + e.getMessage());
            result = obj;
        }
        return result;
    }



    @RequestMapping(value = "/status", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject postStatus(@RequestParam("msisdn") String msisdn, @RequestParam("status") String status,
                                 @RequestParam("tags") String tags, @RequestParam("timestamp") String timeStamp,
                                 @RequestParam(required = false, value = "security") String dataEncrypt, HttpServletRequest request) throws IOException {
        logger.info("POST STATUS " + " msisdn: " + msisdn + " status: " + status + " tags: " + tags + " - timestamp: "
                + timeStamp + " - security: " + dataEncrypt);
//        JSecurityObj seObj = rsaService.getObj(dataEncrypt);
//        if (seObj == null) {
//            logger.warn("[POST STATUS]|FAIL|" + msisdn + "|not decry with security: " + dataEncrypt);
//            return new JsonResult(-1, "post status fail").toStringNew();
//        }
//        String token = redisService.getUserToken(msisdn);
//        String md5String = ReengUtils.encryptMD5(msisdn + status + tags + token + timeStamp);
//        if (!rsaService.validate2(msisdn, token, md5String, seObj)) {
//            logger.warn("[POST STATUS]|FAIL|" + msisdn + "|MD5 string is invalid");
//            return new JsonResult(-1, "post status fail").toStringNew();
//        }
//        JsonObject object = new JsonObject();
//        object.addProperty("msisdn", msisdn);
//        object.addProperty("status", status);
//        object.addProperty("tags", tags);
//        object.addProperty("type", "status");
//        // push to queue and use spam post to create content id
//        rabbitmq.sendMessage2Queue139(config.getUploadAlbumQueue(), object.getAsString());

        JsonObject obj = new JsonObject();
        obj.addProperty("code", "200");
        obj.addProperty("desc", "post status successful");
        logger.info("[POST STATUS]|SUCCESS|" + msisdn);

        return obj;
    }

    @GetMapping("/get/avatar")
    @ResponseBody
    public ResponseEntity<?> getAvatar(@RequestParam("msisdn") String msisdn) {
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            if (msisdn.trim().startsWith("670")) {
                msisdn = msisdn.replaceAll(" ", "");
                msisdn = "+" + msisdn;
            }
            UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(msisdn);
            String avatar_url = "";
            if (avatar != null) {
                avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath();
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.addProperty("data", avatar_url);
            long proc = System.currentTimeMillis() - start;
            logger.info("getAvatar|Msisdn|" + msisdn + "|" + avatar_url + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getAvatar|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "fail");
            jsonObject.addProperty("data", "avatar_url");
        }
        return ResponseEntity.ok().body(jsonObject);
    }

    public static void main(String[] args) {
        String msisdn = "%2B25768723959";
//        String decode = DecoderUrl(msisdn);
//        System.out.println("----------|" + decode);
        // 61e4f30d9db78954b96d743d6b7342eb
        String sss = "vt13579+25768232323";
        String sss_md5 = ReengUtils.encryptMD5(sss);
        System.out.println("--------|" + sss_md5);
//        String msisdn_md5 = ReengUtils.encryptMD5(msisdn);
//        System.out.println("----------|md5|" + msisdn_md5);
//        String msisdn_folder = msisdn_md5.substring(msisdn_md5.length() - 6);
//        System.out.println("----------|msisdn folder|" + msisdn_folder);
    }
}
