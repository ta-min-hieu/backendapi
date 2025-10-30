package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Log4j2
@Repository
public class UsersLumicareDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public boolean insertNewUserLumicare(UsersLumicare user) {
        try {
            String sql = "INSERT INTO users_lumicare " +
                    "(username, password, token, active, name, client_type, gender, birthday, revision, app_version, os_version, `domain`, device_name, active_count, device_id, language_code, country_code, note) " +
                    "VALUES(:username, :password, :token, :active, :name, :client_type, :gender, :birthday, :revision, :app_version, :os_version, :domain, :device_name, :active_count, :device_id, :language_code, :country_code, :note)";

            Map<String, Object> paramMap = setMapParam(user);

            int rs = superappJdbcTemplate.update(sql, paramMap);

            if (rs <= 0) {
                log.error("Insert user lumicare error| user: {}", user);
                return false;
            }

            log.info("Insert user lumicare success| user: {}", user);
            return true;
        } catch (Exception e) {
            log.error("Insert user lumicare error| user: {}, error: {}", user, e.getMessage(), e);
        }
        return false;
    }

    public boolean updateUserLumicare(UsersLumicare user) {
        try {
            String sql = "UPDATE users_lumicare " +
                    "SET password=:password, token=:token, active=:active, name=:name, client_type=:client_type, gender=:gender, " +
                    "birthday=:birthday, revision=:revision, app_version=:app_version, os_version=:os_version, `domain`=:domain, " +
                    "device_name=:device_name, active_count=:active_count, device_id=:device_id, language_code=:language_code, country_code=:country_code, note=:note " +
                    "WHERE username=:username";

            Map<String, Object> paramMap = setMapParam(user);

            int rs = superappJdbcTemplate.update(sql, paramMap);

            if (rs <= 0) {
                log.error("Update user lumicare error| user: {}", user);
                return false;
            }

            log.info("Update user lumicare success| user: {}", user);
            return true;
        } catch (Exception e) {
            log.error("Update user lumicare error| user: {}, error: {}", user, e.getMessage(), e);
        }
        return false;
    }

    public boolean updatePushId(String username, String pushId) {
        try {
            String sql = "UPDATE users_lumicare SET push_id=:push_id WHERE username=:username";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", username);
            paramMap.put("push_id", pushId);

            int rs = superappJdbcTemplate.update(sql, paramMap);

            if (rs <= 0) {
                log.error("username: {}, pushId: {}", username, pushId);
                return false;
            }

            log.info("success| username: {}, pushId: {}", username, pushId);
            return true;
        } catch (Exception e) {
            log.error("username: {}, pushId: {}, error: {}", username, pushId, e.getMessage(), e);
        }
        return false;
    }

    private Map<String, Object> setMapParam(UsersLumicare user) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("username", user.getUsername());
        paramMap.put("password", user.getPassword());
        paramMap.put("token", user.getToken());
        paramMap.put("active", user.getActive());
        paramMap.put("name", user.getName());
        paramMap.put("client_type", user.getClientType());
        paramMap.put("gender", user.getGender());
        paramMap.put("birthday", user.getBirthday());
        paramMap.put("revision", user.getRevision());
        paramMap.put("app_version", user.getAppVersion());
        paramMap.put("os_version", user.getOsVersion());
        paramMap.put("domain", user.getDomain());
        paramMap.put("device_name", user.getDeviceName());
        paramMap.put("active_count", user.getActiveCount());
        paramMap.put("device_id", user.getDeviceId());
        paramMap.put("language_code", user.getLanguageCode());
        paramMap.put("country_code", user.getCountryCode());
        paramMap.put("note", user.getNote());

        return paramMap;
    }
}
