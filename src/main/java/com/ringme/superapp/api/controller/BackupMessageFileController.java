package com.ringme.superapp.api.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.BackupMessageCollection;
import com.ringme.superapp.api.dao.mongo.entity.BackupMessage;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.task.EventConfigTask;
import com.ringme.superapp.api.task.SyncTaskHelper;
import com.ringme.superapp.api.utils.JsonResult;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@RequestMapping("/backupmessage")
@Controller
public class BackupMessageFileController {

    private static final Logger logger = LogManager.getLogger(BackupMessageFileController.class);
    @Autowired
    private AppConfig config;

    @Autowired
    private RedisService redisService;

    @Autowired
    private RSAService rsaService;
    @Autowired
    AuthenticationService authService;

    @Autowired
    private BackupMessageCollection backupMessageCollection;

    public static final ThreadLocal<SimpleDateFormat> sdf = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyyMMdd"));

    /* NAP CAP DESKTOP */
    @RequestMapping(value = "/upload", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public ResponseEntity<?> upload(//@RequestParam("msisdn") String msisdn, //
                         @RequestParam("uploadfile") MultipartFile uploadfile, //
                         @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                         @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                         @RequestParam(value = "synDesktop", required = false, defaultValue = "") String synToDesktop, //
                         @RequestParam("timestamp") String timeStamp, //
                         @RequestParam(required = false, value = "security") String dataEncrypt, //
                         HttpServletRequest request) throws IOException {
        BufferedInputStream bis = null;
        BufferedOutputStream bos = null;
        FileOutputStream fileOutputStream = null;
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject obj = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            Date now = new Date();
            // buoc 1:
            logger.info("[BACKUP_MESSAGE]|UPLOAD|REQUEST|" + msisdn + "|synToDesktop|" + synToDesktop);
            JSecurityObj seObj = rsaService.getObj(dataEncrypt);
            if (seObj == null) {
                logger.warn("[BACKUP_MESSAGE]|UPLOAD|FAIL|" + msisdn + "|not decry with security: " + dataEncrypt);
                obj.addProperty("code", "201");
                obj.addProperty("desc", "upload faile");
                return ResponseEntity.ok(obj);
            }

            if (!ReengUtils.isPhoneNumberNational(msisdn) || uploadfile == null) {
                logger.warn("[BACKUP_MESSAGE]|UPLOAD|FAIL|" + msisdn + "|Msisdn is invalid");
                obj.addProperty("code", "201");
                obj.addProperty("desc", "upload faile");
                return ResponseEntity.ok(obj);
            }
            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + clientType + revision + synToDesktop + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, seObj)) {
                logger.warn("[BACKUP_MESSAGE]|UPLOAD|AUTHEN_FAIL|" + msisdn + "|srvToken=" + token + "|srvMd5=" + md5String
                        + "|clientToken=" + seObj.getToken() + "|clientMd5=" + seObj.getMd5());
                return ResponseEntity.ok(ReengCode.NOT_AUTHORIZED.getOtpJsonObj());
            }

            //msisdn = ReengUtils.convertNumberold2new(msisdn);
//			String key = String.format(KEY_SCACHE, msisdn);

            if (uploadfile.getSize() > Long.parseLong(config.getMaxSizeFile()) * 1024 * 1024) {
                logger.info("[BACKUP_MESSAGE]|UPLOAD|FAIL|" + msisdn + "|" + uploadfile.getOriginalFilename() + " too large");
                obj.addProperty("code", "202");
                obj.addProperty("desc", "File upload too large");
                return ResponseEntity.ok(obj);
            }
            // buoc 3:

            // buoc 4:
            String folder = "";
            folder = sdf.get().format(now) + "/" + msisdn.substring(0, 4);

            String msisdnMakeforder = msisdn.substring(4, msisdn.length());

            for (int i = 0; i < msisdnMakeforder.length(); i++) {
                folder += "/" + msisdnMakeforder.charAt(i);
            }

            Path absoluteFileFolder = Paths.get(config.getMediaRootPath() + "/" + config.getMessageBackupRelativePath() + "/" + folder);
            Path relativeFileFolder = Paths.get(config.getMediaRootPath() + "/" + config.getMessageBackupRelativePath() + "/" + folder);

            File foderFile = new File(absoluteFileFolder.toString());
            if (!foderFile.exists()) {
                foderFile.mkdirs();
            }
            Calendar cal = Calendar.getInstance();
            String fileName = String.valueOf(cal.getTimeInMillis());
            // buoc 5
            String file1 = absoluteFileFolder.resolve(fileName).toString();

            bis = new BufferedInputStream(uploadfile.getInputStream());
            bos = new BufferedOutputStream(new FileOutputStream(file1));

            // media 3
            byte[] bytesIn = new byte[4096];
            int read = 0;
            while ((read = bis.read(bytesIn)) != -1) {
                bos.write(bytesIn, 0, read);
                //
            }
            // save mongo: backup_message
            BackupMessage bc = new BackupMessage();
            bc.setUsername(msisdn);
            bc.setMediasrv(config.getServerName());
            bc.setCapacity(uploadfile.getSize());
			bc.setPath(file1.substring("/media".length()));
//            bc.setPath(relativeFileFolder.resolve(fileName).toString());
            bc.setCreate_date(cal.getTime());
            bc.setStatus(1);
            backupMessageCollection.saveBackupMessage(bc);
            // return
            obj.addProperty("code", "200");
            obj.addProperty("desc", "upload successful");

            /* SEND NOTIFY TO OTHER PLATFORM UPDATE CONTACTS */
            //sendEventConfig(msisdn, clientType, synToDesktop);

//			redisService.getRedisUICluster().delete(key);
            logger.info("[BACKUP_MESSAGE]|UPLOAD|SUCCESS|" + msisdn + "|" + file1 + "|ExecuteTime: "
                    + (System.currentTimeMillis() - start));

        } catch (Exception e) {
            logger.error("[BACKUP_MESSAGE]|UPLOAD|FAIL|" + msisdn + "|", e);
            obj.addProperty("code", "201");
            obj.addProperty("desc", "upload faile");
        } finally {

            if (bos != null) {
                bos.close();
            }
            if (bis != null) {
                bis.close();
            }
            if (fileOutputStream != null) {
                fileOutputStream.close();
            }

        }
        return ResponseEntity.ok(obj);
    }

    private JsonObject getLstMsg(String msisdn) {
        JsonObject obj = new JsonObject();
        JsonObject rsJson = new JsonObject();
        try {
//			String key = String.format(KEY_SCACHE, msisdn);
//			String values = (String) redisService.getRedisUICluster().opsForValue().get(key);
//			if (StringUtils.isEmpty(values)) {
            List<BackupMessage> lstResult = backupMessageCollection.getListBackupMessage(msisdn);
            JsonArray stArrayTask = new JsonArray();
            if (!CollectionUtils.isEmpty(lstResult)) {
                for (BackupMessage msg : lstResult) {
                    JsonObject js = new JsonObject();
                    js.addProperty("id", msg.getId());
                    js.addProperty("username", msg.getUsername());
                    js.addProperty("capacity", msg.getCapacity());
                    js.addProperty("path", config.getCdnDomainUrl() + msg.getMediasrv() + msg.getPath());
                    js.addProperty("created_date", msg.getCreate_date().getTime());
                    stArrayTask.add(js);
                }
            }
            obj.addProperty("code", "200");
            obj.addProperty("desc", "Successful");
            obj.add("lstFile", stArrayTask);
//				redisService.getRedisUICluster().opsForValue().set(key, result, 7, TimeUnit.DAYS);
            return obj;
//			} else {
//				result = values;
//			}
        } catch (Exception e) {
            logger.error("getLstMsg ex:", e);
            obj = new JsonObject();
            obj.addProperty("code", "99");
            obj.addProperty("desc", "Exception:");
        }
        return obj;
    }

    @RequestMapping(value = "/list", method = RequestMethod.GET, produces = "application/json")
    @ResponseBody
    public ResponseEntity<?> list(@RequestParam("timestamp") String timeStamp,
                                  @RequestParam(required = false, value = "security") String dataEncrypt,
                                  HttpServletRequest request) throws IOException {

        JsonObject result = null;
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject obj = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            Date now = new Date();
            // buoc 1:
            logger.info("[BACKUP_MESSAGE][LIST]|REQUEST|" + msisdn);
            JSecurityObj seObj = rsaService.getObj(dataEncrypt);
            if (seObj == null) {
                logger.warn(
                        "[BACKUP_MESSAGE][LIST]|FAIL|" + msisdn + "|not decry with 			 security: " + dataEncrypt);
                return ResponseEntity.ok(new JsonResult(-1, "upload fail"));
            }

            if (!ReengUtils.isPhoneNumberNational(msisdn)) {
                logger.warn("[BACKUP_MESSAGE]|FAIL|" + msisdn + "|Msisdn is 			 invalid");
                return ResponseEntity.ok(new JsonResult(-1, "upload fail"));
            }
            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, seObj)) {
                logger.warn("[BACKUP_MESSAGE]|AUTHEN_FAIL|" + msisdn + "|srvToken=" + token + "|srvMd5=" + md5String
                        + "|clientToken=" + seObj.getToken() + "|clientMd5=" + seObj.getMd5());
                return ResponseEntity.ok(ReengCode.NOT_AUTHORIZED.getOtpJsonObj());
            }
            //msisdn = ReengUtils.convertNumberold2new(msisdn);
            result = getLstMsg(msisdn);
            logger.info("[BACKUP_MESSAGE][LIST]|RESPONE|" + msisdn + "|result=" + result + "|ExecuteTime: "
                    + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            logger.error("[BACKUP_MESSAGE]|FAIL|" + msisdn + "|", e);
            obj.addProperty("code", "99");
            obj.addProperty("desc", "GET LIST FAILE");
        }
        return ResponseEntity.ok(result);
    }

    @RequestMapping(value = "/delete", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject deleteFileBackupMessag(@RequestParam("id") String id,
                                             @RequestParam("timestamp") String timeStamp,
                                             @RequestParam(required = false, value = "security") String dataEncrypt,
                                             HttpServletRequest request) throws IOException {

        String result = null;
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject obj = new JsonObject();
        long start = System.currentTimeMillis();
//		String key = String.format(KEY_SCACHE, msisdn);
        try {
            logger.info("[BACKUP_MESSAGE][DELETE]|REQUEST|" + msisdn + "|id=" + id);
            JSecurityObj seObj = rsaService.getObj(dataEncrypt);
            if (seObj == null) {
                logger.warn("[BACKUP_MESSAGE][DELETE]|FAIL|" + msisdn + "|not decry with 			 security: "
                        + dataEncrypt);
                return new JsonResult(-1, "upload fail").toStringNew();
            }
            if (!ReengUtils.isPhoneNumberNational(msisdn)) {
                logger.warn("[BACKUP_MESSAGE][DELETE]|FAIL|" + msisdn + "|Msisdn is 			 invalid");
                return new JsonResult(-1, "upload fail").toStringNew();
            }
            String token = redisService.getUserToken(msisdn);
            String md5String = ReengUtils.encryptMD5(msisdn + id + token + timeStamp);
            if (!rsaService.validate2(msisdn, token, md5String, seObj)) {
                logger.warn("[BACKUP_MESSAGE]|AUTHEN_FAIL|" + msisdn + "|srvToken=" + token + "|srvMd5=" + md5String
                        + "|clientToken=" + seObj.getToken() + "|clientMd5=" + seObj.getMd5());
                return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
            }
            //msisdn = ReengUtils.convertNumberold2new(msisdn);
            backupMessageCollection.deleteFileBackupMessage(id);
//			redisService.getRedisUICluster().delete(key);
            obj.addProperty("code", "200");
            obj.addProperty("desc", "Succsefull");
            logger.info("[BACKUP_MESSAGE][DELETE]|RESPONE|" + msisdn + "|ExecuteTime: "
                    + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            logger.error("[BACKUP_MESSAGE]DELETE|FAIL|" + msisdn + "|", e);
            obj.addProperty("code", "99");
            obj.addProperty("desc", "GET LIST FAILE");
        }
        return obj;
    }

//    private void sendEventConfig(String msisdn, String clientType, String synToDesktop) {
//        boolean needToSendEventDesktop = (!ReengUtils.isPlatformDesktop(clientType) && "1".equals(synToDesktop));
//        if (!needToSendEventDesktop) {
//            return;
//        }
//        EventConfigTask task = new EventConfigTask(context, msisdn, clientType, "RESTORE_MSG");
//        SyncTaskHelper.getInstance().executeTask(task);
//
//    }
//	@RequestMapping(value = "/fix", method = RequestMethod.GET, produces = "application/json")
//	@ResponseBody
//	private void fix() {
//
//		String folderSaver = config.getBackupMsgFolderPath();
//
//		int page = 1;
//		List<BackupMessage> ls;
//		do {
//			ls = backupMessageCollection.test(page);
//
//			for(BackupMessage m : ls) {
//				if("timor159".equalsIgnoreCase(m.getMediasrv())) {
//					String path = "/u01" + m.getPath();
//
//					File f = new File(path);
//
//					if(!f.exists()) {
//						logger.info("DELETE ==> " + path );
//						backupMessageCollection.deleteFileBackupMessage(m.getId());
//					}
//				}
//			}
//
//			page = page + 1;
//
//		} while (ls.size() > 0);
//	}

}
