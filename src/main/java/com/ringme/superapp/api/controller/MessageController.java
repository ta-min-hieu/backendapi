package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.dto.MessageInfo;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;

//import com.ringme.lumitel.api.service.AuthenticationtiService;

@RequestMapping("/message")
@Controller
public class MessageController {
	private static Logger logger = LogManager.getLogger(MessageController.class);

	@Autowired
	private AppConfig appConfig;

	@Autowired
	private RabbitTemplate rabbitTemplate;
	@Autowired
	private RedisService redisService;

	@Autowired
	private RSAService rsaService;
	@Autowired
	AuthenticationService authService;

	/**
	 * Used for share image from other app to Kakoak app
	 */
	@RequestMapping(value = "/sendMessage", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
	@ResponseBody
	public String sendMessage(@RequestParam("messageInfo") String messageInfo,
							  @RequestParam("timestamp") String timeStamp,
							  @RequestParam(required = false, value = "security") String dataEncrypt,
							  HttpServletRequest request) {

		// messageInfo
		String from = authService.getUserNameFromHttpRequest(request);
		String logInfo = "[SEND MESSAGE]" + " - from:  " + from + " - messageInfo" + messageInfo;

		logger.info(logInfo);
		try {

			JSecurityObj seObj = rsaService.getObj(dataEncrypt);
			if (seObj == null) {
				logger.warn("[sendMessage] - msisdn: " + from + " not decry with security: " + dataEncrypt);
				return ReengCode.ERROR_INTERNAL.getOtpJsonString();
			}
			if (!ReengUtils.isPhoneNumberNational(from)) {
				// return error
				return ReengCode.BAD_REQUEST_ERROR.getOtpJsonString();
			}
			String token = redisService.getUserToken(from);
			String md5String = ReengUtils.encryptMD5(from + messageInfo + token + timeStamp);
			if (!rsaService.validate2(from, token, md5String, seObj))
				return ReengCode.NOT_AUTHORIZED.getOtpJsonString();

			Gson gson = new Gson();
			MessageInfo msgInfo = gson.fromJson(messageInfo, MessageInfo.class);

			pushMessage(from, msgInfo);

			JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
			//
			return rsJson.toString();
		} catch (Exception e) {
			logger.error(logInfo, e);
			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
		}
	}

	private void pushMessage(String from, MessageInfo msgInfo) {

		// ChatMessage msgObj = new ChatMessage();
		// msgObj.setFrom(from, "reeng", "reeng");
		// msgObj.setTo(msgInfo.getTo(), "reeng", "reeng");
		// msgObj.setType(msgInfo.getType());
		// msgObj.setSubtype(msgInfo.getSubtype());
		// if(StringUtils.isNotEmpty(msgInfo.getBody())){
		// msgObj.setBody(msgInfo.getBody());
		// }

		String id = ReengUtils.genRandomString(20);
		String message = "<message " + "from=\'" + from + "@reeng/reeng\' " + " to=\'" + msgInfo.getTo()
				+ "@reeng/reeng\' id=\'" + id + "\'" + " type=\'" + msgInfo.getType() + "\'" + " subtype=\'"
				+ msgInfo.getSubtype() + "\'" + " timesend=\'" + System.currentTimeMillis() + "\'" + ">";

		if (ReengUtils.isNotEmpty(msgInfo.getBody())) {
			message = message + "<body><![CDATA[" + msgInfo.getBody() + "]]></body>";
		}
		if (ReengUtils.isNotEmpty(msgInfo.getName())) {
			message = message + "<name><![CDATA[" + msgInfo.getName() + "]]></name>";
		}

		if (ReengUtils.isNotEmpty(msgInfo.getId())) {
			message = message + "<id>" + msgInfo.getId() + "</id>";
		}

		if (ReengUtils.isNotEmpty(msgInfo.getSize())) {
			message = message + "<size>" + msgInfo.getSize() + "</size>";
		}

		message = message + "</message>";

		MessageProperties prop = MessagePropertiesBuilder.newInstance()
				.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
		logger.info("[SEND MESSAGE] send mbackend2clientessage: " + message);
		rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), new Message(message.getBytes(), prop));
	}

}
