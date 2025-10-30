package com.ringme.superapp.api.service;

import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.math.NumberUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.concurrent.TimeUnit;

@Service
public class RequestValidateService {

	@Autowired
	private RedisService redisService;

	@Autowired
	private UserInfoCollection userInfoCollection;
	private static final Logger log = LogManager.getLogger(RequestValidateService.class);

	public void requestValidate(String username, HttpServletRequest request) throws ReengNotAuthorizedException {
		if (!ReengUtils.isPhoneNumberNational(username)) {
			log.warn("[REQUEST VALIDATE] msisdn " + username + " is not phone format");
			throw new ReengNotAuthorizedException("msisdn sai dinh dang (" + username + ")");
		}
		if (isBlackList(username)) {
			log.warn("[REQUEST VALIDATE] msisdn " + username + " is block");
			throw new ReengNotAuthorizedException("user (" + username + ") is blocked");
		}
		String ipAddress;
		if ((ipAddress = request.getHeader("x-forwarded-for")) != null
				|| (ipAddress = request.getHeader("x-real-ip")) != null
				|| (ipAddress = request.getRemoteAddr()) != null) {
			log.info("[REQUEST VALIDATE] ip: " + ipAddress + ",for: " + request.getHeader("x-forwarded-for")
					+ ",x-read:" + request.getHeader("x-real-ip") + ", remote: " + request.getRemoteAddr());
		}
		if (StringUtils.isEmpty(ipAddress)) {
			throw new ReengNotAuthorizedException("IP not allow empty");
		}
		String key = "ipadr:" + username + ":" + ReengUtils.encryptMD5(ipAddress);

		String str = (String) redisService.getRedisUICluster().opsForValue().get(key);
		int value = NumberUtils.toInt(str, 0);
		if (value > 10) {
			log.warn("[REQUEST VALIDATE] GEN OTP msisdn " + username + " execute " + 5);
			throw new ReengNotAuthorizedException("User (" + username + ") is blocked generating opt");
		} else {
			redisService.getRedisUICluster().opsForValue().set(key, String.valueOf(value + 1), 10,
					TimeUnit.MINUTES);
		}

		// if (StringUtils.isEmpty(str)) {
		// redisService.getRedis15().opsForValue().set(key, "1", 10,
		// TimeUnit.MINUTES);
		// String otpKey = OTP_KEY + username;
		// //
		// String whitelist = (String)
		// redisService.getRedis15().opsForHash().get(otpKey, "whitelist");
		// if ("1".equals(whitelist)) {
		// // khong xoa key OTP (kich ban resent OTP)
		// } else {
		// redisService.getRedis15().delete(otpKey);
		// }
		// } else {
		// value = ReengUtils.stringToInt(str, 1);
		// if (value >= 5) {
		// log.warn("[REQUEST VALIDATE] GEN OTP msisdn " + username + " execute
		// " + 5);
		// throw new
		// ReengNotAuthorizedException(ReengCode.ERROR_LOCKED_USERNAME);
		// }
		// long expired = redisService.getRedis15().getExpire(key);
		// if (expired > 0) {
		// redisService.getRedis15().opsForValue().set(key, String.valueOf(value
		// + 1), expired, TimeUnit.SECONDS);
		// }
		//
		// }
	}

	public void requestValidate(String username, String module, int minutes, int maxTime, HttpServletRequest request)
			throws ReengNotAuthorizedException {
		if (!ReengUtils.isPhoneNumberNational(username)) {
			log.warn("[REQUEST VALIDATE] msisdn " + username + " is not phone format");
			throw new ReengNotAuthorizedException("msisdn (" + username + ") is not valid");
		}
		if (isBlackList(username)) {
			log.warn("[REQUEST VALIDATE] msisdn " + username + " is block");
			throw new ReengNotAuthorizedException("msisdn (" + username + ") is blocked");
		}
		// String ipAddress = "";
		// if ((ipAddress = request.getHeader("x-forwarded-for")) != null ||
		// (ipAddress = request.getHeader("x-real-ip")) != null || (ipAddress =
		// request.getRemoteAddr()) != null) {
		//
		// log.info("[REQUEST VALIDATE] ip: " + ipAddress + ",for: " +
		// request.getHeader("x-forwarded-for") + ",x-read:" +
		// request.getHeader("x-real-ip") + ", remote: " +
		// request.getRemoteAddr());
		// }
		// if (StringUtils.isEmpty(ipAddress)) {
		// throw new ReengNotAuthorizedException(ReengCode.BAD_REQUEST_ERROR);
		// }
		String key = module + ":" + username;
		int value;
		String str = (String) redisService.getRedisUICluster().opsForValue().get(key);
		if (StringUtils.isEmpty(str)) {
			redisService.getRedisUICluster().opsForValue().set(key, "1", minutes, TimeUnit.MINUTES);
		} else {
			value = ReengUtils.stringToInt(str, 1);
			if (value >= maxTime) {
				log.warn(
						"[REQUEST VALIDATE] msisdn " + username + " execute " + maxTime + " times in module " + module);
				throw new ReengNotAuthorizedException("User (" + username + ") make multi requests");
			}
			long expired = redisService.getRedisUICluster().getExpire(key);
			if (expired > 0) {
				redisService.getRedisUICluster().opsForValue().set(key, String.valueOf(value + 1), expired,
						TimeUnit.SECONDS);
			}

		}
	}

	// private boolean isBlackList(String msisdn) {
	// String key = "BLSYSTEM";
	// String value = (String)
	// redisService.getRedis68_7379db0().opsForHash().get(key, msisdn);
	// return !StringUtils.isEmpty(value);
	// }

	private boolean isBlackList(String msisdn) {
		// bo key BLSYSTEM chuyen sang check active=4 blocksystem;
		// User user = userInfoService.getUserProfile(msisdn);

		User user = userInfoCollection.getUserinfo(msisdn);
		if (user == null) {
			return false;
		}
		if (user.getActive() == null) {
			return false;
		}
		log.info("checkBlackList msisdn=" + msisdn + "|active=" + user.getActive());
		return 4 == user.getActive().intValue();
	}

}
