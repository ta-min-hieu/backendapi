package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.entity.QrStore;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.task.LuckyWheelScheduledTask;
import com.ringme.superapp.api.task.PushMessageAliasTask;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

@Service
public class QrService {
	private static final Logger logger = LogManager.getLogger(QrService.class);
	private static final String LOG_PREFIX = "[QrService] ";

	private static final String REDIS_QR_STORE_KEY = "QrStoreInfo:";

	private static final String REDIS_TABLE_QRSTORE = "QrStore";

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private RedisService redisService;

	@PostConstruct
	public void init() {
	}

//	public String scan(String msisdn, String qrCode, boolean paused, String languageCode, String countryCode)
//			throws RecordExistException, Exception {
//		String strNotify = null;
//		String msg;
//		String officalName = null;
//		boolean flag = false;
//		boolean isStore = false;
//
//		CmsOfficalInfo officalInfo;
//		officalInfo = mochaService.getCmsOfficalInfo("support", 1);
//		if (languageCode.isEmpty() || countryCode.isEmpty()) {
//			User userProfile = userService.getUserProfile(msisdn);
//			if (userProfile == null) {
//				msg = resourceService.getMessage(ReengConstant.QR_SCAN_ERROR, "vi", "VN");
//				logger.info(LOG_PREFIX + " msisdn: " + msisdn + " "
//						+ resourceService.getMessage(ReengConstant.LUCKYWHEEL_USER_NOTFOUND));
//				return msg;
//			}
//
//			String supportLang = conf.getSupportLanguage();
//			if (StringUtils.isBlank(userProfile.getLanguageCode())
//					|| !supportLang.contains(userProfile.getLanguageCode())) {
//				userProfile.setLanguageCode("en");
//			}
//
//			String supportContry = conf.getSupportContryCode();
//			if (StringUtils.isBlank(userProfile.getCountryCode())
//					|| !supportContry.contains(userProfile.getCountryCode())) {
//				userProfile.setCountryCode("vn");
//			}
//
//			languageCode = userProfile.getLanguageCode();
//			countryCode = userProfile.getCountryCode();
//		} else {
//
//		}
//
//		try {
//			// check tai nha hang nao
//			QrStore qrStore = qrDAO.getQrStore(qrCode);
//
//			if (qrStore != null) {
//				if (qrStore.getIdStore() == 1) {
//					officalName = "banh_mi_minh_nhat";
//				} else if (qrStore.getIdStore() == 2) {
//					officalName = "Tocotoco";
//				} else if (qrStore.getIdStore() == 3) {
//					officalName = "vi_quang";
//				}
//
//				// check quyen scan
//				int turn = qrDAO.checkQrCode(msisdn, qrStore.getIdStore());
//
//				if (turn == 0) {
//					// chua nhan code trong ngay => check code
//					QrCode qr = qrDAO.getQrCode(qrStore.getIdStore());
//
//					if (qr != null) {
//						// update code
//						qr.setMsisdn(msisdn);
//						qr.setTimeActivate(new Date());
//						int id = qrDAO.updateQrCode(qr);
//
//						if (id > 0) {
//							// tra code cho clien
//							strNotify = String.format(qrStore.getTextStore(), qr.getCode(),
//									qrStore.getPercentDisc() + "%");
//							// ban OA
//							flag = true;
//							// pushMessageAliasSchedule(strNotify, msisdn);
//						} else {
//							logger.info(LOG_PREFIX + " msisdn: " + msisdn + " da nhan ma trong ngay!");
//
//						}
//					} else {
//						logger.info(LOG_PREFIX + " msisdn: " + msisdn + " Ma nha hang: " + qrCode
//								+ " het du lieu trong he thong!");
//					}
//				} else {
//					logger.info(LOG_PREFIX + " msisdn: " + msisdn + " da nhan code trong ngay!");
//				}
//			} else {
//				logger.info(
//						LOG_PREFIX + " msisdn: " + msisdn + " | Ma nha hang: " + qrCode + " khong co trong he thong!");
//				isStore = true;
//			}
//			msg = resourceService.getMessage(ReengConstant.QR_SCAN_SUCCESS, languageCode, countryCode);
//			if (flag) {
//				officalInfo = mochaService.getCmsOfficalInfo(officalName, 1);
//				NormalOfficialMessage oa = new NormalOfficialMessage();
//				oa.setFrom(officalInfo.getServiceId(), "offical.reeng", "reeng");
//				oa.setTo(msisdn, "reeng", "reeng");
//				oa.setOfficalName(officalInfo.getAlias());
//				oa.setOfficalId(officalInfo.getServiceId());
//				oa.setAvatar(ReengStringUtils.escapeForXML(officalInfo.getAvatar()));
//				oa.setBody(EmojiParser.parseToUnicode(strNotify));
//				oa.setNoStore(false);
//				oa.setNotifiable(false);
//				pushMessageAliasSchedule(oa.toString(), msisdn);
//			} else if (isStore) {
//				strNotify = resourceService.getMessage(ReengConstant.QR_SCAN_NOT_STORE, languageCode, countryCode);
//				NormalOfficialMessage oa = new NormalOfficialMessage();
//				oa.setFrom("support", "offical.reeng", "reeng");
//				oa.setTo(msisdn, "reeng", "reeng");
//				oa.setOfficalName("Kakoak");
//				oa.setOfficalId("support");
//				oa.setAvatar(ReengStringUtils.escapeForXML(officalInfo.getAvatar()));
//				oa.setBody(EmojiParser.parseToUnicode(strNotify));
//				oa.setNoStore(false);
//				oa.setNotifiable(false);
//				pushMessageAliasSchedule(oa.toString(), msisdn);
//			} else {
//				strNotify = resourceService.getMessage(ReengConstant.QR_SCAN_NOT_FORMAT, languageCode, countryCode);
//				NormalOfficialMessage oa = new NormalOfficialMessage();
//				oa.setFrom("support", "offical.reeng", "reeng");
//				oa.setTo(msisdn, "reeng", "reeng");
//				oa.setOfficalName("Kakoak");
//				oa.setOfficalId("support");
//				oa.setAvatar(ReengStringUtils.escapeForXML(officalInfo.getAvatar()));
//				oa.setBody(EmojiParser.parseToUnicode(strNotify));
//				oa.setNoStore(false);
//				oa.setNotifiable(false);
//				pushMessageAliasSchedule(oa.toString(), msisdn);
//			}
//		} catch (Exception e) {
//			// TODO: handle exception
//			logger.error(LOG_PREFIX + " msisdn: " + msisdn + " error: " + e, e);
//			msg = resourceService.getMessage(ReengConstant.QR_SCAN_ERROR, languageCode, countryCode);
//		}
//
//		return msg;
//	}

	public boolean pushMessageAliasSchedule(String msg, String msisdn) {
		logger.info(LOG_PREFIX + " Start pushMessageAliasSchedule to msisdn= " + msisdn + ", message= " + msg
				+ ", time push= " + new Date());
		// TODO: DECREASE THREAD
		Callable<Boolean> r = new PushMessageAliasTask(msisdn, msg, rabbitTemplate);
		LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 0, TimeUnit.MINUTES);
		return true;
	}


	public JsonElement checkVoucher(String username, String voucher) throws Exception {
//		// TODO Auto-generated method stub
//		// QrStore qrStore = qrDAO.checkQrStore(username);
//
//		// if (qrStore != null) {
//		String msisdn = qrDAO.checkVoucherQrCode(voucher);
//		logger.info(LOG_PREFIX + " username: " + username + " | msisdn: " + msisdn + " | voucher: " + voucher);
//		if (msisdn != null) {
//			User userProfile = userService.getUserProfile(msisdn);
//			if (userProfile != null) {
//				CmsOfficalInfo officalInfo;
//				officalInfo = mochaService.getCmsOfficalInfo("support", 1);
//
//				QrCode qr = qrDAO.getVoucherQrCode(voucher);
//				if (qr.getMsisdnCheck() == null) {
//					qr.setMsisdnCheck(username);
//					qr.setTimeCheck(new Date());
//					int i = qrDAO.updateQrCode(qr);
//					if (i > 0) {
//						QrStore qrStore = getCacheQrStore(qr.getIdStore());
//						// QrStore qrStore = null;
//						if (qrStore == null) {
//							qrStore = qrDAO.getVoucherQrStore(qr.getIdStore());
//							setCacheQrStore(qrStore);
//						}
//
//						// String strNotify =
//						// resourceService.getMessage(ReengConstant.QR_SCAN_THANKS_FORMAT,
//						// "vi", "VN");
//						String strNotify = qrStore.getTextThanks();
//						// strNotify = String.format(strNotify,
//						// qrStore.getDescStore(), qrStore.getUsername());
//						NormalOfficialMessage oa = new NormalOfficialMessage();
//						oa.setFrom("support", "offical.reeng", "reeng");
//						oa.setTo(msisdn, "reeng", "reeng");
//						oa.setOfficalName("Kakoak");
//						oa.setOfficalId("support");
//						oa.setAvatar(ReengStringUtils.escapeForXML(officalInfo.getAvatar()));
//						oa.setBody(EmojiParser.parseToUnicode(strNotify));
//						oa.setNoStore(false);
//						oa.setNotifiable(false);
//						pushMessageAliasSchedule(oa.toString(), msisdn);
//					} else {
//						logger.info(LOG_PREFIX + " username: " + username + " | msisdn: " + msisdn
//								+ " updateQrCode error!");
//					}
//				}
//
//				return jsonResult(userProfile, voucher);
//			}
//		} else {
//			logger.info(LOG_PREFIX + " username: " + username + " | msisdn: " + msisdn + " khong co du lieu!");
//		}
//		// } else {
//		// logger.info(LOG_PREFIX + " username: " + username + " | voucher: " +
//		// voucher + " khong ton tai!");
//		// }

		return null;
	}

	private JsonElement jsonResult(User user, String voucher) {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		JsonObject json = new JsonObject();
		GsonBuilder gson_builder = new GsonBuilder();
		Gson gson = gson_builder.create();
		try {
			json.addProperty("voucher", voucher);
			json.addProperty("msisdn", user.getUsername());
			json.addProperty("name", user.getName());
			json.addProperty("birth_day", sdf.format(user.getBirthday()));
			json.addProperty("sex", user.getGender() == 1 ? "Men" : "Women");
		} catch (Exception e) {
			logger.error(LOG_PREFIX + " Serialize JSONRESULT ERROR" + e.getMessage(), e);
		}
		logger.info("JSONRESULT=" + json.toString());
		return gson.fromJson(json.toString(), JsonElement.class);
	}


//	public String checkUser(String username, String pass) {
//		// TODO Auto-generated method stub
//		return qrDAO.checkQrUser(username, pass);
//	}

	public void setCacheQrStore(QrStore data) {
		try {
			logger.info(LOG_PREFIX + " Set cache QrStore Start msisdn: " + data.getNameStore());
			Gson gson = new Gson();
			redisService.getRedisUICluster().opsForHash().put(REDIS_QR_STORE_KEY + data.getIdStore(),
					REDIS_TABLE_QRSTORE, gson.toJson(data));
			logger.info(LOG_PREFIX + " Set cache QrStore End msisdn: " + data.getNameStore());
		} catch (Exception e) {
			logger.error(LOG_PREFIX + " Set cache QrStore ERROR", e);
		}
	}

	public QrStore getCacheQrStore(int idStore) throws Exception {
		long starTime = System.currentTimeMillis();
		Gson gson = new Gson();
		String jsonData = (String) redisService.getRedisUICluster().opsForHash().get(REDIS_QR_STORE_KEY + idStore,
				REDIS_TABLE_QRSTORE);
		QrStore data = null;
		logger.info("getCacheQrStore record idStore: " + idStore + "|jsonData=" + jsonData);
		if (!StringUtils.isEmpty(jsonData)) {
			logger.info("getCacheQrStore record get to cache " + idStore + "|jsonData=" + jsonData);
			data = gson.fromJson(jsonData, QrStore.class);
		}

		logger.info("getCacheQrStore end " + idStore + "|data=" + data + " |time ="
				+ (System.currentTimeMillis() - starTime));
		return data;
	}

//	public boolean checkFanzoneWhitelist(String msisdn) {
//		try {
//
//			String sql = "SELECT msisdn FROM fanzone_whitelist WHERE msisdn=:msisdn AND active = 1 ";
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource("msisdn", msisdn);
//			List<String> users = jdbcTemplateSuperappCms.query(sql, nameParameterSource, new RowMapper<String>() {
//				@Override
//				public String mapRow(ResultSet rs, int rowNum) throws SQLException {
//					return rs.getString("msisdn");
//				}
//			});
//			if (users != null && users.size() > 0) {
//				return true;
//			} else {
//				return false;
//			}
//		} catch (Exception e) {
//			logger.error("checkFanzoneWhitelist fail", e);
//			return false;
//		}
//	}

//	public FanzoneTicket checkTicketSent2Msisdn(String qrCode) {
//		// check user da co ve chua
//		try {
//
//			String sql = "SELECT * FROM fanzone_ticket WHERE qr_code=:qrCode AND active = 1 ";
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource("qrCode", qrCode);
//			List<FanzoneTicket> users = jdbcTemplateSuperappCms.query(sql, nameParameterSource, new RowMapper<FanzoneTicket>() {
//				@Override
//				public FanzoneTicket mapRow(ResultSet rs, int rowNum) throws SQLException {
//					FanzoneTicket f = new FanzoneTicket();
//					f.setId(rs.getInt("id"));
//					f.setMsisdn(rs.getString("msisdn"));
//					f.setQr_code(rs.getString("qr_code"));
//					f.setQr_image_link(rs.getString("qr_image_link"));
//					f.setQr_image_path(rs.getString("qr_image_path"));
//					f.setActive(rs.getInt("active"));
//					f.setStatus(rs.getInt("status"));
//
//					return f;
//				}
//			});
//			if (users != null && users.size() > 0) {
//				return users.get(0);
//			} else {
//				return null;
//			}
//		} catch (Exception e) {
//			logger.error("checkFanzoneWhitelist fail", e);
//			return null;
//		}
//	}
//
//	public boolean updateQrcodeCheckin(String qrCode) {
//		try {
//			String sql = "UPDATE fanzone_ticket SET status = 1  WHERE qr_code=:qrCode ";
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("qrCode", qrCode);
//			jdbcTemplateSuperappCms.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error(e);
//			return false;
//		}
//	}

//	public String checkQROfferWhitelist(String msisdn) {
//		try {
//			String sql = "SELECT * FROM qr_offer_whitelist WHERE msisdn=:msisdn AND active = 1 AND type = 2 ";
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource("msisdn", msisdn);
//			List<String> users = jdbcTemplateSuperappCms.query(sql, nameParameterSource, new RowMapper<String>() {
//				@Override
//				public String mapRow(ResultSet rs, int rowNum) throws SQLException {
//					return rs.getString("service_id");
//				}
//			});
//			if (users != null && users.size() > 0) {
//				return users.get(0);
//			} else {
//				return null;
//			}
//		} catch (Exception e) {
//			logger.error("checkQROfferWhitelist fail", e);
//			return null;
//		}
//	}

//	public FanzoneTicket checkQROfferSent2Msisdn(String qrCode) {
//		// check user da co ve chua
//		try {
//
//			String sql = "SELECT * FROM qr_offer_ticket WHERE qr_code=:qrCode AND active = 1 ";
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource("qrCode", qrCode);
//			List<FanzoneTicket> users = jdbcTemplateSuperappCms.query(sql, nameParameterSource, new RowMapper<FanzoneTicket>() {
//				@Override
//				public FanzoneTicket mapRow(ResultSet rs, int rowNum) throws SQLException {
//					FanzoneTicket f = new FanzoneTicket();
//					f.setId(rs.getInt("id"));
//					f.setMsisdn(rs.getString("msisdn"));
//					f.setQr_code(rs.getString("qr_code"));
//					f.setQr_image_link(rs.getString("qr_image_link"));
//					f.setQr_image_path(rs.getString("qr_image_path"));
//					f.setActive(rs.getInt("active"));
//					f.setStatus(rs.getInt("status"));
//
//					return f;
//				}
//			});
//			if (users != null && users.size() > 0) {
//				return users.get(0);
//			} else {
//				return null;
//			}
//		} catch (Exception e) {
//			logger.error("checkFanzoneWhitelist fail", e);
//			return null;
//		}
//	}
//
//	public boolean updateQROfferCheckin(String qrCode) {
//		try {
//			String sql = "UPDATE qr_offer_ticket SET status = 1  WHERE qr_code=:qrCode ";
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("qrCode", qrCode);
//			jdbcTemplateSuperappCms.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error(e);
//			return false;
//		}
//	}

//	public String getLuckyCode(String msisdn) {
//		try {
//			String sql = "select * from qr_offer_luckycode Where status = 0 ORDER BY RAND() limit 0,1";
//
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource();
//			List<String> lsRs = jdbcTemplateSuperappCms.query(sql, nameParameterSource, new RowMapper<String>() {
//				@Override
//				public String mapRow(ResultSet rs, int rowNum) throws SQLException {
//					return rs.getString("lucky_code");
//				}
//			});
//			if (CollectionUtils.isNotEmpty(lsRs)) {
//				return lsRs.get(0);
//			}
//		} catch (Exception e) {
//			logger.error(e);
//		}
//		return "";
//	}
//
//	public boolean updateLuckyCode(String luckyCode, String msisdn) {
//		try {
//			String sql = "UPDATE qr_offer_luckycode SET status = 1, msisdn =:msisdn, updated_date= NOW()  Where lucky_code =:luckyCode";
//
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("msisdn", msisdn);
//			paramMap.put("luckyCode", luckyCode);
//
//			jdbcTemplateSuperappCms.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error(e);
//		}
//		return false;
//	}

}
