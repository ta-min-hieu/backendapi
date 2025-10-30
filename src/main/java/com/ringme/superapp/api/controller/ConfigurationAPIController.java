package com.ringme.superapp.api.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.ConfigurationDao;
import com.ringme.superapp.api.dao.mysql.entity.CmsOfficalInfo;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.utils.ReengUtils;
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
import java.util.List;

/**
 *
 * @author nhungnt19
 *
 */
@RequestMapping("/v2/config")
@Controller
class ConfigurationAPIController {

	private static final Logger logger = LogManager.getLogger(ConfigurationAPIController.class);

	private static final String reqParam_msisdn = "msisdn";
	private static final String reqParam_token = "token";
	private static final String reqParam_client_type = "clientType";
	private static final String reqParam_language = "language";
	private static final String reqParam_country = "country";

	@Autowired
	private AuthenticationService authService;
	@Autowired
	private ConfigurationDao confLoader;
	@Autowired
	private AppConfig config;
	@Autowired
	private RedisService redisService;

	private String CACHE_KEY_LISTOFFICAL = "ls_oa:%s";
	private String CACHE_KEY_CONFIG = "OLD_CONFIGURATION:_%s_%s_%s";

	/**
	 *
	 * @param msisdn
	 * @param token
	 * @param clientType
	 * @param languageCode
	 * @param httpServletRequest
	 * @return
	 */
	@RequestMapping(value = "/getConfig", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getConfig(@RequestParam(reqParam_msisdn) String msisdn, //
			@RequestParam(reqParam_token) String token, //
			@RequestParam(reqParam_client_type) int clientType, //
			@RequestParam(value = reqParam_language, required = false, defaultValue = "vi") String languageCode, //
			@RequestParam(value = reqParam_country, required = false, defaultValue = "VN") String countryCode, //
			HttpServletRequest httpServletRequest) {
		logger.info("[GETCONFIG] msisdn:  " + msisdn + " - " + token + " - " + " clientType: " + clientType
				+ " - " + languageCode);
		String result = "";

		try {
			long start = System.currentTimeMillis();
			String supportLang = config.getSupportLanguage();
			if (!supportLang.contains(languageCode.toLowerCase())) {
				languageCode = "en";
			}
			String supportContry = config.getSupportContryCode();
			if (!supportContry.contains(countryCode.toUpperCase())) {
				countryCode = "US";
			}

			authService.authen(msisdn, token);

			Object string = getConfigCache(clientType, countryCode, languageCode);

			if (string != null) {
				result = (String) string;
			} else {
				JsonObject jobj = ReengCode.SUCCESSFUL.getJsonObj();

				jobj.add("config", confLoader.getConfigJson(clientType, countryCode, languageCode));

				result = jobj.toString();
				setConfigCache(result, clientType, countryCode, languageCode);

				logger.info("[GETCONFIG] SETCACHE clientType: " + clientType + " - " + languageCode);
			}
			logger.info("[GETCONFIG  msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
		} catch (ConverterNotFoundException e) {
			logger.error("[CONFIG]: ", e);
			return ReengCode.ERROR_INTERNAL.getJsonString();
		} catch (Exception e) {
			logger.error("[CONFIG]", e);
			return ReengCode.ERROR_INTERNAL.getJsonString();
		}

		return result;
	}

	@RequestMapping(value = "/getOfficalAcount", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getOfficalAccount(@RequestParam(reqParam_msisdn) String msisdn,
			@RequestParam(reqParam_token) String token) {
		logger.info("[getOfficalAcount] " + msisdn + " - " + token);
		String result;
		long start = System.currentTimeMillis();

		try {
			String ctCode = ReengUtils.getRegionCodeForNumber(msisdn.trim());
			if (!"VN".equalsIgnoreCase(ctCode) && !"HT".equalsIgnoreCase(ctCode)) {
				ctCode = "VTW";
			}
			logger.info("[LIST OA] " + ctCode);
			authService.authen(msisdn, token);

			Object cacheOfficalList = getCachedOfficalList(ctCode);
			if (cacheOfficalList != null) {
				result = (String) cacheOfficalList;
			} else {
				logger.info("[LIST OA] get DB");

				List<CmsOfficalInfo> listOffical = confLoader.loadOfficalInfoByCountryCode(1, ctCode);

				JsonArray arrOfficalJs = new JsonArray();
				for (CmsOfficalInfo cmsOfficalInfo : listOffical) {
					JsonObject jobj = new JsonObject();
					jobj.addProperty("serviceId", String.valueOf(cmsOfficalInfo.getServiceId()));
					jobj.addProperty("alias", String.valueOf(cmsOfficalInfo.getAlias()));
					jobj.addProperty("avatar", String.valueOf(cmsOfficalInfo.getAvatar()));

					if (!StringUtils.isEmpty(cmsOfficalInfo.getDescription())) {
						jobj.addProperty("description", cmsOfficalInfo.getDescription());
					}

					arrOfficalJs.add(jobj);
				}


				JsonObject returnObj = ReengCode.SUCCESSFUL.getOtpJsonObj();
				returnObj.add("listOffical", arrOfficalJs);
//				returnObj.add("listRoomv2", arrStarJs);
				result = returnObj.toString();

				setCachedOfficalList(result, ctCode);
			}

		} catch (ReengNotAuthorizedException re) {
			logger.error("[LIST OA]", re);
			result = re.getReengCode().getOtpJsonString();
		} catch (Exception e) {
			logger.error("[LIST OA]", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
		logger.info("[getOfficalAcount  msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));

		return result;
	}

	private Object getCachedOfficalList(String ctCode) {
		String key = String.format(CACHE_KEY_LISTOFFICAL, ctCode);
		return redisService.getRedisUICluster().opsForValue().get(key);
	}

	private void setCachedOfficalList(String strOffical, String ctCode) {
		String key = String.format(CACHE_KEY_LISTOFFICAL, ctCode);
		redisService.getRedisUICluster().opsForValue().set(key, strOffical);
	}

	// ////////
	private void setConfigCache(Object object, int clientType, String countryCode, String languageCode) {
		String key = String.format(CACHE_KEY_CONFIG, clientType, countryCode, languageCode);
		redisService.getRedisUICluster().opsForValue().set(key, (String) object);
	}

	private Object getConfigCache(int clientType, String countryCode, String languageCode) {
		String key = String.format(CACHE_KEY_CONFIG, clientType, countryCode, languageCode);
		return redisService.getRedisUICluster().opsForValue().get(key);
	}

}
