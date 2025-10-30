package com.ringme.superapp.api.feature.luckywheel.dao;

import com.google.gson.Gson;
import com.ringme.superapp.api.feature.luckywheel.dao.model.UserMission;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserMissionDao {
    private static final Logger logger = LogManager.getLogger(UserMissionDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public UserMission getUserMissionInfo(String msisdn) {
        try {
            String sql = "SELECT * FROM tbl_user_mission WHERE msisdn = :msisdn ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);

            List<UserMission> list = superappJdbcTemplate.query(sql, params, new RowMapper<UserMission>() {
                public UserMission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    UserMission info = UserMission.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .value(rs.getInt("value"))
                            .date(rs.getDate("date"))
                            .build();
                    return info;
                }
            });
            if (CollectionUtils.isNotEmpty(list))
                return list.get(0);

        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public int updateTurnFreeUserMissionInfo(String msisdn, Integer value) {
        try {
            String sql = "UPDATE tbl_user_mission SET value = :value WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("value", value);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int updateValueNewDay(Long id, Integer value, Date date) {
        try {
            String sql = "UPDATE tbl_user_mission SET value = :value, date = :date WHERE id = :id";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("id", id);
            params.put("value", value);
            params.put("date", date);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public boolean createUserMissionInfo (String msisdn) {
        try {
            String SQL = "INSERT INTO tbl_user_mission (msisdn, value, date) VALUES (:msisdn, :value, :date)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("value", 0);
            paramMap.put("date", new Date());
            superappJdbcTemplate.update(SQL, paramMap);

            return true;
        } catch (Exception e) {
            logger.info("Failed to createUserMissionInfo |Data|" + new Gson().toJson(msisdn) + "|Exception|" + e.getMessage(), e);
            return false;
        }
    }
}
