package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.User;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserInfoDao {

    private static final Logger logger = LogManager.getLogger(UserInfoDao.class);
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate cmsJdbcTemplate;
    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

//    public Map<String, Object> getUserInfo(String username, final Collection<String> lstFields) {
//        String fields = "";
//        for (String field : lstFields) {
//            fields += field + ", ";
//        }
//        fields += "username";
//
//        String sqlCMD = "SELECT " + fields + " FROM users WHERE username = :username";
//
//        SqlParameterSource nameParameterSource = new MapSqlParameterSource("username", username);
//
//        try {
//
//            return superappJdbcTemplate.queryForObject(sqlCMD, nameParameterSource, new RowMapper<Map<String, Object>>() {
//
//                @Override
//                public Map<String, Object> mapRow(ResultSet resultSet, int i) throws SQLException {
//                    Map<String, Object> rs = new HashMap<String, Object>();
//                    for (String field : lstFields) {
//                        Object value = resultSet.getObject(field);
//                        rs.put(field, value);
//                    }
//                    return rs;
//                }
//            });
//        } catch (EmptyResultDataAccessException e) {
//            logger.info("[Exception ] msisdn: " + username + " ==> " + e.getMessage());
//            return null;
//        } catch (Exception ex) {
//            logger.error("Exception: msisdn: " + username, ex);
//            return null;
//        }
//    }

    public void fix_data() {
        String sql = "select username, birthday from users";

        List<User> users = superappJdbcTemplate.query(sql, (RowMapper<User>) (resultSet, i) -> {
            User u = new User();
            u.setUsername(resultSet.getString("username"));
            u.setBirthday(resultSet.getDate("birthday"));
            return u;
        });

        users.forEach(u -> {
            Query query = Query.query(Criteria.where("username").is(u.getUsername()));
            Update update = Update.update("birthday", u.getBirthday());
            mongoDB_Superapp.updateFirst(query, update, "users");

        });
    }

    /**
     * *************************** Report
     * *******************************************
     */
//    public boolean insertUserSpamReporter(String reporter, String reported, int reportType) {
//        try {
//            String sql = "INSERT INTO user_spam_report (reporter, reported, reportType, reportTime)"
//                    + " VALUES (:reporter, :reported, :reportType, now())";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reporter", reporter);
//            paramMap.put("reported", reported);
//            paramMap.put("reportType", reportType);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("Insert userSpamReport error:" + e.getMessage(), e);
//        }
//        return false;
//    }

//    public boolean delReport(String reported) {
//        try {
//            String sql = "DELETE FROM user_spam_report WHERE reported= :reported AND (reportType= 1 OR reportType = 2 ) ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("Insert userSpamReport error:" + e.getMessage(), e);
//        }
//        return false;
//    }

//    public boolean delJuggle(String reported) {
//        try {
//            String sql = "DELETE FROM user_spam_report WHERE reported= :reported AND reportType= 3  ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("Insert userSpamReport error:" + e.getMessage(), e);
//        }
//        return false;
//    }

//    public int countByReportType(String reported, int reportType) {
//        try {
//            String sql = "SELECT count(*) from user_spam_report WHERE reported = :reported AND reportType = :reportType";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//            paramMap.put("reportType", reportType);
//
//            return superappJdbcTemplate.queryForObject(sql, paramMap, Integer.class);
//        } catch (Exception ex) {
//            logger.error("Insert countReportByUser error:" + ex.getMessage(), ex);
//        }
//
//        return 0;
//    }

//    public int countJuggleNumber(String reported) {
//        try {
//            String sql = "SELECT count(*) from user_spam_report WHERE reported = :reported AND reportType = 3 AND reportTime > DATE_ADD(CURDATE(), INTERVAL -15 DAY ) ";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            return superappJdbcTemplate.queryForObject(sql, paramMap, Integer.class);
//        } catch (Exception ex) {
//            logger.error("Insert countReportByUser error:" + ex.getMessage(), ex);
//        }
//
//        return 0;
//    }

//    public int countNotJuggleNumber(String reported, int reportType) {
//        try {
//            String sql = "SELECT count(*) from user_spam_report WHERE reported = :reported AND reportType = "
//                    + reportType + " AND reportTime > DATE_ADD(CURDATE(), INTERVAL -30 DAY ) ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            return superappJdbcTemplate.queryForObject(sql, paramMap, Integer.class);
//        } catch (Exception ex) {
//            logger.error("Insert countReportByUser error:" + ex.getMessage(), ex);
//        }
//
//        return 0;
//    }
//
//	public boolean insertUserBlockLevel(String reported, int level) {
//		String begin_endDate = ", DATE_ADD(curdate(), INTERVAL " + config.getUserSpam10year() + " ) )";
//
//		switch (level) {
//		case 1:
//			begin_endDate = ", DATE_ADD( now() , INTERVAL " + config.getUserSpam1hour() + " ))";
//			break;
//		case 2:
//			begin_endDate = ", DATE_ADD( now(),INTERVAL " + config.getUserSpam1day() + " ))";
//			break;
//		case 7:
//			begin_endDate = ", DATE_ADD(now(),INTERVAL " + config.getUserSpam7day() + " ))";
//			break;
//		case 10:
//			break;
//
//		default:
//			break;
//		}
//
//		try {
//			String sql = "INSERT INTO user_block_level (user, level, beginTime, endTime)"
//					+ " VALUES (:user, :level, now() " + begin_endDate;
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("user", reported);
//			paramMap.put("level", level);
//
//			superappJdbcTemplate.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error("Insert userSpamReport error:" + e.getMessage(), e);
//		}
//		return false;
//	}
//
//	public boolean updateUserBlockLevel(String reported, int level) {
//
//		String begin_endDate = ", beginTime = now(), endTime = DATE_ADD(curdate(), INTERVAL "
//				+ config.getUserSpam10year() + " ) ";
//		switch (level) {
//		case 1:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam1hour()
//					+ " ) ";
//			break;
//		case 2:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam1day()
//					+ " ) ";
//			break;
//		case 7:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam7day()
//					+ " ) ";
//			break;
//		case 10:
//			break;
//
//		default:
//			break;
//		}
//
//		try {
//			String sql = "UPDATE user_block_level " + " SET level = :level " + begin_endDate + " WHERE user = :user";
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("user", reported);
//			paramMap.put("level", level);
//
//			superappJdbcTemplate.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error("Insert userSpamReport error:" + e.getMessage(), e);
//		}
//		return false;
//	}
//
//	public UserBlockLevel getUserLevel(String reported) {
//		try {
//			String sql = "SELECT user,level,beginTime,endTime from user_block_level WHERE user = :user limit 0,1";
//
//			SqlParameterSource nameParameterSource = new MapSqlParameterSource("user", reported);
//
//			List<UserBlockLevel> rs = superappJdbcTemplate.query(sql, nameParameterSource, new RowMapper<UserBlockLevel>() {
//
//				@Override
//				public UserBlockLevel mapRow(ResultSet rs, int rowNum) throws SQLException {
//
//					UserBlockLevel userBlockLevel = new UserBlockLevel();
//					userBlockLevel.setUser(rs.getString("user"));
//					userBlockLevel.setLevel(rs.getInt("level"));
//					userBlockLevel.setBeginTime(rs.getTimestamp("beginTime"));
//					userBlockLevel.setEndTime(rs.getTimestamp("endTime"));
//					return userBlockLevel;
//				}
//			});
//			if (rs.size() > 0) {
//				return rs.get(0);
//			}
//		} catch (Exception ex) {
//			logger.error("Exception getUserLevel error:" + ex.getMessage(), ex);
//		}
//
//		return null;
//	}

    // public boolean insertUserSpamLog(String reporter, String reported, int
    // reportType) {
    // try {
    // String sql = "INSERT INTO user_spam_log (reporter, reported, reportType,
    // beginTime, endTime)"
    // + " VALUES (:reporter, :reported, :reportType, now(), now())";
    // Map<String, Object> paramMap = new HashMap<String, Object>();
    // paramMap.put("reporter", reporter);
    // paramMap.put("reported", reported);
    // paramMap.put("reportType", reportType);
    //
    // superappJdbcTemplateDt.update(sql, paramMap);
    // return true;
    // } catch (Exception e) {
    // logger.error("Insert userSpamReport error:" + e.getMessage(), e);
    // }
    // return false;
    // }
    // ================================= make friend ======================
//    public boolean delMakeFriendReport(String reported) {
//        try {
//            String sql = "DELETE FROM user_makefriend_report WHERE reported= :reported AND (reportType= 1 OR reportType = 2 ) ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("Insert user_makefriend_report error:" + e.getMessage(), e);
//        }
//        return false;
//    }

//    public boolean insertMakeFriendReporter(String reporter, String reported, int reportType) {
//        try {
//            String sql = "INSERT INTO user_makefriend_report (reporter, reported, reportType, reportTime)"
//                    + " VALUES (:reporter, :reported, :reportType, now())";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reporter", reporter);
//            paramMap.put("reported", reported);
//            paramMap.put("reportType", reportType);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("insertMakeFriendReporter error:" + e.getMessage(), e);
//        }
//        return false;
//    }

//    public int countMakeFriendNotJuggleNumber(String reported) {
//        try {
//            String sql = "SELECT count(*) from user_makefriend_report WHERE reported = :reported AND reportType <> 3 AND reportTime > DATE_ADD(CURDATE(), INTERVAL -30 DAY ) ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            return superappJdbcTemplate.queryForObject(sql, paramMap, Integer.class);
//        } catch (Exception ex) {
//            logger.error("countMakeFriendNotJuggleNumber error:" + ex.getMessage(), ex);
//        }
//
//        return 0;
//    }

//    public int countMakeFriendJuggleNumber(String reported) {
//        try {
//            String sql = "SELECT count(*) from user_makefriend_report WHERE reported = :reported AND reportType = 3 AND reportTime > DATE_ADD(CURDATE(), INTERVAL -15 DAY ) ";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            return superappJdbcTemplate.queryForObject(sql, paramMap, Integer.class);
//        } catch (Exception ex) {
//            logger.error("countMakeFriendJuggleNumber error:" + ex.getMessage(), ex);
//        }
//
//        return 0;
//    }

//    public boolean delMakeFriendJuggle(String reported) {
//        try {
//            String sql = "DELETE FROM user_makefriend_report WHERE reported= :reported AND reportType= 3  ";
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("reported", reported);
//
//            superappJdbcTemplate.update(sql, paramMap);
//            return true;
//        } catch (Exception e) {
//            logger.error("delMakeFriendJuggle:" + e.getMessage(), e);
//        }
//        return false;
//    }

//	public boolean insertMakeFriendBlockLevel(String reported, int level) {
//		String begin_endDate = ", DATE_ADD(curdate(), INTERVAL " + config.getUserSpam10year() + " ) )";
//		switch (level) {
//		case 1:
//			begin_endDate = ", DATE_ADD(now(),INTERVAL " + config.getUserSpam1hour() + " ))";
//			break;
//		case 2:
//			begin_endDate = ", DATE_ADD(now(),INTERVAL " + config.getUserSpam1day() + " ))";
//			break;
//		case 7:
//			begin_endDate = ", DATE_ADD(now(),INTERVAL " + config.getUserSpam7day() + " ))";
//			break;
//		case 10:
//			break;
//
//		default:
//			break;
//		}
//
//		try {
//			String sql = "INSERT INTO user_makefriend_blocklevel (user, level, beginTime, endTime)"
//					+ " VALUES (:user, :level, now() " + begin_endDate;
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("user", reported);
//			paramMap.put("level", level);
//
//			superappJdbcTemplate.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error("insertMakeFriendBlockLevel error:" + e.getMessage(), e);
//		}
//		return false;
//	}
//
//	public boolean updateMakeFriendBlockLevel(String reported, int level) {
//
//		String begin_endDate = ", beginTime = now(), endTime = DATE_ADD(curdate(), INTERVAL "
//				+ config.getUserSpam10year() + " ) ";
//		switch (level) {
//		case 1:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam1hour()
//					+ " ) ";
//			break;
//		case 2:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam1day()
//					+ " ) ";
//			break;
//		case 7:
//			begin_endDate = ", beginTime = now(), endTime = DATE_ADD(now(),INTERVAL " + config.getUserSpam7day()
//					+ " ) ";
//			break;
//		case 10:
//			break;
//
//		default:
//			break;
//		}
//
//		try {
//			String sql = "UPDATE user_makefriend_blocklevel " + " SET level = :level " + begin_endDate
//					+ " WHERE user = :user";
//			Map<String, Object> paramMap = new HashMap<String, Object>();
//			paramMap.put("user", reported);
//			paramMap.put("level", level);
//
//			superappJdbcTemplate.update(sql, paramMap);
//			return true;
//		} catch (Exception e) {
//			logger.error("UPDATE user_makefriend_blocklevel error:" + e.getMessage(), e);
//		}
//		return false;
//	}

//    public UserBlockLevel getMakeFriendLevel(String reported) {
//        try {
//            String sql = "SELECT user,level,beginTime,endTime from user_makefriend_blocklevel WHERE user = :user limit 0,1";
//
//            SqlParameterSource nameParameterSource = new MapSqlParameterSource("user", reported);
//
//            List<UserBlockLevel> rs = superappJdbcTemplate.query(sql, nameParameterSource, new RowMapper<UserBlockLevel>() {
//
//                @Override
//                public UserBlockLevel mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    UserBlockLevel userBlockLevel = new UserBlockLevel();
//                    userBlockLevel.setUser(rs.getString("user"));
//                    userBlockLevel.setLevel(rs.getInt("level"));
//                    userBlockLevel.setBeginTime(rs.getTimestamp("beginTime"));
//                    userBlockLevel.setEndTime(rs.getTimestamp("endTime"));
//                    return userBlockLevel;
//                }
//            });
//            if (rs.size() > 0) {
//                return rs.get(0);
//            }
//        } catch (Exception ex) {
//            logger.error("Exception user_makefriend_blocklevel error:" + ex.getMessage(), ex);
//        }
//
//        return null;
//    }

//    public boolean checkLogExists(String reporter, String reported) {
//        try {
//            String sql = "SELECT count(*) AS total FROM user_spam_report  WHERE reportTime >= DATE_FORMAT(NOW(),'%Y-%m-%d 00:00:00') "
//                    + " AND reportTime <= DATE_FORMAT(NOW(),'%Y-%m-%d 23:59:59') " + " AND reporter = :reporter "
//                    + " AND reported = :reported " + " LIMIT 0,1 ";
//
//            Map<String, String> valuesMap = new HashMap<String, String>();
//            valuesMap.put("reporter", reporter);
//            valuesMap.put("reported", reported);
//            List<Integer> rs = superappJdbcTemplate.query(sql, valuesMap, new RowMapper<Integer>() {
//                @Override
//                public Integer mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    return rs.getInt("total");
//                }
//            });
//            if (rs.get(0) > 0) {
//                return true;
//            }
//        } catch (Exception ex) {
//            logger.error("Exception user_makefriend_blocklevel error:" + ex.getMessage(), ex);
//        }
//
//        return false;
//    }
    public boolean insertUserSettings(String username, int setting) {

        try {
            String sqlCMD = "INSERT INTO users_settings (username, hidden_strangle_history) VALUES (:username, :setting) ";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", username);
            paramMap.put("setting", setting);

            superappJdbcTemplate.update(sqlCMD, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("insertUserSettings|msisdn=" + username + "|" + e.getMessage(), e);
        }
        return false;
    }

    public boolean updateUserSettings(String username, int setting) {

        try {
            String sqlCMD = "UPDATE users_settings SET hidden_strangle_history = :setting WHERE username = :username ";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", username);
            paramMap.put("setting", setting);

            superappJdbcTemplate.update(sqlCMD, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("updateUserSettings|msisdn=" + username + "|" + e.getMessage(), e);
        }
        return false;
    }

//    public UserInfo getUserSetting(String username) {
//
//        try {
//            String sqlCMD = "SELECT hidden_strangle_history FROM users_settings WHERE username = :username ";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("username", username);
//
//            List<UserInfo> rs = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<UserInfo>() {
//
//                @Override
//                public UserInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    UserInfo userInfo = new UserInfo();
//                    userInfo.setHideStrangleHistory(rs.getInt("hidden_strangle_history"));
//                    return userInfo;
//                }
//            });
//            if (CollectionUtils.isNotEmpty(rs)) {
//                return rs.get(0);
//            }
//        } catch (Exception e) {
//            logger.error("checkUserSettings|msisdn=" + username + "|" + e.getMessage(), e);
//        }
//        return null;
//    }

    public boolean checkUserSettings(String username) {

        try {
            String sqlCMD = "SELECT username FROM users_settings WHERE username = :username ";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", username);

            List<String> rs = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<String>() {

                @Override
                public String mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return rs.getString("username");
                }
            });
            if (CollectionUtils.isNotEmpty(rs)) {
                return true;
            }
        } catch (Exception e) {
            logger.error("checkUserSettings|msisdn=" + username + "|" + e.getMessage(), e);
        }
        return false;
    }

//    public int getAutoSmsConvert(String username) {
//
//        try {
//            String sqlCMD = "SELECT auto_convert_sms FROM users_settings WHERE username = :username ";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("username", username);
//
//            List<Integer> rs = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<Integer>() {
//
//                @Override
//                public Integer mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    return rs.getInt("auto_convert_sms");
//                }
//            });
//            if (CollectionUtils.isNotEmpty(rs)) {
//                return rs.get(0);
//            }
//        } catch (Exception e) {
//            logger.error("checkUserSettings|msisdn=" + username + "|" + e.getMessage(), e);
//        }
//        return 0;
//    }

    public boolean updateMsisdnUserSettings(String username, int type) {

        try {
            String sqlCMD = "UPDATE users_settings SET auto_convert_sms = :type WHERE username = :username ";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", username);
            paramMap.put("type", type);

            superappJdbcTemplate.update(sqlCMD, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("updateUserSettings False|msisdn=" + username + "|" + e.getMessage(), e);
        }
        return false;
    }

    public boolean insertMsisdnUserSettings(String msisdn, int type) {
        try {
            String sqlCMD = "INSERT INTO users_settings (username, auto_convert_sms) VALUES (:username, :type) ";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", msisdn);
            paramMap.put("type", type);

            superappJdbcTemplate.update(sqlCMD, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("insertUserSettings|msisdn=" + msisdn + "|" + e.getMessage(), e);
        }
        return false;
    }

    ///////////////////////

//    public UsersAvno checkVNumberAvailable(String msisdn, String virtualNumber) {
//        try {
//            String sqlCMD = "SELECT * FROM users_avno WHERE virtual_number = :vnumber AND status IN (0, 1, -3)";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("vnumber", virtualNumber);
//
//            List<UsersAvno> list = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<UsersAvno>() {
//
//                @Override
//                public UsersAvno mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    UsersAvno avno = new UsersAvno();
//                    avno.setVirtualNumber(rs.getString("virtual_number"));
//                    avno.setUsername(rs.getString("username"));
//                    avno.setStatus(rs.getInt("status"));
//
//                    return avno;
//                }
//            });
//
//            if (CollectionUtils.isNotEmpty(list)) {
//                return list.get(0);
//            }
//        } catch (Exception e) {
//            logger.error("checkVNumberAvailable|msisdn=" + msisdn + "|" + e.getMessage(), e);
//        }
//        return null;
//    }

//    public boolean registerVNumber2MSISDN(String msisdn, String virtualNumber, long changeLogId, int status)
//            throws Exception {
//
//        String sqlCMD = "UPDATE users_avno SET username=:username, status=:status, start_date=NOW(), last_active=NOW(), act_status='00', end_date=NULL, change_log_id=:changeLogId "
//                + "WHERE virtual_number = :vnumber";
//
//        Map<String, Object> paramMap = new HashMap<String, Object>();
//        paramMap.put("username", msisdn);
//        paramMap.put("vnumber", virtualNumber);
//        paramMap.put("changeLogId", changeLogId);
//        paramMap.put("status", status);
//
//        SqlParameterSource nameParameterSource = new MapSqlParameterSource(paramMap);
//        superappJdbcTemplate.update(sqlCMD, nameParameterSource);
//        return true;
//
//    }

//    public VirtualNumber getVitualNumber(String msisdn) {
//        List<VirtualNumber> list = new ArrayList<>();
//        try {
//            String sqlCMD = "SELECT username, virtual_number, status FROM users_avno WHERE username = :msisdn AND  status IN (1, -3)";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("msisdn", msisdn);
//
//            list = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<VirtualNumber>() {
//
//                @Override
//                public VirtualNumber mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    VirtualNumber v = new VirtualNumber();
//                    v.setVirtualNumber(rs.getString("virtual_number"));
//                    v.setUsername(rs.getString("username"));
//                    v.setStatus(rs.getInt("status"));
//                    return v;
//                }
//            });
//        } catch (Exception e) {
//            logger.error("getVitualNumber|msisdn=" + msisdn + "|" + e.getMessage(), e);
//        }
//        return CollectionUtils.isEmpty(list) ? null : list.get(0);
//    }

//    /**
//     * AVNOs
//     *
//     * @param msisdn
//     * @param page   [1,...]
//     * @param size
//     * @return
//     */
//    public List<VirtualNumber> getListVitualNumber(String msisdn, int page, int size) {
//        List<VirtualNumber> list = new ArrayList<>();
//        try {
//            String sqlCMD = "SELECT virtual_number FROM users_avno WHERE status = 0 limit :offset,:size";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("offset", size * (page - 1));
//            paramMap.put("size", size);
//
//            list = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<VirtualNumber>() {
//
//                @Override
//                public VirtualNumber mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    VirtualNumber v = new VirtualNumber();
//                    String number = rs.getString("virtual_number");
//                    v.setVirtualNumber(ReengUtils.formatMsisdnWithCountryCode(number));
//                    return v;
//                }
//            });
//        } catch (Exception e) {
//            logger.error("getListVitualNumber|msisdn=" + msisdn + "|" + e.getMessage(), e);
//        }
//        return list;
//    }

//    /**
//     * @param msisdn
//     * @param virtualNumber
//     * @param page          [1,...]
//     * @param size
//     * @return
//     */
//    public List<VirtualNumber> searchVitualNumber(String msisdn, String virtualNumber, int page, int size) {
//        List<VirtualNumber> list = new ArrayList<>();
//        try {
//            String sqlCMD = "SELECT virtual_number FROM users_avno WHERE status = 0 AND virtual_number LIKE :vnumber limit :offset,:size";
//
//            Map<String, Object> paramMap = new HashMap<String, Object>();
//            paramMap.put("vnumber", "%" + virtualNumber + "%");
//            paramMap.put("offset", size * (page - 1));
//            paramMap.put("size", size);
//
//            list = superappJdbcTemplate.query(sqlCMD, paramMap, new RowMapper<VirtualNumber>() {
//
//                @Override
//                public VirtualNumber mapRow(ResultSet rs, int rowNum) throws SQLException {
//                    VirtualNumber v = new VirtualNumber();
//                    v.setVirtualNumber(rs.getString("virtual_number"));
//                    return v;
//                }
//            });
//        } catch (Exception e) {
//            logger.error("searchVitualNumber|msisdn=" + msisdn + "|" + e.getMessage(), e);
//        }
//        return list;
//    }

    public User getUserInfo(String msisdn, String otp) {
        String SQL = "SELECT * FROM users WHERE username = :username AND password = :password";
        try {
            List<User> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", msisdn)
                    .addValue("password", otp), new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet resultSet, int i) throws SQLException {
                    User user = new User();
                    user.setUsername(resultSet.getString("username"));
                    user.setPassword(resultSet.getString("password"));
                    user.setToken(resultSet.getString("token"));
                    return user;
                }
            });
            if (list.size() > 0) {
                logger.info("getUserInfo|Username|" + list.get(0).getUsername() + "|Password|" + list.get(0).getPassword() + "|Token|" + list.get(0).getToken());
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getUserInfo|Msisdn|" + msisdn + "|Password|" + otp + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int insertUserFeedback(String msisdn, String content, String images, String clientType, String revision, String versionApp, String deviceOS, String deviceName) {
        String SQL = "INSERT INTO user_feedback (msisdn, clientType, revision, version_app, content, images, device_os, device_name)" +
                " VALUES (:msisdn, :clientType, :revision, :version_app, :content, :images, :device_os, :device_name) ";
        try {
            int result = cmsJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn)
                    .addValue("clientType", clientType)
                    .addValue("revision", revision)
                    .addValue("version_app", versionApp)
                    .addValue("content", content)
                    .addValue("images", images)
                    .addValue("device_os", deviceOS)
                    .addValue("device_name", deviceName));
            return result;
        } catch (Exception e) {
            logger.error("");
        }
        return 0;
    }
}
