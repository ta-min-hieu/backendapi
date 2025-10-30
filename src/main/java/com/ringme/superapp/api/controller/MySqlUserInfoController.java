/**
 * ann3cplus
 */
package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.ChangeManagerService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.RequestValidateService;
import com.ringme.superapp.api.utils.ReengCode;

import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.ConverterNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 
 * @author nhungnt19
 *
 */

@RequestMapping("/v2/user")
@Controller
class MySqlUserInfoController {
	private static final Logger logger = LogManager.getLogger(MySqlUserInfoController.class);
	private static final String reqParam_msisdn = "msisdn";
	private static final String reqParam_token = "token";
	private static final String reqParam_info = "info";
	// config
	private static final String reqParam_config = "config";
	private static final String j_notificationView = "notificationView";
	private static final String j_newuser_notification = "newuserNotification";
	@Autowired
	private AuthenticationService authService;

	@Autowired
	private UsersDao userDao;
//	@Autowired
//	private SmsOutDao smsOutDao;

	@Autowired
	private AppConfig config;

//	@Autowired
//	private ReengXmlRpcClient xmlRpc;

	@Autowired
	private RedisService redisService;

	@Autowired
	private ChangeManagerService changeManagerService;

	@Autowired
	private UserInfoCollection userInfo;

	@Autowired
	private RequestValidateService validateService;

	/*
	 * 2018-07-13: Deprecate old version
	 */
	@RequestMapping(value = "/setUserInfo", method = RequestMethod.POST, produces = "application/json")
	@ResponseBody
	public JsonObject setUserInfo(@RequestParam(reqParam_token) String token,
			@RequestParam(reqParam_info) String info, HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[SET_USERINFO]" + "[" + " - msisdn:  " + msisdn + " - token:  " + token + "]";
		logger.info(logInfo + info);
		try {
			return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
		} catch (Exception e) {
			logger.error("[SET_USERINFO]: - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}

	}

	/*
	 * 2018-07-13: Deprecate old version
	 */
	@RequestMapping(value = "/getUserInfo", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
	@ResponseBody
	public JsonObject getUserInfo(@RequestParam(reqParam_token) String token,
			HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[GET_USERINFO]" + "[" + " - msisdn:  " + msisdn + " - token:  " + token + "] ";
		logger.info(logInfo);
		try {
			return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
		} catch (Exception e) {
			logger.error("[GET_USERINFO] - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}
	}

	/**
	 * check co phai user khong cho cac webcontent
	 *
	 * @return
	 */
	@RequestMapping(value = "/check", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
	@ResponseBody
	public JsonObject getUserInfo(@RequestParam("sevId") String sevId,
			@RequestParam("code") String code, HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[CHECK_USERINFO] msisdn=" + msisdn;
		logger.info(logInfo);
		try {
			return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
		} catch (Exception e) {
			logger.error("[CHECK_USERINFO] msisdn=" + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}
	}

	@RequestMapping(value = "/setUserConfig", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
	@ResponseBody
	public JsonObject setUserConfig(
			@RequestParam(reqParam_token) String token, ///
			@RequestParam(reqParam_config) String config, //
			HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[SET_USERCONFIG]" + "[" + " - msisdn:  " + msisdn + " - token:  " + token + "] ";
		logger.info(logInfo + config);
		JsonObject result = new JsonObject();
		try {
			// auth //
//			authService.authenticate(msisdn, token);
			//
			// check input
			result = processUserConfig(msisdn, config);

			logger.info(logInfo + " - result = " + result);
			return result;

		} catch (ConverterNotFoundException e) {
			logger.error("[SET_USERCONFIG]:  - database error  - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();

		} catch (Exception e) {
			logger.error("[SET_USERCONFIG] - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}
	}

	@RequestMapping(value = "/setting/notification", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
	@ResponseBody
	public JsonObject controlNotification(
			@RequestParam("action") int action, // 1.
			@RequestParam("duration") int duration, // in milliseconds
			@RequestParam("timestamp") long timestamp, //
			@RequestParam(required = false, value = "security") String security, //
			HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[SETTING_NOTIFICATION]|" + msisdn + "|action=" + action + "|duration=" + duration;
		logger.info(logInfo);
		String result = "";
		try {
			// auth //
			if (StringUtils.isNotEmpty(security)) {
				authService.checkAuthorizationV2("SETTING_NOTIFICATION", request, timestamp, security, msisdn, action, duration);
			}
			if (action == 1 && duration > 0) {
				long endTime = duration + System.currentTimeMillis();

				changeManagerService.addChangeInfo(msisdn, "notification_paused", String.valueOf(endTime),
						String.valueOf(System.currentTimeMillis()));
			} else {
				changeManagerService.addChangeInfo(msisdn, "notification_paused", "0",
						String.valueOf(System.currentTimeMillis()));
			}
			return ReengCode.SUCCESSFUL.getOtpJsonObj();

		} catch (Exception e) {
			logger.error("[SETTING_NOTIFICATION]|" + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}
	}

	@RequestMapping(value = "/setting/onOffTab", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
	@ResponseBody
	public JsonObject setTtingOnOffTab(@RequestParam("data") String data,
			@RequestParam("timestamp") long timestamp, //
			@RequestParam(required = false, value = "security") String security, //
			HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[SETTING_ON_OFF_TAB]|" + msisdn + "|data=" + data;
		logger.info(logInfo);
//		String result = "";
//		long startTime = System.currentTimeMillis();
//		try {
//			// auth //
//			authService.checkAuthenV2("SETTING_ON_OFF_TAB", secApi, timestamp, security, msisdn, data);
//			Integer valuesSetting = procecsTabSetting(data);
//			changeManagerService.addChangeInfo(msisdn, "tab_setting", String.valueOf(valuesSetting),
//					String.valueOf(System.currentTimeMillis()));
//			smsOutDao.saveSetting(msisdn, valuesSetting);
//			logInfo += "|Respone|ExcuteTime=" + (System.currentTimeMillis() - startTime + " Millis");
//			logger.info(logInfo);
//			return ReengCode.SUCCESSFUL.getOtpJsonObj();
//		} catch (Exception e) {
//			logger.error("[SETTING_NOTIFICATION]|" + msisdn, e);
//			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//		}

		return ReengCode.SUCCESSFUL.getOtpJsonObj();
	}

	/**
	 * 00110010 NOTE: ...|videos|social|news|movies|dating|music
	 * videos|dating|social notab = 0 Khi có thêm tab mới --> Bổ xung vào list
	 * bên trai (Không ảnh hưởng tới giá trị các tab cũ)
	 * 
	 * @param srt
	 * @return
	 */
	private Integer procecsTabSetting(String srt) {
		List<String> list = new ArrayList<String>();
		if ("notab".equalsIgnoreCase(srt)) {
			return 0;
		}
		// list.add("notab");
		list.add("tiin");
		list.add("videos");
		list.add("social");
		list.add("news");
		list.add("movies");
		list.add("dating");
		list.add("music");
		Map<String, Object> map = new HashMap<String, Object>();
		String result = "";
		StringBuilder sb = new StringBuilder();
		String[] splip = srt.split("\\|");
		for (String temp : splip) {
			map.put(temp, 1);
		}
		for (String temp : list) {
			if (map.get(temp) != null) {
				sb.append(1);
			} else {
				sb.append(0);
			}
		}
		if (!StringUtils.isEmpty(sb.toString())) {
			return Integer.parseInt(sb.toString(), 2);
		}
		return 0;
	}

	private JsonObject processUserConfig(String msisdn, String config) {
		String result;
		JsonParser jsonParser = new JsonParser();
		JsonObject jsonObject = (JsonObject) jsonParser.parse(config);
		int notificationView = -1;
		int newuserNotification = -1;

		try {
			notificationView = getJsonProperty(jsonObject, j_notificationView);

			newuserNotification = getJsonProperty(jsonObject, j_newuser_notification);

			if (notificationView > -1) {
				changeManagerService.addChangeInfo(msisdn, "notification_view", String.valueOf(notificationView),
						String.valueOf(System.currentTimeMillis()));
			}

			if (newuserNotification > -1) {
				changeManagerService.addChangeInfo(msisdn, "newuser_notification", String.valueOf(newuserNotification),
						String.valueOf(System.currentTimeMillis()));
			}
		} catch (NullPointerException en) {
			logger.error("[PROCESS_USERCONFIG]: invalid parameter", en);
			return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
		}
		// [2018-12-11] NGOCNK: Da set o bc_update_cache
		// if (userInfo.updateUserInfo(msisdn, "", notificationView,
		// newuserNotification)) {
		// result = ReengCode.SUCCESSFUL.getOtpJsonObj();
		// } else {
		// result = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		// }
		return ReengCode.SUCCESSFUL.getOtpJsonObj();
	}

	private int getJsonProperty(JsonObject jsonObject, String name) {
		try {
			return jsonObject.get(name).getAsInt();
		} catch (Exception e) {
			return -1;
		}
	}

}
