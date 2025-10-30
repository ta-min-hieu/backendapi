package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.FileUploadCollection;
import com.ringme.superapp.api.dao.mongo.MucRoomCollection;
import com.ringme.superapp.api.dao.mongo.entity.MucRoomV2;
import com.ringme.superapp.api.dao.mongo.entity.FileUpload;
import com.ringme.superapp.api.dao.mysql.FileUploadDao;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.FileUploadService;
import com.ringme.superapp.api.utils.ErrorUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping
@Log4j2
public class FileUploadController {
    @Autowired
    private FileUploadService fileUploadService;
    @Autowired
    private AppConfig appConfiguration;
    @Autowired
    private MucRoomCollection mucRoomCollection;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private FileUploadCollection fileUploadCollection;
    @Autowired
    FileUploadDao fileUploadDao;
    @Autowired
    private AuthenticationService authService;
    @PostMapping("/v1/upload/media")
    @ResponseBody
    public ResponseEntity<?> uploadFile(//@RequestParam("msisdn") String msisdn,
                                        @RequestParam("type") String type,
                                        @RequestParam("token") String token,
                                        @RequestParam("uploadFile") MultipartFile file,
                                        @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                        HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|START");
            if(!Helper.validateImageFile(file)) {
                log.error("validate file failed| msisdn: {}, type: {}", msisdn, type);
                jsonObject.addProperty("errorCode", 555);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("thumb", "");
                jsonObject.addProperty("link", "");
                return ResponseEntity.ok().body(jsonObject);
            }

            if (file.getSize() > 300 * 1000000) {
                jsonObject.addProperty("errorCode", 400);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "300mb_ex", lang));
                jsonObject.addProperty("thumb", "");
                jsonObject.addProperty("link", "");
                log.error("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|Exceed 300MB");
                return ResponseEntity.ok(jsonObject);
            }
            if (file.getSize() <= 0) {
                jsonObject.addProperty("errorCode", 401);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "0MB_SIZE", lang));
                jsonObject.addProperty("thumb", "");
                jsonObject.addProperty("link", "");
                log.error("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|Size|" + file.getSize());
                return ResponseEntity.ok(jsonObject);
            }
            FileUpload fileUpload = fileUploadService.uploadFile(msisdn, file, type, "");
            if (fileUpload != null) {
                jsonObject.addProperty("errorCode", 200);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("success.upload.media", lang));
                jsonObject.addProperty("thumb", appConfiguration.getCdnDomainUrl() + fileUpload.getThumb());
                jsonObject.addProperty("link", appConfiguration.getCdnDomainUrl() + fileUpload.getMedia_path());
                log.info("uploadFile|Msisdn|" + msisdn + "|File|" + file.getOriginalFilename() + "|Thumb|" + fileUpload.getThumb() + "|Path|" + fileUpload.getMedia_path());
                fileUploadCollection.saveFileUpload(fileUpload);
            } else {
                jsonObject.addProperty("errorCode", 999);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject.addProperty("thumb", "");
                jsonObject.addProperty("link", "");
                log.error("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|File NULL");
            }
            long proc = System.currentTimeMillis() - start;
            log.info("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + new Gson().toJson(file) + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("errorCode", 400);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("thumb", "");
            jsonObject.addProperty("link", "");
        }
        return ResponseEntity.ok().body(jsonObject);
    }

    @PostMapping("/v1/upload/media/group")
    @ResponseBody
    public ResponseEntity<?> uploadFileGroup(
            @RequestParam(value = "uuid", required = false) String uuid,
            @RequestParam(value = "sec-api", required = false) String sec_api,
            //@RequestParam("msisdn") String msisdn,
            @RequestParam("type") String type,
            @RequestParam(value = "token", required = false) String token,
            @RequestParam("uploadFile") MultipartFile file,
            @RequestParam("groupid") String group_id,
            @RequestParam("timestamp") long timestamp,
            @RequestParam(value = "security", required = false) String security,
            HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            log.info("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|START");
            if (file.getSize() > 300 * 1000000) {
                jsonObject.addProperty("errorCode", 400);
                jsonObject.addProperty("desc", "file exceed 300MB");
                jsonObject.addProperty("avatar_date", "");
                jsonObject.addProperty("link_avatar", "");
                log.error("uploadFileGroup|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|Exceed 300MB");
                return ResponseEntity.ok(jsonObject);
            }
            FileUpload fileUpload = fileUploadService.uploadGroupAvatar(msisdn, file, "group", group_id);
            if (fileUpload != null) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("desc", "success");
                jsonObject.addProperty("avatar_date", start);
                jsonObject.addProperty("link_avatar", appConfiguration.getCdnDomainUrl() + fileUpload.getMedia_path());
                //send group
                MucRoomV2 mucRoomV2 = mucRoomCollection.getRoomById(group_id);
                mucRoomV2.setAvatar_path(fileUpload.getMedia_path());
                mucRoomV2.setAvatar_created(String.valueOf(start));
                mucRoomCollection.updateAvatarGroup(mucRoomV2);
                String message = makeMessage2Queue(msisdn, mucRoomV2, start);
                log.info("uploadFileGroup|Msisdn|" + msisdn + "|Message|" + message);
                MessageProperties prop = MessagePropertiesBuilder.newInstance()
                        .setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
                rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), new Message(message.getBytes(), prop));
                fileUploadCollection.saveFileUpload(fileUpload);
//                rabbitTemplate.convertAndSend(appConfig.getBackEnd2ClientQueue(), message);
            } else {
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("desc", "error");
                jsonObject.addProperty("avatar_date", -1);
                jsonObject.addProperty("link_avatar", "");
                log.error("uploadFileGroup|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|File NULL");
            }
            long proc = System.currentTimeMillis() - start;
            log.info("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + file.getOriginalFilename() + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("uploadFile|Msisdn|" + msisdn + "|Type|" + type + "|File|" + new Gson().toJson(file) + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "error");
            jsonObject.addProperty("avatar_date", -1);
            jsonObject.addProperty("link_avatar", "");
        }
        return ResponseEntity.ok().body(jsonObject);
    }

    @GetMapping("/without-bearer/download/dev-apk")
    public void downloadDevAPK(@RequestParam(required = false, defaultValue = "MyLumitel") String app,
                               HttpServletResponse httpServletResponse) throws IOException {
        String apkPath = fileUploadDao.getApkPath(app, "dev");

        httpServletResponse.sendRedirect(appConfig.getCdnDomainUrl() + apkPath);
    }

    @GetMapping("/without-bearer/download/apk")
    public void downloadAPK(@RequestParam(required = false, defaultValue = "MyLumitel") String app,
                            HttpServletResponse httpServletResponse) throws IOException {
        String apkPath = fileUploadDao.getApkPath(app, "prod");

        httpServletResponse.sendRedirect(appConfig.getCdnDomainUrl() + apkPath);
//        httpServletResponse.sendRedirect("http://154.117.220.25" + apkPath);
    }
    public String makeMessage2Queue(String msisdn, MucRoomV2 groupInfo, long avatarCreated) {
        long milliseconds = System.currentTimeMillis();

        // Assuming GroupInfo has a method `getName()` to get the group name
        String groupName = groupInfo.getName();

        // Generate the message XML string
        String message = "<message subtype='groupAvatar' type='groupchat' from='" + msisdn + "@reeng/reeng' to='"
                + groupName + "@muc.reeng' timesend='" + milliseconds + "' "
                + "id='0500000_" + UUID.randomUUID().toString() + "'>"
                + "<avatar_created>" + avatarCreated + "</avatar_created><path>" + appConfiguration.getCdnDomainUrl() + groupInfo.getAvatar_path() + "</path></message>";

        return message;
    }
}
