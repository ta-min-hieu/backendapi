package com.ringme.superapp.api.dao.mysql;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.PackageDescription;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UserSubscription;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.StringUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

@Repository
public class UsersDao {

    private static final Logger logger = LogManager.getLogger(UsersDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate cmsJdbcTemplate;
    @Autowired
    private AppConfig config;

    public static final ThreadLocal<SimpleDateFormat> getFormatDDmmYYYY = new ThreadLocal<SimpleDateFormat>() {
        @Override
        protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat("dd/MM/yyyy");
        }
    };

    // ==================== SELECT ====================
    public User getActiveUser(String username) {

        try {
            // normalize
            username = ReengUtils.formatTel2AccountId(username);

            String sqlCMD = "SELECT username, token, name, status, active, revision, client_type"
                    + " , gender, last_avatar, birthday, notification_view, country_code, language_code "
                    + " FROM users WHERE username = :username AND active = 1";

            SqlParameterSource nameParameterSource = new MapSqlParameterSource("username", username);

            List<User> lUsers = superappJdbcTemplate.query(sqlCMD, nameParameterSource, new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                    User user = new User();
                    user.setUsername(rs.getString("username"));
                    user.setToken(rs.getString("token"));
                    user.setStatus(rs.getString("status"));
                    user.setName(rs.getString("name"));
                    user.setActive(rs.getInt("active"));
                    user.setGender(rs.getInt("gender"));
                    user.setRevision(rs.getString("revision"));
                    user.setClient_type(rs.getString("client_type"));
                    if (rs.getObject("notification_view") != null) {
                        user.setNotification_view(rs.getInt("notification_view"));
                    } else {
                        user.setNotification_view(0);
                    }
                    user.setLanguageCode(rs.getString("language_code"));
                    user.setCountryCode(rs.getString("country_code"));
                    if (rs.getObject("last_avatar") != null) {
                        user.setLavatar(String.valueOf(rs.getLong("last_avatar")));
                    } else {
                        user.setLavatar(null);
                    }

                    if (rs.getDate("birthday") != null) {
                        user.setBirthday(rs.getDate("birthday"));
                    }
                    return user;
                }
            });
            if (lUsers != null && lUsers.size() > 0) {
                return lUsers.get(0);
            }
        } catch (EmptyResultDataAccessException ee) {
            logger.debug(username + "is not chat user", ee);
        } catch (Exception e) {
            logger.error("User not found " + username, e);
        }
        return null;

    }

    public User getNotDeactiveUser(String username) {
        try {
            // normalize
            username = ReengUtils.formatTel2AccountId(username);

            String sqlCMD = "SELECT username, token, name, status, active "
                    + " , gender, last_avatar, birthday, notification_view, "
                    + "newuser_notification, client_type, country_code, language_code, permission "
                    + " FROM users WHERE username = :username AND active < 2";

            SqlParameterSource nameParameterSource = new MapSqlParameterSource("username", username);

            List<User> lUsers = (List<User>) superappJdbcTemplate.query(sqlCMD, nameParameterSource, new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                    User user = new User();
                    user.setUsername(rs.getString("username"));
                    user.setToken(rs.getString("token"));
                    user.setStatus(rs.getString("status"));
                    user.setName(rs.getString("name"));
                    user.setActive(rs.getInt("active"));
                    user.setGender(rs.getInt("gender"));
                    user.setNotification_view(rs.getInt("notification_view"));
                    user.setNewuser_notification(rs.getInt("newuser_notification"));
                    user.setClient_type(rs.getString("client_type"));
                    user.setLanguageCode(rs.getString("language_code"));
                    user.setCountryCode(rs.getString("country_code"));
                    user.setPermission(rs.getInt("permission"));
                    if (rs.getObject("last_avatar") != null) {
                        user.setLavatar(String.valueOf(rs.getLong("last_avatar")));
                    } else {
                        user.setLavatar("");
                    }

                    if (rs.getDate("birthday") != null) {
                        user.setBirthday((rs.getDate("birthday")));
                    }
                    return user;
                }
            });
            if (lUsers != null && lUsers.size() > 0) {
                return lUsers.get(0);
            }
        } catch (EmptyResultDataAccessException ee) {
            logger.debug(username + "is not chat user", ee);
        } catch (Exception e) {
            logger.error("User not found " + username, e);
        }
        return null;
    }

    public List<User> getListUserInfo(Collection<String> lsCtMsisdn) {
        List<User> lsUser = new ArrayList<User>();
        try {
            if (lsCtMsisdn == null || lsCtMsisdn.size() == 0) {
                return lsUser;
            }

            String sqlCMD = "SELECT username, name, status, active, gender, last_avatar, last_seen, birthday, permission FROM users "
                    + "WHERE username IN (:lsCtMsisdn) AND active > 0";

            SqlParameterSource nameParameterSource = new MapSqlParameterSource("lsCtMsisdn", lsCtMsisdn);

            lsUser = superappJdbcTemplate.query(sqlCMD, nameParameterSource, new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                    User user = new User();
                    user.setUsername(rs.getString(ReengConstant.USER_NAME));

                    user.setStatus(rs.getString(ReengConstant.STATUS));
                    user.setName(rs.getString(ReengConstant.NAME));
                    //
                    user.setActive(rs.getInt(ReengConstant.ACTIVE));
                    user.setGender(rs.getInt(ReengConstant.GENDER));

                    if (rs.getObject("last_avatar") != null) {
                        user.setLavatar(String.valueOf(rs.getLong("last_avatar")));
                    } else {
                        user.setLavatar("");
                    }

                    if (rs.getDate("birthday") != null) {
                        user.setBirthday((rs.getDate("birthday")));
                    }

                    user.setPermission(rs.getInt("permission"));
                    //
                    return user;
                }
            });

        } catch (Exception e) {
            logger.error("getListUserInfo error - contacts: " + lsCtMsisdn, e);
        }
        return lsUser;
    }

    public List<String> getListActiveMsisdn(Collection<String> lsCtMsisdn) {
        List<String> lsUser = new ArrayList<String>();
        try {
            if (lsCtMsisdn == null || lsCtMsisdn.size() == 0) {
                return lsUser;
            }

            String sqlCMD = "SELECT username FROM users " //
                    + "WHERE username IN (:lsCtMsisdn) AND active in (1,2)";

            SqlParameterSource nameParameterSource = new MapSqlParameterSource("lsCtMsisdn", lsCtMsisdn);

            lsUser = superappJdbcTemplate.query(sqlCMD, nameParameterSource, new RowMapper<String>() {
                @Override
                public String mapRow(ResultSet rs, int rowNum) throws SQLException {

                    return rs.getString(ReengConstant.USER_NAME);
                }
            });

        } catch (Exception e) {
            logger.error("getListUserInfo error - contacts: " + lsCtMsisdn, e);
        }
        return lsUser;
    }

    public UserSubscription getSubVip(String username, Integer subId) {
        UserSubscription userSubscription = null;
        try {

            String sql = "select users_username, sub_id from user_subscription where users_username=:users_username "
                    + "and status = 1 and sub_id = :subId limit 0,1";
            // SqlParameterSource nameParameterSource = new
            // MapSqlParameterSource("users_username", username);
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("users_username", username);
            map.put("subId", subId);
            List<UserSubscription> listUser = superappJdbcTemplate.query(sql, map, new RowMapper<UserSubscription>() {
                @Override
                public UserSubscription mapRow(ResultSet rs, int rowNum) throws SQLException {
                    UserSubscription user = new UserSubscription();
                    user.setUsers_username(rs.getString("users_username"));
                    user.setSub_id(rs.getInt("sub_id"));
                    return user;
                }
            });
            if (CollectionUtils.isNotEmpty(listUser)) {
                return listUser.get(0);
            }
        } catch (Exception e) {
            logger.error("checkExistedUserSubscription fail", e);
        }
        return userSubscription;
    }

    public PackageDescription getPackageDescription(Integer packageId, String languageCode) {
        PackageDescription packageDescription = null;
        try {
            String sql = "select description from package_description where package_id =:packageId "
                    + "and (language_code = :languageCode or language_code = 'EN') ";
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("packageId", packageId);
            map.put("languageCode", languageCode);
            List<PackageDescription> listPackage = superappJdbcTemplate.query(sql, map, new RowMapper<PackageDescription>() {
                @Override
                public PackageDescription mapRow(ResultSet rs, int rowNum) throws SQLException {
                    PackageDescription packageDescription = new PackageDescription();
                    packageDescription.setDescription(rs.getString("description"));
                    return packageDescription;
                }
            });
            if (CollectionUtils.isNotEmpty(listPackage)) {
                packageDescription = listPackage.get(0);
            }
        } catch (Exception e) {
            logger.error("checkExistedUserSubscription fail", e);

        }
        return packageDescription;
    }

    //NOTE: Da review! do func chi goi khi genotp, detect msisdn nen khong chuyen qua microservice.
    public User getExistedUser(String username) {
        try {
            String sql = "select username, active, created_at, active_count from users where username=:username limit 0,1";
            SqlParameterSource nameParameterSource = new MapSqlParameterSource(ReengConstant.USER_NAME, username);

            List<User> users = superappJdbcTemplate.query(sql, nameParameterSource, new RowMapper<User>() {

                @Override
                public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                    User user = new User();
                    user.setUsername(rs.getString("username"));
                    user.setActive(rs.getInt("active"));
                    user.setCreated_at(rs.getDate("created_at"));
                    user.setActive_count(rs.getInt("active_count"));
                    return user;
                }
            });
            if (CollectionUtils.isNotEmpty(users)) {
                return users.get(0);
            } else {
                return null;
            }

        } catch (Exception e) {
            logger.error("getExistedUser fail", e);
            return null;
        }
    }

    public boolean insertNewUserV23(User user, int is_birthday_null) {
        try {
            // String sql = "INSERT INTO users (username, password, client_type,
            // revision,device_name,app_version,os_version, password_expired,
            // active, status, gender, country_code, uuid)"
            // + " VALUES (:username,
            // :password,:clientType,:revision,:device_name,:app_version,:os_version,
            // :password_expired, :active,:status, :gender, :country_code,
            // :uuid)";

            String sql = "INSERT INTO users (username, password, client_type, birthday, revision,device_name,app_version,os_version, password_expired, active, status, gender, country_code, is_birthday_null)"
                    + " VALUES (:username, :password,:clientType,:birthday,:revision,:device_name,:app_version,:os_version, :password_expired, :active,:status, :gender, :country_code, :is_birthday_null)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("password", user.getPassword());
            paramMap.put("clientType", user.getClient_type());
            paramMap.put("birthday", user.getBirthday());
            paramMap.put("revision", user.getRevision());
            paramMap.put("device_name", user.getDeviceName());
            paramMap.put("app_version", user.getApp_version());
            paramMap.put("os_version", user.getOs_version());

            paramMap.put("password_expired", user.getPassword_expired());
            paramMap.put("username", user.getUsername());
            paramMap.put("active", user.getActive());
            paramMap.put("status", user.getStatus());
            paramMap.put("gender", user.getGender());
            paramMap.put("country_code", user.getCountryCode());
            paramMap.put("is_birthday_null", is_birthday_null);
            // paramMap.put("uuid", user.getUuid());//tam thoi comment
            superappJdbcTemplate.update(sql, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("Insert user error:" + e.getMessage(), e);
        }
        return false;
    }

    public boolean updateOTP4User(String username, String otp, Date otpExp, boolean relogin) {
        try {

            String sql = "UPDATE users SET password=:password, password_expired=:password_expired WHERE username=:username";
            if (relogin) {
                sql = "UPDATE users SET password=:password, password_expired=:password_expired, created_at = now() WHERE username=:username";
            }

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("password", otp);
            paramMap.put("username", username);
            paramMap.put("password_expired", otpExp);
            superappJdbcTemplate.update(sql, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("updateOTP4User|Msisdn|" + username + "|" + e.getMessage(), e);
            return false;
        }
    }

    public boolean updatePasswordWeb4User(String username, String passwordWeb) {
        try {
            String sql = "UPDATE users SET password_web=:password_web WHERE username=:username";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("password_web", passwordWeb);
            paramMap.put("username", username);
            int rs = superappJdbcTemplate.update(sql, paramMap);
            return rs != 0;
        } catch (Exception e) {
            logger.error("username: {}, error: {}", username, e.getMessage(), e);
            return false;
        }
    }

    public boolean updateUserInfo(String msisdn, String name, int gender, Date birthday, String facebookId, String passwordWeb) {

        try {
            StringBuilder sqlBd = new StringBuilder();
            sqlBd.append("UPDATE users SET ").append(ReengConstant.NAME).append("=:").append(ReengConstant.NAME)
                    .append(", ").append(ReengConstant.GENDER).append("=:").append(ReengConstant.GENDER)
                    .append(", ").append("password_web").append("=:").append("password_web")
//                    .append(", ")
//                    .append(ReengConstant.BIRTHDAY).append("=:").append(ReengConstant.BIRTHDAY)
                    .append(" WHERE ")
                    .append(ReengConstant.USER_NAME).append("=:").append(ReengConstant.USER_NAME);

            String udpateSql = sqlBd.toString();

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put(ReengConstant.USER_NAME, msisdn);
            paramMap.put(ReengConstant.NAME, StringUtils.escapeForXML(name));
            paramMap.put(ReengConstant.GENDER, gender);
            paramMap.put("password_web", passwordWeb);
//            paramMap.put(ReengConstant.BIRTHDAY, birthday);

            //
            if (!org.apache.commons.lang.StringUtils.isEmpty(facebookId)) {
                udpateSql = "UPDATE users SET " + " name = :name, " + " gender = :gender, "
//                        + " birthday = :birthday, "
                        + " facebook_id = :facebookId " + " WHERE username = :username ";
                paramMap.put("facebookId", facebookId);
            }

            superappJdbcTemplate.update(udpateSql, paramMap);

            return true;
        } catch (Exception e) {
            logger.error("Update UserInfo fail msisdn: " + msisdn + " name: " + name + " gender: " + gender
                    + " birthday: " + birthday, e);
            return false;
        }
    }

    public boolean updateUserStatus(String username, String status) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        try {
            String sqlUpdateUserConfig = "UPDATE users " + " SET status=:status  WHERE username = :username";

            paramMap.put("status", status);
            paramMap.put("username", username);
            superappJdbcTemplate.update(sqlUpdateUserConfig.toString(), paramMap);
            return true;
        } catch (Exception e) {
            logger.error("UpdateUserStatus|msisdn: " + username + "|status=" + status, e);
            return false;
        }
    }

    public boolean updateUserPermission(String username, String permission) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        try {
            String sqlUpdateUserConfig = "UPDATE users " + " SET permission=:permission  WHERE username = :username";
            ;
            paramMap.put("permission", permission);
            paramMap.put("username", username);
            superappJdbcTemplate.update(sqlUpdateUserConfig.toString(), paramMap);
            return true;
        } catch (Exception e) {
            logger.error("updateUserStatus msisdn: " + username, e);
            return false;
        }
    }

    public void updateAcviteCount(String username) {
        try {
            String sql = "update users set active_count = active_count + 1 where username=:username";
            Map<String, Object> paramap = new HashMap<String, Object>();
            paramap.put("username", username);
            superappJdbcTemplate.update(sql, paramap);
        } catch (Exception e) {
            logger.error("updateNumMgsSended" + e.getMessage(), e);

        }
    }

    public JsonArray getJsonUserSubscription_v23(String username, String countryCode, String client_type,
                                                 long revision) {
//		List<UserSubscription> lsUserSub = getAllUserSubscription_v21(username);

        JsonArray usArray = new JsonArray();

        JsonObject obj = new JsonObject();
        obj.addProperty(ReengConstant.JSON_USERSUB_CHAT_DOMAIN, config.getDomainXMPP());
        obj.addProperty(ReengConstant.JSON_USERSUB_FILE_DOMAIN, config.getDomainAPI());
        obj.addProperty("country", countryCode);
        obj.addProperty("ssl", "1");
        obj.addProperty(ReengConstant.JSON_USERSUB_DESC, "RINGME");

        usArray.add(obj);

        return usArray;
    }

    public String getSubIdByUserName(String username, int packId) {
        try {
            String sql = "select sub_id from user_subscription where users_username=:users_username AND sub_id=:sub_id  AND STATUS >0  ";
            SqlParameterSource nameParameterSource = new MapSqlParameterSource("users_username", username)
                    .addValue("sub_id", packId);
            List<Integer> users = superappJdbcTemplate.query(sql, nameParameterSource, new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return rs.getInt("sub_id");
                }
            });
            if (!CollectionUtils.isEmpty(users)) {
                return String.valueOf(users.get(0));
            }
        } catch (Exception e) {
            logger.error("checkExistedUserSubscription fail", e);

        }
        return null;
    }

    public int setBlockUser(String msisdn, int isBlock) {
        String sql;
        if (isBlock == 1) {
            sql = "UPDATE users SET active = 4, token = 'BLOCKSYS', password = 'BLOCKSYS' WHERE username = :username";
        } else {
            sql = "UPDATE users SET active = 0, token = 'BLOCKSYS', password = 'BLOCKSYS' WHERE username = :username";
        }
        SqlParameterSource nameParameterSource = new MapSqlParameterSource("username", msisdn);

        return superappJdbcTemplate.update(sql, nameParameterSource);

    }

    public List<User> getDailyActiveUsers(String date) {
        String SQL = "select  username,created_at from users where created_at >= :start_date and created_at <= :end_date " +
                "and country_code ='tl' and active in (1,2) order by created_at";
        try {
            List<User> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("start_date", date + " 00:00:00")
                    .addValue("end_date", date + " 23:59:59"), new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet resultSet, int i) throws SQLException {
                    User user = new User();
                    String date = resultSet.getString("created_at");
                    try {
                        Date date1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(date);
                        user.setCreated_at(date1);
                    } catch (ParseException e) {
                        throw new RuntimeException(e);
                    }

                    user.setUsername(resultSet.getString("username"));
                    return user;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            logger.error("getCountUser|exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public int deleteUser(String msisdn) {
        String SQL = "DELETE FROM users WHERE  username = :username";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("username", msisdn));
        } catch (Exception e) {
            logger.error("deleteUser|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public String getVersionInReview(int type) {

        String SQL = "SELECT value FROM app_settings WHERE name = 'IOS_VERSION_IN_REVIEW' ";
        if (type == 1) {
            SQL = "SELECT value FROM app_settings WHERE name = 'ANDROID_VERSION_IN_REVIEW' ";
        }
        return superappJdbcTemplate.query(SQL, resultSet -> {
            resultSet.next();
            return resultSet.getString("value");
        });
    }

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

    /////    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'reviewer:' + #msisdn")
    public boolean isReviewUser(String msisdn) {
        String SQL = "SELECT count(*) FROM tbl_reviewer where msisdn = :msisdn";
        try {
            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);

            Integer count = cmsJdbcTemplate.queryForObject(SQL, params, Integer.class);
            return (count != null && count > 0);
        } catch (Exception e) {
            logger.error("Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public long getCreatedTime(String msisdn) {
        String SQL = "SELECT created_at FROM users WHERE username = :username";
        try {
            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", msisdn), new RowMapper<String>() {
                @Nullable
                @Override
                public String mapRow(ResultSet resultSet, int i) throws SQLException {
                    String created_at = resultSet.getString("created_at");
                    return created_at;
                }
            });
            if (list.size() > 0) {
                Date date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(list.get(0));
                return date.getTime();
            }
        } catch (Exception e) {
            logger.error("getCreatedTime|Mssidn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return -1;
    }
}
