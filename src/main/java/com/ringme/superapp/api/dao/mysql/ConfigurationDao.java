package com.ringme.superapp.api.dao.mysql;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mysql.entity.CmsBanner;
import com.ringme.superapp.api.dao.mysql.entity.CmsOfficalInfo;
import com.ringme.superapp.api.dao.mysql.entity.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
//import com.ringme.lumitel.api.dao.mysql.entity.TabDefaultV2;
//import com.ringme.lumitel.api.dao.mysql.entity.TabHomeConfig;
//import com.ringme.lumitel.api.dao.mysql.entity.TabWap;

@Repository
public class ConfigurationDao {
	private static final Logger log = LogManager.getLogger(ConfigurationDao.class);

	@Autowired
	@Qualifier("superappNamedJdbcTemplate")
	private NamedParameterJdbcTemplate superappJdbcTemplate;


//	public List<Properties> loadAllConfig() {
//		List<Properties> pros = new ArrayList<Properties>();
//		try {
//
//			String sql = "SELECT name,value FROM configuration";
//
//			pros = (List<Properties>) superappJdbcTemplate.query(sql, new RowMapper<Properties>() {
//
//				@Override
//				public Properties mapRow(ResultSet rs, int rowNum) throws SQLException {
//					Properties pro = new Properties();
//					pro.setName(rs.getString("name"));
//					pro.setValue(rs.getObject("value"));
//					return pro;
//				}
//			});
//
//			log.debug("Client all config size = " + pros.size());
//
//		} catch (Exception e) {
//			log.error("Load all config fail", e);
//		}
//		return pros;
//	}

	/**
	 * note: 'vtw' languageCode for all result = languageClient + 'vtw;
	 * 
	 * @param type
	 * @param languageCode
	 * @return
	 */
	private List<Properties> loadConfig(int type, String countryCode, String languageCode) {
		List<Properties> pros = new ArrayList<Properties>();
		try {

			String sql = "SELECT name, value FROM configuration "
					+ "WHERE active = 1 AND (clientType = :clientType OR clientType = 0) "
					+ "		AND ( language_code = :language OR language_code = 'vtw' ) "
					+ " 	AND (( country_code LIKE :countryCode OR country_code LIKE '%=VTW=%') AND country_code NOT LIKE :nCountryCode) ";

			SqlParameterSource param = new MapSqlParameterSource().addValue("clientType", type)
					.addValue("language", languageCode).addValue("countryCode", "%=" + countryCode + "=%")
					.addValue("nCountryCode", "%=!" + countryCode + "=%");

			pros = (List<Properties>) superappJdbcTemplate.query(sql, param, new RowMapper<Properties>() {

				@Override
				public Properties mapRow(ResultSet rs, int rowNum) throws SQLException {
					Properties pro = new Properties();
					pro.setName(rs.getString("name"));
					pro.setValue(rs.getObject("value"));

					return pro;
				}
			});
		} catch (Exception e) {
			log.error("Load config fail", e);
		}
		return pros;
	}

	/**
	 * note: 'vtw' languageCode for all result = languageClient + 'vtw;
	 * 
	 * @param type
	 * @param languageCode
	 * @return
	 */
//	public List<Properties> loadConfig(String configName, int type, String countryCode, String languageCode) {
//		List<Properties> pros = new ArrayList<Properties>();
//		try {
//
//			String sql = "SELECT name, value FROM configuration "
//					+ "WHERE active = 1 AND (clientType = :clientType OR clientType = 0) "
//					+ "		AND ( language_code = :language OR language_code = 'vtw' ) "
//					+ " 	AND (( country_code LIKE :countryCode OR country_code LIKE '%=VTW=%') AND country_code NOT LIKE :nCountryCode) "
//					+ "     AND name = :configName ";
//
//			SqlParameterSource param = new MapSqlParameterSource().addValue("clientType", type)
//					.addValue("language", languageCode).addValue("countryCode", "%=" + countryCode + "=%")
//					.addValue("nCountryCode", "%=!" + countryCode + "=%").addValue("configName", configName);
//
//			pros = (List<Properties>) superappJdbcTemplate.query(sql, param, new RowMapper<Properties>() {
//
//				@Override
//				public Properties mapRow(ResultSet rs, int rowNum) throws SQLException {
//					Properties pro = new Properties();
//					pro.setName(rs.getString("name"));
//					pro.setValue(rs.getObject("value"));
//
//					return pro;
//				}
//			});
//		} catch (Exception e) {
//			log.error("Load config fail", e);
//		}
//		return pros;
//	}

	/*
	 * chuyen sang ban tin, khong load config
	 */
	@Deprecated
	public List<CmsBanner> loadBannger() {
		List<CmsBanner> pros = new ArrayList<CmsBanner>();
		try {

			String sql = "SELECT id, avatar, title, sub_title, itype, link " + "FROM cms_banner "
					+ "WHERE active = 1 AND itype !=4" + " ORDER BY id DESC ";
			SqlParameterSource param = new MapSqlParameterSource();
			pros = (List<CmsBanner>) superappJdbcTemplate.query(sql, param, new RowMapper<CmsBanner>() {
				@Override
				public CmsBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
					CmsBanner cmsBanner = new CmsBanner();
					cmsBanner.setId(rs.getInt("id"));
					cmsBanner.setAvatar(rs.getString("avatar"));
					cmsBanner.setTitle(rs.getString("title"));
					cmsBanner.setSubTitle(rs.getString("sub_title"));
					cmsBanner.setiType(rs.getInt("itype"));
					cmsBanner.setLink(rs.getString("link"));
					return cmsBanner;
				}
			});
		} catch (Exception e) {
			log.error("Load config fail", e);
		}
		return pros;
	}

	/*
	 * chuyen sang ban tin, khong load config
	 */
	@Deprecated
	public List<CmsBanner> loadBanngerV2() {
		List<CmsBanner> pros = new ArrayList<CmsBanner>();
		try {

			String sql = "SELECT id, avatar, title, sub_title, itype, link,note " + "FROM cms_banner "
					+ "WHERE active = 1" + " ORDER BY id DESC ";
			SqlParameterSource param = new MapSqlParameterSource();
			pros = (List<CmsBanner>) superappJdbcTemplate.query(sql, param, new RowMapper<CmsBanner>() {
				@Override
				public CmsBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
					CmsBanner cmsBanner = new CmsBanner();
					cmsBanner.setId(rs.getInt("id"));
					cmsBanner.setAvatar(rs.getString("avatar"));
					cmsBanner.setTitle(rs.getString("title"));
					cmsBanner.setSubTitle(rs.getString("sub_title"));
					cmsBanner.setiType(rs.getInt("itype"));
					cmsBanner.setLink(rs.getString("link"));
					cmsBanner.setConfirm(rs.getString("note"));
					return cmsBanner;
				}
			});
		} catch (Exception e) {
			log.error("Load config fail", e);
		}
		return pros;
	}

	public JsonElement getConfigJson(int type, String countryCode, String language) {

		List<Properties> pros = loadConfig(type, countryCode, language);

		return toJson(pros);

	}

//	public JsonElement getAllConfigJson() {
//		List<Properties> pros = loadAllConfig();
//		return toJson(pros);
//	}

	private JsonElement toJson(List<Properties> pros) {
		JsonArray js = new JsonArray();
		for (Properties p : pros) {
			JsonObject jo = new JsonObject();
			jo.addProperty(p.getName(), String.valueOf(p.getValue()));
			js.add(jo);
		}
		return js;
	}

//	public List<CmsOfficalInfo> loadOfficalInfo(int isPin, String countryCode) {
//		List<CmsOfficalInfo> listOffical = new ArrayList<CmsOfficalInfo>();
//		try {
//
//			String sql = "SELECT service_id, alias, avatar, description,offical_type " + " FROM cms_offical_info "
//					+ "WHERE active = 1 AND is_pin = :isPin AND ( country_code = 'VTW' OR country_code = :countryCode)";
//
//			SqlParameterSource param = new MapSqlParameterSource().addValue("isPin", isPin).addValue("countryCode",
//					countryCode);
//
//			listOffical = (List<CmsOfficalInfo>) superappJdbcTemplate.query(sql, param, new RowMapper<CmsOfficalInfo>() {
//
//				@Override
//				public CmsOfficalInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
//
//					CmsOfficalInfo offical = new CmsOfficalInfo();
//					offical.setServiceId(rs.getString("service_id"));
//					offical.setAlias(rs.getString("alias"));
//					offical.setAvatar(rs.getString("avatar"));
//					offical.setDescription(rs.getString("description"));
//					offical.setOfficalType(rs.getInt("offical_type"));
//					return offical;
//				}
//			});
//		} catch (Exception e) {
//			log.error("Load CmsOfficalInfo fail", e);
//		}
//		return listOffical;
//	}

	public List<CmsOfficalInfo> loadOfficalInfoByCountryCode(int isPin, String countryCode) {
		List<CmsOfficalInfo> listOffical = new ArrayList<CmsOfficalInfo>();
		try {

			String sql = "SELECT a.service_id, a.alias, a.avatar, b.description,a.offical_type FROM cms_offical_info a "
					+ " LEFT JOIN cms_country_code b ON (a.service_id=b.service_id AND a.country_code=b.country_code) "
					+ " WHERE  a.active = 1 AND a.is_pin = :isPin "
					+ " AND (a.country_code = 'VTW' or a.country_code = :countryCode) ORDER BY a.order_by ";

			SqlParameterSource param = new MapSqlParameterSource().addValue("isPin", isPin).addValue("countryCode",
					countryCode);

			listOffical = (List<CmsOfficalInfo>) superappJdbcTemplate.query(sql, param, new RowMapper<CmsOfficalInfo>() {

				@Override
				public CmsOfficalInfo mapRow(ResultSet rs, int rowNum) throws SQLException {

					CmsOfficalInfo offical = new CmsOfficalInfo();
					offical.setServiceId(rs.getString("service_id"));
					offical.setAlias(rs.getString("alias"));
					offical.setAvatar(rs.getString("avatar"));
					offical.setDescription(rs.getString("description"));
					offical.setOfficalType(rs.getInt("offical_type"));
					return offical;
				}
			});
			log.info("END loadOfficalInfoByCountryCode");
		} catch (Exception e) {
			log.error("Load CmsOfficalInfo fail", e);
		}
		return listOffical;
	}

//	public List<CmsStarInfo> loadStarInfo(int isPin, String countryCode) {
//		List<CmsStarInfo> listStar = new ArrayList<CmsStarInfo>();
//		try {
//
//			String sql = "SELECT service_id, alias, avatar, description " + "FROM cms_star_info "
//					+ "WHERE active = 1 AND is_pin = :isPin AND ( country_code = 'VTW' OR country_code = :countryCode) "
//					+ "ORDER BY iorder DESC ";
//
//			SqlParameterSource param = new MapSqlParameterSource().addValue("isPin", isPin).addValue("countryCode",
//					countryCode);
//
//			listStar = (List<CmsStarInfo>) superappJdbcTemplate.query(sql, param, new RowMapper<CmsStarInfo>() {
//
//				@Override
//				public CmsStarInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
//
//					CmsStarInfo offical = new CmsStarInfo();
//					offical.setServiceId(rs.getString("service_id"));
//					offical.setAlias(rs.getString("alias"));
//					offical.setAvatar(rs.getString("avatar"));
//					offical.setDescription(rs.getString("description"));
//
//					return offical;
//				}
//			});
//
//		} catch (Exception e) {
//			log.error("Load CmsOfficalInfo fail", e);
//		}
//		return listStar;
//	}

	// public List<CmsStarInfo> loadStarInfoByCountryCode(int isPin, String
	// countryCode) {
	// List<CmsStarInfo> listStar = new ArrayList<CmsStarInfo>();
	// try {
	//
	// String sql = "SELECT a.service_id, a.alias, a.avatar,
	// IFNULL(b.description,'') as description FROM cms_star_info a "
	// + " LEFT JOIN cms_country_code b ON (a.service_id=b.service_id AND
	// a.country_code=b.country_code) "
	// + " WHERE a.active = 1 AND a.is_pin = :isPin "
	// + " AND (a.country_code = 'VTW' or a.country_code = :countryCode)";
	//
	// // String sql = "SELECT service_id, alias, avatar, description "
	// // + "FROM cms_star_info "
	// // +
	// // "WHERE active = 1 AND is_pin = :isPin AND ( country_code = 'VTW'
	// // OR country_code = :countryCode)";
	// SqlParameterSource param = new MapSqlParameterSource().addValue("isPin",
	// isPin).addValue("countryCode",
	// countryCode);
	// listStar = (List<CmsStarInfo>) superappJdbcTemplate.query(sql, param, new
	// RowMapper<CmsStarInfo>() {
	// @Override
	// public CmsStarInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
	// CmsStarInfo offical = new CmsStarInfo();
	// offical.setServiceId(rs.getString("service_id"));
	// offical.setAlias(rs.getString("alias"));
	// offical.setAvatar(rs.getString("avatar"));
	// offical.setDescription(rs.getString("description"));
	//
	// return offical;
	// }
	// });
	// log.info("END loadStarInfoByCountryCode");
	// } catch (Exception e) {
	// log.error("Load CmsOfficalInfo fail", e);
	// }
	// return listStar;
	// }

//	public CmsStarInfo getStarInfo(String roomId) {
//		try {
//			String sql = "SELECT service_id, market_id, alias, avatar, background, active, is_pin, country_code, follows, description, poster_msg, is_online, "
//					+ "online_date, enable_invite_music  " + "FROM cms_star_info "
//					+ "WHERE active = 1 AND service_id = :serviceId";
//
//			SqlParameterSource param = new MapSqlParameterSource().addValue("serviceId", roomId);
//
//			List<CmsStarInfo> listStar = (List<CmsStarInfo>) superappJdbcTemplate.query(sql, param,
//					new RowMapper<CmsStarInfo>() {
//
//						@Override
//						public CmsStarInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
//
//							CmsStarInfo offical = new CmsStarInfo();
//							offical.setServiceId(rs.getString("service_id"));
//							offical.setMarketId(rs.getInt("market_id"));
//							offical.setAlias(rs.getString("alias"));
//							offical.setAvatar(rs.getString("avatar"));
//							offical.setBackground(rs.getString("background"));
//							offical.setActive(rs.getInt("active"));
//							offical.setIsPin(rs.getInt("is_pin"));
//							offical.setCountryCode(rs.getString("country_code"));
//							offical.setFollows(rs.getInt("follows"));
//							offical.setDescription(rs.getString("description"));
//							//
//							offical.setPosterMsg(rs.getString("poster_msg"));
//							offical.setIsOnline(rs.getInt("is_online"));
//							offical.setOnlineDate(rs.getTimestamp("online_date"));
//							offical.setInviteMusic(rs.getInt("enable_invite_music"));
//
//							return offical;
//						}
//					});
//
//			if (!CollectionUtils.isEmpty(listStar)) {
//				return listStar.get(0);
//			}
//		} catch (Exception e) {
//			log.error("get CmsStarInfo fail", e);
//		}
//		return null;
//	}

}
