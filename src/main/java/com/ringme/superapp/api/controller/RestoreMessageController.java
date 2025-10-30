package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.RoomUserCollection;
import com.ringme.superapp.api.dao.mongo.entity.RoomUser;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.StringUtils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RequestMapping("/restore")
@Controller
public class RestoreMessageController {

	private static Logger logger = LogManager.getLogger(RestoreMessageController.class);

	private static final String PRIFIX = "[RESTORE]";

	@Autowired
	private RabbitTemplate rabbitTemplate;
	@Autowired
	private RoomUserCollection roomUser;

	@Autowired
	private AppConfig appConfig;
	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private AuthenticationService authService;


	@Autowired
	private UserInfoService userInfoSrv;



	@RequestMapping(value = "/message/v2", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
	@ResponseBody
    public JsonObject restoreV2(@RequestParam("from") String from, //
			@RequestParam("to") String to, //
			@RequestParam("msgid") String msgid, //
			@RequestParam("type") String type, //
			@RequestParam("clientType") String clientType, //
			@RequestParam("revision") String revision, //
			@RequestParam("languageCode") String language, //
			@RequestParam("countryCode") String country, //
			@RequestParam("desktop") String desktop, //
			@RequestParam("timestamp") Long timestamp, //
			@RequestParam(required = false, value = "security") String security,
			HttpServletRequest httpServletRequest) {
		String logInfo = "[RESTORE MESSAGE V2]" + "[" + " - msgid: " + msgid + ", type: " + type + ", from: " + from
				+ ", to: " + to + ", desktop: " + desktop + "]";
		logger.info(logInfo);
		try {
			/* STEP 1: CHECK AUTH */
			if (!ReengUtils.isPhoneNumberNational(from)
					|| (!ReengUtils.isPhoneNumberNational(to) && "chat".equals(type))) {
				logger.info("[RESTORE MESSAGE V2] ------> from :" + from + ", to:" + to + " not phonenumber");
				return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
			}
			String logPrefix = PRIFIX + "|msisdn=" + from;
			if (org.apache.commons.lang.StringUtils.isNotEmpty(security)) {
				authService.checkAuthorizationV2(logPrefix, httpServletRequest, timestamp, security, from, to, msgid, type, clientType,
						revision, language, country, desktop);
			}
			/* STEP 2: Recall on desktop */
			boolean ownerUsingDesktop = "1".equals(desktop);
			recallMsgOfOwner(from, msgid, clientType, ownerUsingDesktop);

			/* STEP 3: Recall msg */
			JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
			if ("chat".equals(type)) {
				User pInfoOfTo = userInfoSrv.getUserInfo(to);
				if (pInfoOfTo == null) {
					logger.warn("[RESTORE MESSAGE V2] - msisdn: " + msgid + " not found user: " + to);
				} else {
					recallMsg(from, to, msgid, clientType, pInfoOfTo.usingDesktop());
				}
			} else if ("groupchat".equals(type)) {
				// get member of group
				List<RoomUser> list = roomUser.getRoomUserOfRoom(to);
				for (RoomUser roomUser : list) {
					if (!roomUser.getUser().equals(from)) {
						User pInfoOfTo = userInfoSrv.getUserInfo(roomUser.getUser());
						if (pInfoOfTo == null) {
							logger.warn("[RESTORE MESSAGE V2] - msisdn: " + msgid + " not found user: "
									+ roomUser.getUser());
						} else {
							recallMsg(from, roomUser.getUser(), msgid, clientType, pInfoOfTo.usingDesktop());
						}
					}
				}
			}
			logger.info("[RESTORE MESSAGE V2] ------>msgid:" + msgid + ", retval: " + rsJson.toString());
			return rsJson;
		} catch (ReengNotAuthorizedException re) {
			logger.error(PRIFIX + "|msisdn=" + from, re);
			return re.getReengCode().getOtpJsonObj();
		} catch (Exception e) {
			logger.error("[RESTORE MESSAGE V2] - msgid:  " + msgid, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
		}
	}

	private void recallMsgOfOwner(String username, String msgid, String fromPlatform, boolean usingDesktop) {
		/* STEP 1: Check desktop? */
		if (!usingDesktop) {
			return;
		}
		/* STEP 2: Remove Redis */
//		String offlineKey = makeOfflineRedisKey(username, ReengUtils.MOBILE_RESOURCE);
//		redisService.getRedisUICluster().opsForHash().delete(offlineKey, msgid);
		/* STEP 3: Remove hbase */
//		offlineHelper.deleteOfflineMsg(msgid, username);
//		MultiValueMap<String, String> params = new LinkedMultiValueMap<String, String>();
//		params.add("user", username);
//		params.add("msg-id", msgid);

		try {
			restTemplate.delete(appConfig.getRecallServiceUrl(), username, msgid);
		} catch (Exception ex) {
			logger.error("call-api-ex: {}", appConfig.getRecallServiceUrl(), ex);
		}
		/* STEP 4: SEND MSG RECALL */
		String fromRes = ReengUtils.MOBILE_RESOURCE;
		String toRes =  ReengUtils.MOBILE_RESOURCE;
		StringBuilder builder = new StringBuilder();
		builder.append("<message timesend='").append(System.currentTimeMillis()).append("' ");
		builder.append("id='BACKEND_SERVER_" + StringUtils.randomString(10) + "' ");
		builder.append("type='chat' ");
		builder.append("subtype='restore' ");
		builder.append("from='").append(username).append("@reeng/").append(fromRes).append("' ");
		builder.append("to='").append(username).append("@reeng/").append(toRes).append("'>");
		builder.append("<cstate>1</cstate>");
		builder.append("<cdesktop>").append(usingDesktop ? 1 : 0).append("</cdesktop>");
		builder.append("<id>").append(msgid).append("</id>");
		builder.append("</message>");
		reply(builder.toString());

	}

	private void recallMsg(String from, String to, String msgid, String fromPlatform, boolean usingDesktop) {
		/* STEP 1: Remove Redis */
//		String offlineKey = makeOfflineRedisKey(to, ReengUtils.MOBILE_RESOURCE);
//		redisService.getRedisUICluster().opsForHash().delete(offlineKey, msgid);
//		if (usingDesktop) {
//			offlineKey = makeOfflineRedisKey(to, ReengUtils.DESKTOP_PLATFORM);
//			redisService.getRedisUICluster().opsForHash().delete(offlineKey, msgid);
//		}
		/* STEP 2: Remove hbase */
//		offlineHelper.deleteOfflineMsg(msgid, to);


		try {
			restTemplate.delete(appConfig.getRecallServiceUrl(), to, msgid);
		} catch (Exception ex) {
			logger.error("call-api-ex: {}", appConfig.getRecallServiceUrl(), ex);
		}

		/* STEP 3: SEND MSG RECALL */
		String fromRes = ReengUtils.isPlatformDesktop(fromPlatform) ? ReengUtils.DESKTOP_PLATFORM
				: ReengUtils.MOBILE_RESOURCE;
		StringBuilder builder = new StringBuilder();
		builder.append("<message timesend='").append(System.currentTimeMillis()).append("' ");
		builder.append("id='BACKEND_SERVER_" + StringUtils.randomString(10) + "' ");
		builder.append("type='chat' ");
		builder.append("subtype='restore' ");
		builder.append("from='").append(from).append("@reeng/").append(fromRes).append("' ");
		builder.append("to='").append(to).append("@reeng'>");
		builder.append("<cstate>1</cstate>");
		builder.append("<cdesktop>").append(usingDesktop ? 1 : 0).append("</cdesktop>");
		builder.append("<id>").append(msgid).append("</id>");
		builder.append("</message>");
		reply(builder.toString());

	}

//	private void deleteOffline(String to, String msgid) {
//		offlineHelper.deleteOfflineMsg(msgid, to);
//		String offlineKey = makeOfflineRedisKey(to, ReengUtils.MOBILE_RESOURCE);
//		redisService.getRedisUICluster().opsForHash().delete(offlineKey, msgid);
//	}
//
//	private void makeMessageAndSend(String msgid, String from, String to) {
//		String msg = "<message from='" + from + "@reeng/reeng' to='" + to + "@reeng/reeng' timesend='"
//				+ System.currentTimeMillis() + "' subtype='restore'" + " type='chat' id='004_"
//				+ StringUtils.randomString(10) + "'>" + "<id>" + msgid + "</id>" + "</message>";
//		reply(msg);
//	}

	private void reply(String reply) {
		logger.info("[RESTORE MESSAGE] packet reply: " + reply);
		Message message = new Message(reply.getBytes(), new MessageProperties());
		rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), message);
	}

	private String makeOfflineRedisKey(String username, String platform) {
		if (ReengUtils.isPlatformDesktop(platform)) {
			return "offline:" + username + ":" + platform;
		}
		return ("offline:" + username);
	}
}
