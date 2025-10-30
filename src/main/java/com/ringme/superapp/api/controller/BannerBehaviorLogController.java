package com.ringme.superapp.api.controller;

import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.utils.LogUtils;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;

import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;

@RequestMapping("/bannerClick")
@Controller
public class BannerBehaviorLogController {

	private static final Logger logger = LogManager.getLogger("BannerClick_logs");
	@Autowired
	private AuthenticationService authService;

	@RequestMapping(value = "/savelog", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
	@ResponseBody
	public String success(@RequestParam("msisdn") String msisdn, //
			//
			@RequestParam("serviceType") String serviceType, //
			@RequestParam("deepLink") String deepLink, //
			@RequestParam("date") String date, //
			//
			@RequestParam("clientType") String clientType, //
			@RequestParam("revision") String revision, //
			@RequestParam("timestamp") long timestamp, //
			@RequestParam("dataEncrypt") String dataEncrypt, //
			HttpServletRequest httpServletRequest) throws ReengNotAuthorizedException {

			String dtOSev = ReengUtils.getFormatYyyyMMddHHmmss.get().format(new Date());

			LogUtils.appUserActionCdr(msisdn, "BANNER_CLICK", 1, serviceType, deepLink);

			logger.info(dtOSev + "|" + msisdn + "|" + serviceType + "|" + deepLink);

			return ReengCode.SUCCESSFUL.getOtpJsonString();
	}

}
