package com.ringme.superapp.api.controller.v21;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.ConfigurationDao;
import com.ringme.superapp.api.dao.mysql.entity.CmsBanner;
import com.ringme.superapp.api.dao.mysql.entity.CmsOfficalInfo;
import com.ringme.superapp.api.dao.mysql.entity.IntroFuncPopup;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.dto.JsonBanner;
import com.ringme.superapp.api.dto.JsonSms;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.InMemoryCacheService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;

import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;

import com.ringme.superapp.api.utils.XXTea;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.ConverterNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * thaydoi: them language_code: trong param; de tra ve dung config
 *
 * @author huybq7
 *
 */
@RequestMapping("/config")
@Controller
class ConfigurationAPIController21 {

	private static final Logger logger = LogManager.getLogger(ConfigurationAPIController21.class);
	private static final String reqParam_msisdn = "msisdn";
	private static final String reqParam_client_type = "clientType";
	private static final String reqParam_language = "language";
	private static final String reqParam_country = "country";
	private static final String reqParam_req_time = "reqTime";
	private static final String reqParam_data_encrypt = "dataEncrypt";
	private static Logger logHeader = LogManager.getLogger("headerlog");

	@Autowired
	private AuthenticationService authService;

	@Autowired
	private ConfigurationDao confLoader;
	@Autowired
	private AppConfig appConfig;
	@Autowired
	private RedisService redisService;
	@Autowired
	private RSAService rsaService;
	@Autowired
	private RabbitTemplate rabbitTemplate;
	//
	private String CACHE_KEY_LISTOFFICAL = "ls_oa_v2::%s";
	// GLOBAL_CONFIGURATION:_<clientTyp>_<countryCode>_<languageCode>
	// that
	private String CACHE_KEY_CONFIG = "GLOBAL_CONFIGURATION:_%s_%s_%s";


	//
	@RequestMapping(value = "/getConfig/v2.1", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getConfigV21(@RequestParam(reqParam_msisdn) String msisdn,
			@RequestParam(reqParam_client_type) int clientType, @RequestParam(reqParam_req_time) String reqTime,
			@RequestParam(reqParam_data_encrypt) String dataEncrypt,
			@RequestParam(reqParam_language) String languageCode, @RequestParam(reqParam_country) String countryCode,
			HttpServletRequest httpServletRequest) {

		logger.info("[GETCONFIG 2.1] msisdn=" + msisdn + "|clientType=" + clientType + "|language=" + languageCode
				+ "|country=" + countryCode + "|reqTime=" + reqTime + "|dataEncrypt=" + dataEncrypt);

		String result = "";
		try {

			String ipAddress = null;
			if ((ipAddress = httpServletRequest.getHeader("x-forwarded-for")) != null
					|| (ipAddress = httpServletRequest.getHeader("x-real-ip")) != null
					|| (ipAddress = httpServletRequest.getRemoteAddr()) != null) {
				logger.info("[request]username= |Request|" + ipAddress);
			}

			logger.info(printHeaders(httpServletRequest));

			long start = System.currentTimeMillis();
			String md5Key = msisdn + "%1$s" + clientType + languageCode + countryCode + reqTime;
			JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, md5Key);

			authService.authen(msisdn, jsonSms.getToken());
			// /

			String supportLang = appConfig.getSupportLanguage();
			if (!supportLang.contains(languageCode.toLowerCase())) {
				languageCode = "en";
			}
			String supportContry = appConfig.getSupportContryCode();
			if (!supportContry.contains(countryCode.toUpperCase())) {
				countryCode = "US";
			}

			Object string = getRedisCached(clientType, countryCode, languageCode);
			if (string != null) {
				result = (String) string;
			} else {
				JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
				jobj.add("config", confLoader.getConfigJson(clientType, countryCode, languageCode));
				result = jobj.toString();
				setRedisCached(result, clientType, countryCode, languageCode);
				logger.info("[GETCONFIG 2.1] SETCACHE msisdn=" + msisdn);
			}
			pushToUserFollowOffical(msisdn);
			logger.info("[GETCONFIG 2.1] SETCACHE msisdn=" + msisdn + "|result|" + result);
			logger.info(
					"[GETCONFIG 2.1] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
		} catch (ReengNotAuthorizedException re) {
			result = re.getReengCode().getOtpJsonString();
			logger.info("[Exception]", re);
		} catch (ConverterNotFoundException e) {
			logger.error("[CONFIG]: ", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
			logger.info("[Exception]", e);
		} catch (Exception e) {
			logger.error("[CONFIG]", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
			logger.info("[Exception]", e);
		}

		return result;
	}

	private String printHeaders(HttpServletRequest request) {
		Enumeration headerNames = request.getHeaderNames();
		StringBuilder ressult = new StringBuilder();
		while (headerNames.hasMoreElements()) {
			String headerName = (String) headerNames.nextElement();
			ressult.append(("[REQUEST HEADER]" + headerName + ", value: " + request.getHeader(headerName)) + "\n");
		}
		return ressult.toString();
	}

	@RequestMapping(value = "/getBanner", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getBanner(@RequestParam("msisdn") String msisdn, //
			@RequestParam(reqParam_req_time) String reqTime, //
			@RequestParam(reqParam_data_encrypt) String dataEncrypt, HttpServletRequest httpServletRequest) {

		logger.info("[GETBANNER] msisdn=" + msisdn + " reqTime=" + reqTime + " dataEncrypt=" + dataEncrypt);

		String result = "";
		try {
			long start = System.currentTimeMillis();
			String md5Key = msisdn + "%1$s" + reqTime;
			JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, md5Key);

			authService.authen(msisdn, jsonSms.getToken());
			// /
			// String keyWL = "inbox:banner:whitelist";
			// String contentWL = (String)
			// redisService.getRedis15().opsForValue().get(keyWL);
			// if (StringUtils.isEmpty(contentWL)) {
			// contentWL = "|01674438789|";
			// redisService.getRedis15().opsForValue().set(keyWL, contentWL);
			// }
			// String cacheKey = String.format(KEY_BANNER, msisdn);
			// String contentWL = getMemcached(cacheKey);
			// logger.info("[GETBANNER cacheKey=" + cacheKey +
			// "|contentWL=" + contentWL + "]");
			// if (StringUtils.isNotEmpty(contentWL) &&
			// contentWL.equals(msisdn)) {
			// String key = "inbox:banner";
			// String content = (String)
			// redisService.getRedis67_6379db15().opsForValue().get(key);
			// logger.info("[GETBANNER] msisdn=" + msisdn + " content=" +
			// content);
			// if (StringUtils.isEmpty(content)) {
			// Gson gson = new Gson();
			// JsonBanner jsonBanner = new JsonBanner(ReengCode.SUCCESSFUL);
			// jsonBanner.setListBanner(confLoader.loadBannger());
			// result = gson.toJson(jsonBanner);
			// redisService.getRedis67_6379db15().opsForValue().set(key,
			// result);
			// } else {
			// result = content;
			// }
			// } else {
			Gson gson = new Gson();
			JsonBanner jsonBanner = new JsonBanner(ReengCode.SUCCESSFUL);
			jsonBanner.setListBanner(new ArrayList<CmsBanner>());
			result = gson.toJson(jsonBanner);
			// }
			logger.info("[GETBANNER] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
		} catch (ReengNotAuthorizedException re) {
			result = re.getReengCode().getOtpJsonString();
			logger.info("[Exception]", re);
		} catch (ConverterNotFoundException e) {
			logger.error("[GETBANNER]: ", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
			logger.info("[Exception]", e);
		} catch (Exception e) {
			logger.error("[GETBANNER]", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}

		return result;
	}

	@RequestMapping(value = "/getBanner/v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getBannerV2(@RequestParam("msisdn") String msisdn, //
			@RequestParam(reqParam_req_time) String reqTime, //
			@RequestParam(reqParam_data_encrypt) String dataEncrypt, HttpServletRequest httpServletRequest) {
		logger.info("[GETBANNER V2] msisdn=" + msisdn + " reqTime=" + reqTime + " dataEncrypt=" + dataEncrypt);
		return ReengCode.SUCCESSFUL.getOtpJsonString();
		// String result = "";
		// try {

		// String md5Key = msisdn + "%1$s" + reqTime;
		// JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, md5Key);
		//
		// authService.authen(msisdn, jsonSms.getToken());
		//
		// String cacheKey = String.format(KEY_BANNER, msisdn);
		// String contentWL = getMemcached(cacheKey);
		// logger.info("[GETBANNER V2 cacheKey=" + cacheKey +
		// "|contentWL=" + contentWL + "]");
		// if (StringUtils.isNotEmpty(contentWL) && contentWL.equals(msisdn)) {
		// String key = "inbox:banner:v2";
		// String content = (String)
		// redisService.getRedis15().opsForValue().get(key);
		// logger.info("[GETBANNER V2] msisdn=" + msisdn + " content=" +
		// content);
		// if (StringUtils.isEmpty(content)) {
		// Gson gson = new Gson();
		// JsonBanner jsonBanner = new JsonBanner(ReengCode.SUCCESSFUL);
		// jsonBanner.setListBanner(confLoader.loadBanngerV2());
		// result = gson.toJson(jsonBanner);
		// redisService.getRedis15().opsForValue().set(key, result);
		// } else {
		// result = content;
		// }
		// result = proccesBanner(result, msisdn);
		// } else {
		// Gson gson = new Gson();
		// JsonBanner jsonBanner = new JsonBanner(ReengCode.SUCCESSFUL);
		// jsonBanner.setListBanner(new ArrayList<CmsBanner>());
		// result = gson.toJson(jsonBanner);
		// }
		// } catch (ReengNotAuthorizedException re) {
		// result = re.getReengCode().getOtpJsonString();
		// } catch (ConverterNotFoundException e) {
		// logger.error("[GETBANNER V2]: ", e);
		// result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		// } catch (Exception e) {
		// logger.error("[GETBANNER V2]", e);
		// result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		// }
		// logger.info("[GETBANNER V2] msisdn=" + msisdn + " result=" +
		// result);
		// return result;
	}

	// ////////////////////////
	@RequestMapping(value = "/getConfig/v2.2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getConfigV22(@RequestParam("msisdn") String msisdn, @RequestParam("clientType") int clientType,
			@RequestParam(value = "language", required = false, defaultValue = "rn") String languageCode, @RequestParam("country") String countryCode,
			@RequestParam("timestamp") long timestamp, @RequestParam(required = false, value = "security") String dataEncrypt,
			HttpServletRequest httpServletRequest) {

		String info = "msisdn=" + msisdn + "|clientType=" + clientType + "|language=" + languageCode + "|country="
				+ countryCode + "|reqTime=" + timestamp + "|dataEncrypt=" + dataEncrypt;
		long start = System.currentTimeMillis();
		String result = "";
		String imsi = null;
		String macaddress = null;
		try {
			StringBuilder sbHeader = new StringBuilder();
			sbHeader.append(ReengUtils.getFormatYyyyMMddHHmmss.get().format(new Date())).append("|");
			imsi = httpServletRequest.getHeader("imsi");
			macaddress = httpServletRequest.getHeader("macaddress");
			sbHeader.append(msisdn).append("|").append(imsi).append("|").append(macaddress).append("|")
					.append(clientType);

			logger.info("[GETCONFIG 2.2]|Request|msisdn=" + msisdn + "|clientType=" + clientType + "|language="
					+ languageCode + "|countryCode=" + countryCode + "|imsi=" + imsi + "|macaddress=" + macaddress);

			JSecurityObj secObj = rsaService.getObj(dataEncrypt);
			if (secObj == null) {
				logger.warn("[GETCONFIG 2.2] - msisdn: " + msisdn + " not decry with security: " + info);
				return ReengCode.ERROR_INTERNAL.getOtpJsonString();
			}

			String token = redisService.getUserToken(msisdn);
			String md5String = ReengUtils
					.encryptMD5(msisdn + clientType + languageCode + countryCode + token + timestamp);
			if (!rsaService.validate2(msisdn, token, md5String, secObj)) {
				logger.warn("[GETCONFIG 2.2] - msisdn: " + msisdn + " xac thuc khong thanh cong: " + info);
				return ReengCode.NOT_AUTHORIZED.getOtpJsonString();
			}
			if (!StringUtils.isEmpty(imsi)) {
				logHeader.fatal(sbHeader.toString());
			}

//			String ip = findIPClientReq(msisdn, httpServletRequest);
//			pushIPInfoToQueue(msisdn, ip);

			String key = String.format(CACHE_KEY_CONFIG, clientType, countryCode, languageCode);

			String tokenClient = secObj.getToken();

			String supportLang = appConfig.getSupportLanguage();
			if (!supportLang.contains(languageCode.toLowerCase())) {
				languageCode = "en";
			}
			String supportContry = appConfig.getSupportContryCode();
			if (!supportContry.contains(countryCode.toUpperCase())) {
				countryCode = "US";
			}

			result = InMemoryCacheService.getInstance().getGlobalConfiguration(key);

			if (result == null) {
				logger.info("[GETCONFIG 2.2]|msisdn=" + msisdn + "|" + key + "| Khong trong InMemoryCache");
				Object string = getRedisCached(clientType, countryCode, languageCode);
				if (string != null) {
					result = (String) string;
				} else {
					JsonObject jobj = ReengCode.SUCCESSFUL.getOtpJsonObj();
					jobj.add("config", confLoader.getConfigJson(clientType, countryCode, languageCode));
					result = jobj.toString();
					setRedisCached(result, clientType, countryCode, languageCode);

				}
				InMemoryCacheService.getInstance().putGlobalConfiguration(key, result);
			}

			String dataEnc = XXTea.encryptToBase64String(result, tokenClient);
			JsonObject obj = new JsonObject();
			obj.addProperty("code", "200");
			obj.addProperty("uuid", ReengUtils.makeUuid(msisdn));
			obj.addProperty("data", dataEnc);
			pushToUserFollowOffical(msisdn);
			result = obj.toString();
			logger.info("[GETCONFIG 2.2]|OK|msisdn=" + msisdn + "|" + key + "|ExecuteTime: "
					+ (System.currentTimeMillis() - start));
		} catch (ConverterNotFoundException e) {
			logger.error("[CONFIG]: ", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		} catch (Exception e) {
			logger.error("[CONFIG]", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}

		return result;
	}

	/**
	 * ATTT 04-12-2015
	 *
	 * @param msisdn
	 * @param
	 * @return
	 */
	@RequestMapping(value = "/getOfficalAcount/v2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String getOfficalAccount(@RequestParam("msisdn") String msisdn, //
			@RequestParam("timestamp") String timeStamp, //
			@RequestParam(required = false, value = "security") String dataEncrypt) {
		logger.info("[OFFICAL ACCOUNT GET V2] " + msisdn + " - " + timeStamp);
		String result = "";
		long start = System.currentTimeMillis();

		try {
			String ctCode = ReengUtils.getRegionCodeForNumber(msisdn.trim());

			if (ctCode.isEmpty()) {
				ctCode = "VTW";
			}
			logger.info("[OFFICAL ACCOUNT GET V2] msisdn=" + msisdn + "|ctCode=" + ctCode);

			JSecurityObj secObj = rsaService.getObj(dataEncrypt);
			if (secObj == null) {
				logger.warn(
						"[OFFICAL ACCOUNT GET V2] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
				return ReengCode.ERROR_INTERNAL.getOtpJsonString();
			}

			String tokenClient = secObj.getToken();
			// ///

			Object cacheOfficalList = getCachedOfficalList(ctCode);

			if (cacheOfficalList != null) {
				result = (String) cacheOfficalList;
			} else {
				logger.info("[OFFICAL ACCOUNT GET V2] get DB");

				List<CmsOfficalInfo> listOffical = confLoader.loadOfficalInfoByCountryCode(1, ctCode);

				JsonArray arrOfficalJs = new JsonArray();
				for (CmsOfficalInfo cmsOfficalInfo : listOffical) {
					JsonObject jobj = new JsonObject();
					jobj.addProperty("serviceId", String.valueOf(cmsOfficalInfo.getServiceId()));
					jobj.addProperty("alias", String.valueOf(cmsOfficalInfo.getAlias()));
					jobj.addProperty("avatar", String.valueOf(cmsOfficalInfo.getAvatar()));
					jobj.addProperty("offical_type", cmsOfficalInfo.getOfficalType());
					if (!StringUtils.isEmpty(cmsOfficalInfo.getDescription())) {
						jobj.addProperty("description", cmsOfficalInfo.getDescription());
					}

					arrOfficalJs.add(jobj);
				}

//				List<CmsStarInfo> listStar = confLoader.loadStarInfo(1, ctCode);
//
//				JsonArray arrStarJs = new JsonArray();
//				for (CmsStarInfo cmsStarInfo : listStar) {
//					JsonObject jobj = new JsonObject();
//					jobj.addProperty("serviceId", String.valueOf(cmsStarInfo.getServiceId()));
//					jobj.addProperty("alias", String.valueOf(cmsStarInfo.getAlias()));
//					jobj.addProperty("avatar", String.valueOf(cmsStarInfo.getAvatar()));
//					jobj.addProperty("description", String.valueOf(cmsStarInfo.getDescription()));
//
//					arrStarJs.add(jobj);
//				}

				JsonObject returnObj = ReengCode.SUCCESSFUL.getOtpJsonObj();
				returnObj.add("listOffical", arrOfficalJs);
//				returnObj.add("listRoomv2", arrStarJs);
				result = returnObj.toString();

				setCachedOfficalList(result, ctCode);
			}

			String dataEnc = XXTea.encryptToBase64String(result, tokenClient);
			JsonObject obj = new JsonObject();
			obj.addProperty("code", "200");
			obj.addProperty("data", dataEnc);
			result = obj.toString();
			// logger.info("[OFFICAL ACCOUNT GET V2] " + ctCode + "||result|" +
			// result);
		} catch (Exception e) {
			logger.error("[OFFICAL ACCOUNT GET V2]", e);
			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}

		logger.info(
				"[OFFICAL ACCOUNT GET V2] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));

		return result;
	}

//	@RequestMapping(value = "/searchOfficalAcc/v1", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
//	@ResponseBody
//	public String searchOfficalAcc(@RequestParam("msisdn") String msisdn, //
//			@RequestParam("content") String content, @RequestParam("timestamp") String timeStamp, //
//			@RequestParam(required = false, value = "security") String dataEncrypt) {
//		logger.info("[OFFICAL_ACCOUNT_SEARCH_V1] " + msisdn + " - " + timeStamp + "|content=" + content);
//		String result = "";
//		long start = System.currentTimeMillis();
//
//		try {
//			String ctCode = ReengUtils.getRegionCodeForNumber(msisdn.trim());
//
//			if (ctCode.isEmpty() || (!"VN".equalsIgnoreCase(ctCode) && !"HT".equalsIgnoreCase(ctCode))) {
//				ctCode = "VTW";
//			}
//			logger.info("[OFFICAL_ACCOUNT_SEARCH_V1] " + ctCode);
//			Gson gson = new Gson();
//			JSecurityObj secObj = rsaService.getObj(dataEncrypt);
//			if (secObj == null) {
//				logger.warn(
//						"[OFFICAL_ACCOUNT_SEARCH_V1] - msisdn: " + msisdn + " not decry with security: " + dataEncrypt);
//				return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//			}
//
//			String token = redisService.getUserToken(msisdn);
//			String md5String = ReengUtils.encryptMD5(msisdn + content + token + timeStamp);
//			if (!rsaService.validate2(msisdn, token, md5String, secObj)) {
//				return ReengCode.NOT_AUTHORIZED.getOtpJsonString();
//			}
//
//			String tokenClient = secObj.getToken();
//			// ///
//
//			String url = configuration.getUrlSearchSolrOfficalAcc();
//			NameValuePair[] values = new NameValuePair[] { new NameValuePair("q", content),
//					new NameValuePair("wt", "json") };
//			String data = TogetherUtils.feedContentFromURL2(url, values);
//			OfficalAccSearchEntity api = (OfficalAccSearchEntity) gson.fromJson(data, OfficalAccSearchEntity.class);
//			JsonObject returnObj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//			JsonArray arrOfficalJs = new JsonArray();
//			if (api != null) {
//				List<OfficalAccountDocument> searchEntities = api.getResponse().getDocs();
//				if (searchEntities != null) {
//					for (OfficalAccountDocument documentSearchEntity : searchEntities) {
//						JsonObject jobj = new JsonObject();
//						jobj.addProperty("serviceId", String.valueOf(documentSearchEntity.getServiceId_s()));
//						jobj.addProperty("alias", String.valueOf(documentSearchEntity.getAlias_s()));
//						jobj.addProperty("avatar", String.valueOf(documentSearchEntity.getAvatar_s()));
//						jobj.addProperty("offical_type", documentSearchEntity.getOfficalType_i());
//						if (!StringUtils.isEmpty(documentSearchEntity.getDescription_s())) {
//							jobj.addProperty("description", documentSearchEntity.getDescription_s());
//						}
//						arrOfficalJs.add(jobj);
//					}
//
//				}
//			}
//
//			returnObj.add("listOffical", arrOfficalJs);
//
//			String _resultList = returnObj.toString();
//			String dataEnc = XXTea.encryptToBase64String(_resultList, tokenClient);
//			JsonObject obj = new JsonObject();
//			obj.addProperty("code", "200");
//			obj.addProperty("data", dataEnc);
//			result = obj.toString();
//		} catch (Exception e) {
//			logger.error("[OFFICAL_ACCOUNT_SEARCH_V1]", e);
//			result = ReengCode.ERROR_INTERNAL.getOtpJsonString();
//		}
//		logger.info("[OFFICAL_ACCOUNT_SEARCH_V1] msisdn=" + msisdn + " result=" + result);
//		// log perform
//		long end = System.currentTimeMillis() - start;
//		logger.info("[OFFICAL_ACCOUNT_SEARCH_V1] msisdn=" + msisdn + " time=" + end);
//
//		return result;
//	}

	private Object getCachedOfficalList(String ctCode) {
		String key = String.format(CACHE_KEY_LISTOFFICAL, ctCode);
		return redisService.getRedisUICluster().opsForValue().get(key);
	}

	private void setCachedOfficalList(String strOffical, String ctCode) {
		String key = String.format(CACHE_KEY_LISTOFFICAL, ctCode);
		redisService.getRedisUICluster().opsForValue().set(key, strOffical);
	}

	private void setRedisCached(Object object, int clientType, String countryCode, String language) {
		String key = String.format(CACHE_KEY_CONFIG, clientType, countryCode, language);
		redisService.getRedisUICluster().opsForValue().set(key, (String) object);
	}

	private Object getRedisCached(int clientType, String countryCode, String language) {
		String key = String.format(CACHE_KEY_CONFIG, clientType, countryCode, language);
		return redisService.getRedisUICluster().opsForValue().get(key);
	}

	/*
	 * lay thong tin popup gioi thieu tinh nang
	 */
	@RequestMapping(value = "/getPopup", method = { RequestMethod.GET }, produces = "application/json;charset=utf-8")
	public @ResponseBody String getPopup(@RequestParam("msisdn") String msisdn,
			//
			@RequestParam("ref") Integer ref, //
			@RequestParam(value = "appId", required = false, defaultValue = "kakoak") String appId, // mocha|mytelplus
			//
			@RequestParam("clientType") String clientType, //
			@RequestParam("revision") String revision, //
			@RequestParam("timestamp") long timestamp, //
			@RequestParam(required = false, value = "security") String security, //
			@RequestParam(value = "languageCode", required = false, defaultValue = "rn") String languageCode, //
			@RequestParam(value = "countryCode", required = false, defaultValue = "VN") String countryCode, //
			HttpServletRequest request) {
		String logPrefix = "GET_POPUP" + "|msisdn=" + msisdn + "|appId=" + appId + "|lang=" + languageCode + "|ref="
				+ ref;
		logger.info(logPrefix + "|timestamp=" + timestamp + "|security=" + security);

		JsonObject json = new JsonObject();
		try {
//			authService.checkAuthenV2(logPrefix, secApi, timestamp, security, msisdn, ref, clientType, revision);
//			// valid input
//			if ("mytelplus".equals(appId)) {
//				if (!"en|my".contains(languageCode)) {
//					languageCode = "en";
//				}
//			} else {
//				if (!"vi|en".contains(languageCode)) {
//					languageCode = "en";
//				}
//			}
//
//			String key = "popup:" + appId + ":" + languageCode + ":" + ref;
//			String value = (String) redisService.getRedisUICluster().opsForValue().get(key);
			IntroFuncPopup popup = null;
//			if (StringUtils.isEmpty(value)) {
//				// select popup
//				popup = mochaDAO.getIntroFuncPopup(ref, appId, languageCode);
//				if (popup != null) {
//					// select detail
//					List<IntroFuncDetail> detail = mochaDAO.getIntroFuncDetail(ref, appId, languageCode);
//					popup.setIntro(detail);
//
//					redisService.getRedisUICluster().opsForValue().set(key, (new Gson()).toJson(popup));
//				} else {
//					redisService.getRedisUICluster().opsForValue().set(key, "-");
//				}
//				redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//			} else if ("-".equals(value)) {
//				// popup = null
//			} else {
//				popup = (new Gson()).fromJson(value, IntroFuncPopup.class);
//			}

			//
			if (popup != null) {
				json.add("popup", (new Gson()).toJsonTree(popup));
			}
			json.addProperty("code", 200);
			json.addProperty("desc", "Successful");

		} catch (Exception e) {
			json = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
			logger.error(logPrefix + "|ERROR|" + e.getMessage(), e);
		}
		return json.toString();
	}

	private void pushToUserFollowOffical(String msisdn) {
		try {
			Map<String, Object> map = new HashMap<String, Object>();
			map.put("msisdn", msisdn);
			map.put("type", "get_config");
			String reply = ReengUtils.toJson(map);
			Message message = new Message(reply.getBytes(), new MessageProperties());
			rabbitTemplate.send("user_follow_offical", message);
		} catch (Exception e) {
			logger.info("pushToUserFollowOffical Exception ", e);
		}
	}


//	private void pushIPInfoToQueue(String msisdn, String ip) {
//		try {
//			if (StringUtils.isEmpty(ip) || !mnpSrv.isVtNumberTel(msisdn, "")) {
//				return;
//			}
//			Map<String, Object> map = new HashMap<String, Object>();
//			map.put("msisdn", msisdn);
//			map.put("ip", ip);
//			String reply = ReengUtils.toJson(map);
//			Message message = new Message(reply.getBytes(), new MessageProperties());
//			rabbitTemplate.send("tt_roaming", message);
//		} catch (Exception e) {
//			logger.error("Ex: " + msisdn, e);
//		}
//
//	}

	// private User getUserFromDB(String msisdn) {
	// User user = appDriveDao.getUserByUsernameAllPropety(msisdn);
	// if (user != null) {
	// logger.info(
	// "[GETBANNER getUserFromDB msisdn=" + msisdn + "|clientType=" +
	// user.getClient_type() + "]");
	// }
	// return user;
	// }
}
