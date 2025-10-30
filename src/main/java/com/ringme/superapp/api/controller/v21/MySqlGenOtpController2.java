package com.ringme.superapp.api.controller.v21;//package com.ringme.lumitel.api.controller.v21;
//
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.HashMap;
//import java.util.Map;
//
//import javax.servlet.http.HttpServletRequest;
//
//import org.apache.commons.lang.StringUtils;
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//import org.springframework.amqp.core.Message;
//import org.springframework.amqp.core.MessageProperties;
//import org.springframework.amqp.core.MessagePropertiesBuilder;
//import org.springframework.amqp.rabbit.core.RabbitTemplate;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestMethod;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.ResponseBody;
//import org.springframework.web.context.WebApplicationContext;
//
//import com.google.gson.JsonArray;
//import com.google.gson.JsonObject;
//import com.ringme.lumitel.api.config.Configuration;
//import com.ringme.lumitel.api.config.ReengConfig;
//import com.ringme.lumitel.api.dao.mongo.UserInfoCollection;
//import com.ringme.lumitel.api.dao.mysql.UsersDao;
//import com.ringme.lumitel.api.dao.mysql.entity.InterOtp;
//import com.ringme.lumitel.api.dao.mysql.entity.User;
//import com.ringme.lumitel.api.dao.mysql.entity.UserSubscription;
//import com.ringme.lumitel.api.service.HssvResolver;
//import com.ringme.lumitel.api.service.RequestValidateService;
//import com.ringme.lumitel.api.task.HssvTask;
//import com.ringme.lumitel.api.task.SyncTaskHelper;
//import com.ringme.lumitel.api.utils.ReengCodeDesc.ReengCode;
//import com.ringme.lumitel.api.utils.ReengConstant;
//import com.ringme.lumitel.api.utils.ReengUtils;
//
///**
// * 
// * @author nhungnt19
// *
// */
//
//@RequestMapping("/v2.1/genotp")
//@Controller
//public class MySqlGenOtpController2 {
//	private static final Logger log = LogManager.getLogger(MySqlGenOtpController2.class);
//
//	@Autowired
//	private UsersDao userDao;
//
//	@Autowired
//	private AppConfig config;
//
//	@Autowired
//	private RabbitTemplate rabbitTemplate;
//
//	@Autowired
//	private HssvResolver hssvResolver;
//
//	private static final int SUB_ID = 3;
//	@Autowired
//	public UserInfoCollection userInfoCollection;
//
//	@Autowired
//	private RequestValidateService validateService;
//	@Autowired
//	private WebApplicationContext context;
//	
//	@RequestMapping(method = RequestMethod.POST, produces = "application/json;charset=utf-8")
//	@ResponseBody
//	public String genOtp(@RequestParam("username") String username, Model uiModel,
//			HttpServletRequest httpServletRequest) {
//		try {
//			log.info("[GENERATE OTP V2.1] msisdn: " + username);
//
//			// check locker user
//			if (!ReengUtils.isPhoneNumber(username)) {
//				log.warn("[REENG] OPT username invalid: " + username);
//				return ReengCode.ERROR_INVALID_USERNAME.getOtpJsonString();
//			}
//
//			// check history
//
//			// long now = (new java.util.Date()).getTime();
//			/*
//			 * try { LinkedList<Long> queue = (LinkedList<Long>) memcached.get(username); if
//			 * (queue == null) queue = new LinkedList<Long>(); queue.offer(now);
//			 * 
//			 * if (queue.size() > ReengConfig.OTP_MAX_SIZE) { long first = (Long)
//			 * queue.poll(); long duration = now - first; long limitedTimeMs =
//			 * ReengConfig.LIMITED_TIME_S * 1000; if (duration < limitedTimeMs) {
//			 * memcached.set(username, ReengConfig.MEMCACHED_EXP, queue); //
//			 * mongoTemp.save(user); long lockedTime = (limitedTimeMs - duration) / 1000;//
//			 * in // second log.debug("[GENERATE OTP V2.1] username " + username +
//			 * " is locked: " + lockedTime);
//			 * 
//			 * JsonObject obj = ReengCode.ERROR_LOCKED_USERNAME.getOtpJsonObj();
//			 * obj.addProperty("lockedTimeSd", lockedTime);
//			 * 
//			 * return obj.toString(); } } memcached.set(username, ReengConfig.MEMCACHED_EXP,
//			 * queue); } catch (Exception e) {
//			 * log.error("[GENERATE OTP V2.1] Memcached error", e); }
//			 */
//
//			// normalize
//			username = ReengUtils.formatTel2AccountId(username);
//			validateService.requestValidate(username, httpServletRequest);
//			// random code
//			String code = ReengUtils.genCode(1000, 9999);
//
//			// Date codeExp = new Date(now + ReengConfig.CODE_EXP_TIME_S);
//			Date codeExp = new Date(System.currentTimeMillis() + 1000 * ReengConfig.CODE_EXP_TIME_S);
//
//			boolean existed = userDao.checkExistedUser(username);
//
//			if (existed) {
//				if (!userDao.updateOTP4User(username, code, codeExp)) {
//					return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//				}
//
//				userInfoCollection.updateOtpOfUser(username, code, codeExp);
//			} else {
//				User user = new User(username);
//				user.setActive(ReengConstant.USER_REGISTER);// 0
//				user.setPassword(code);
//				user.setPassword_expired(codeExp);
//				user.setStatus(config.getStatusDefault());
//				user.setGender(config.getGenderDefault());
//				user.setCountryCode("VN");
//				if (!userDao.insertNewUser(user)) {
//					return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//				}
//				userInfoCollection.save(user);
//				/*
//				 * // insert db userpromotion if (ReengConfig.PROMOTION_WOMAN_DAY_ENABLE == 1 &&
//				 * ReengConfig.PROMOTION_WOMAN_DAY_START.getTime() < now &&
//				 * ReengConfig.PROMOTION_WOMAN_DAY_END.getTime() > now &&
//				 * ReengUtils.isVtNumberTel(username)) { userDao.insertUserPromotion(username);
//				 * }
//				 */
//
//			}
//			if (username.startsWith("092") || username.startsWith("099") || username.startsWith("0188")
//					|| username.startsWith("0186") || username.startsWith("077") || username.startsWith("095")
//					|| username.startsWith("0199")) {
//				InterOtp iotp = new InterOtp();
//				iotp.setMsisdn(username);
//				iotp.setOtp(config.getInterOtpMsg() + " " + code);
//				userDao.upsertInterOtp(iotp);
//			} else {
//				// send
//				String smsBody = config.getOtpSmsContent() + " " + code;
//				Map<String, Object> map = new HashMap<String, Object>();
//
//				map.put(ReengConstant.SMS_OUT_FROM, config.getOtpAlias());// 3304
//				ArrayList<String> lsUser = new ArrayList<String>();
//				lsUser.add(username);
//				map.put(ReengConstant.SMS_OUT_TO, lsUser);
//				map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
//				String msg = ReengUtils.toJson(map);
//				MessageProperties prop = MessagePropertiesBuilder.newInstance()
//						.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
//				rabbitTemplate.send(config.getSmsoutQueue500(), new Message(msg.getBytes(), prop));// ReengConfig.SMSOUT_QUEUE_NAME
//			}
//			/*
//			 * Log logUser = new Log(); logUser.setAction(LogActionCategory.ACTION_GENCODE);
//			 * logUser.setDatetime(new Date()); logUser.setUsername(username);
//			 * logUser.setDesc(""); logDAO.saveLog(logUser);
//			 */
//
//		} catch (Exception e) {
//			log.error("[GENERATE OTP V2.1] " + e.getMessage(), e);
//			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//		}
//
//		//// check la so thue bao sinh vien hoc sinh
//
//		if (ReengUtils.isVtNumberTel(username)) {
//			// check and add sub => hssv, user normal
//			HssvTask ctask = new HssvTask(context, username);
//			SyncTaskHelper.getInstance().executeTask(ctask);
//		}
//		
////		Boolean hssv = hssvResolver.checkHSSVByDBV1(username, config.getHssvCodePacket());
////		if (hssv == null) {
////			// insert table retry
////			hssvResolver.insertToRecheck(username, "GENOTP");
////		} else {
////			if (hssv) {
////				// check exist
////				boolean isExits = userDao.checkExistedUserSubscription(username);
////				if (!isExits) {
////					UserSubscription subscription = new UserSubscription();
////					subscription.setUsers_username(username);
////					subscription.setSub_id(SUB_ID);
////					userDao.insertUserSubscription(subscription);
////					delete(username);
////				}
////
////			}
////		}
//
//		JsonArray subArray = userDao.getJsonUserSubscription_v21(username);
//		JsonObject obj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//		obj.add("subscription_package", subArray);
//
//		log.info("[GENERATE OTP V2.1] successful username: " + username + " send to queue " + config.getSmsoutQueue500()
//				+ " alias " + config.getOtpAlias());
//
//		return obj.toString();
//	}
// 
//}
