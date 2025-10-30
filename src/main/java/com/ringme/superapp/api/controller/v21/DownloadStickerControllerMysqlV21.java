package com.ringme.superapp.api.controller.v21;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.DownloadSticker;
import com.ringme.superapp.api.dao.mysql.StickerDao;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.*;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

@RequestMapping("/downloadSticker")
@Controller
public class DownloadStickerControllerMysqlV21 {

	private static final Logger logger = LogManager.getLogger(DownloadStickerControllerMysqlV21.class);
//	private static String STICKERNOTIFY = "STICKERNOTIFY:";

	@Autowired
	private StickerDao stickerDao;



	@Autowired
	private RSAService rsaService;
	@Autowired
	private RedisService redisService;

	@Autowired
	private AppConfig config;

	@RequestMapping(value = "/v21", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
	@ResponseBody
	public String getFile(@ModelAttribute DownloadSticker dl, HttpServletResponse response) throws IOException {
		FileInputStream inputStream = null;
		long start = System.currentTimeMillis();
		String msisdn = dl.getMsisdn();
		int sid = dl.getStickerid();
		String timeStamp = dl.getTimestamp();
		String dataEncrypt = dl.getSecurity();

		try {

			JSecurityObj secObj = rsaService.getObj(dataEncrypt);
			if (secObj == null) {
				logger.warn("[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|not decry with security=" + dataEncrypt);
				return ReengCode.ERROR_INTERNAL.getOtpJsonString();
			}
			
			String token = redisService.getUserToken(msisdn);
			String md5String = ReengUtils.encryptMD5(msisdn + sid + token + timeStamp);
			if (!rsaService.validate2(msisdn, token, md5String, secObj)) {
				logger.warn("[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|not authen");
				return ReengCode.NOT_AUTHORIZED.getOtpJsonString();
			}

			// ///////////////
			String stickerId = String.valueOf(sid);

			String stickerRootFolder = config.getStickerRootPath();
			long start1 = System.currentTimeMillis();
			String key = "sticker:" + stickerId;
			String sticker_url = stickerDao.getStickerUrl(Integer.parseInt(stickerId));

			if (StringUtils.isEmpty(sticker_url)) {
				return new JsonResult(404, "Không tìm thấy Sticker").toString();
			}
			logger.info("[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|FilePath: " + stickerRootFolder + sticker_url);
			File file = new File(stickerRootFolder + sticker_url);

			if (!file.exists()) {
				return new JsonResult(404, "Không tìm thấy Sticker").toString();
			}
			// copy it to response's OutputStream
			response.setContentType("application/octet-stream");
			response.setContentLength((int) file.length()); // in
			// byte
			response.setHeader("Content-Disposition", "attachment; filename=\"sticker\"");
			inputStream = new FileInputStream(file);
			org.apache.commons.io.IOUtils.copy(new BufferedInputStream(inputStream), response.getOutputStream());
			response.flushBuffer();

			logger.info("[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|ExecuteTime: "
					+ (System.currentTimeMillis() - start));

		} catch (Exception e) {
			logger.error(
					"[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|stickerId=" + sid + "|Downloading has an exception",
					e);
			return new JsonResult(404, "Không tìm thấy Sticker").toString();
		} finally {
			try {
				if (inputStream != null) {
					inputStream.close();
				}
			} catch (Exception e) {
				logger.error("[STICKER_DOWNLOAD_V21]", e);
			}
		}
		return "";
	}
//
//	public void pushToQueueCard(String msisdn, String stickerId) {
//		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//		MakeJson json = new MakeJson();
//		json.addPropery("type", "stickersub");
//		json.addPropery("from", msisdn + "@reeng/reeng");
//		json.addPropery("stickerId", stickerId);
//		json.addPropery("dateTime", sdf.format(new Date()));
//
//		String msg = json.toString();
//		Message message = new Message(msg.getBytes(), new MessageProperties());
//		rabbitTemplate.send("card", message);
//		logger.info("[STICKER_DOWNLOAD_V21]|msisdn=" + msisdn + "|stickerId=" + stickerId + "|push to queue ");
//	}
//
//	private long expireNotifyStricker() {
//		Calendar cal = Calendar.getInstance();
//		Date today = cal.getTime();
//
//		cal.add(Calendar.DATE, 1);
//		cal.set(Calendar.HOUR, 0);
//		cal.set(Calendar.MINUTE, 0);
//		cal.set(Calendar.SECOND, 0);
//		Date nextDate = cal.getTime();
//		return (nextDate.getTime() - today.getTime()) / 1000;
//	}

}
