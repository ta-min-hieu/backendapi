package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.hbase.HistoryInviteHelper;
import com.ringme.superapp.api.dao.hbase.entity.HistoryInvite;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.MakeJson;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.XXTea;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RequestMapping("/history")
@Controller
public class HistoryInviteController {
	private static final Logger logger = LogManager.getLogger(HistoryInviteController.class);
	@Autowired
	private RSAService rsaService;
	@Autowired
	private AuthenticationService authService;
	@Autowired
	private HistoryInviteHelper historyHelper;
	

	@RequestMapping(value = "/add/v1", method = RequestMethod.POST, produces = "application/json")
	@ResponseBody
	public String add(@RequestParam("to") String to,
			@RequestParam("source") String source, @RequestParam("nickname") String nickname,
			@RequestParam("avatar") String avatar, HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);

		String logInfo = "[HISTORYINVITE ADD] - msisdn:  " + msisdn;

		logger.info(
				logInfo + ", to : " + to + ", source: " + source + ", nickname: " + nickname + ", avatar: " + avatar);
		String result = "";
		try {
			result = ReengCode.SUCCESSFUL.getOtpJsonString();
			logger.info(logInfo + " - result = " + result);
			return result;
		} catch (Exception e) {
			logger.error("[HISTORYINVITE ADD]: - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
	}

	@RequestMapping(value = "/del/v1", method = RequestMethod.POST, produces = "application/json")
	@ResponseBody
	public String delete(@RequestParam("to") String to,
			@RequestParam("source") String source, HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);

		String logInfo = "[HISTORYINVITE DEL] - msisdn:  " + msisdn;

		logger.info(logInfo + ", to : " + to);
		String result = "";
		try {

			result = ReengCode.SUCCESSFUL.getOtpJsonString();
			logger.info(logInfo + " - result = " + result);
			return result;


		} catch (Exception e) {
			logger.error("[HISTORYINVITE DEL]: - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
	}

	@RequestMapping(value = "/list/v1", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
	@ResponseBody
	public String list(HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);

		String logInfo = "[HISTORYINVITE LIST] - msisdn:  " + msisdn;
		logger.info(logInfo);
		String result = "";
		try {
			long start = System.currentTimeMillis();
//			String keyMD5 = msisdn + "%1$s" + reqTime;
//			JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, keyMD5);
//			authService.authen(msisdn, jsonSms.getToken());

			List<HistoryInvite> lists = historyHelper.getHistoryInvite(msisdn);

			MakeJson json = new MakeJson();
			json.addPropery("code", "200");
			json.addPropery("desc", "Success");
			json.addPropery("errorCode", "200");
			json.addArray("list", lists);

			result = json.toString();
			logger.info(
					"[HISTORYINVITE LIST] msisdn=" + msisdn + "|ExecuteTime: " + (System.currentTimeMillis() - start));
			return result;

//		} catch (ReengNotAuthorizedException re) {
//			logger.error("[HISTORYINVITE LIST] exception - msisdn:  " + msisdn, re);
//			return re.getReengCode().getOtpJsonString();
		} catch (Exception e) {
			logger.error("[HISTORYINVITE LIST]: - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
	}

	/**
	 * Lay danh sach lich su moi su dung
	 *
	 */
	@RequestMapping(value = "/list/v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
	@ResponseBody
	public String listV2(HttpServletRequest request) {
		String msisdn = authService.getUserNameFromHttpRequest(request);


		String logInfo = "[HISTORYINVITE LIST V2] - msisdn:  " + msisdn;
		logger.info(logInfo);
		String result;
		String tokenClient = "";
		try {
			long start = System.currentTimeMillis();


			List<HistoryInvite> lists = historyHelper.getHistoryInvite(msisdn);

			MakeJson json = new MakeJson();
			json.addPropery("code", "200");
			json.addArray("list", lists);
			result = json.toString();
			String ret = XXTea.encryptToBase64String(result, tokenClient);
			JsonObject _json = new JsonObject();
			_json.addProperty("code", "200");
			_json.addProperty("data", ret);

			logger.info("[HISTORYINVITE LIST V2] msisdn=" + msisdn + "|ExecuteTime: "
					+ (System.currentTimeMillis() - start));

			return _json.toString();

		} catch (Exception e) {
			logger.error("[HISTORYINVITE LIST V2]: - msisdn:  " + msisdn, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
	}
}
