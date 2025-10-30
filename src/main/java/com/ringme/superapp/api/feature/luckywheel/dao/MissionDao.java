package com.ringme.superapp.api.feature.luckywheel.dao;

import com.ringme.superapp.api.feature.luckywheel.dao.model.Mission;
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
import java.util.HashMap;
import java.util.List;

@Repository
public class MissionDao {
    private static final Logger logger = LogManager.getLogger(MissionDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;


    public Mission getMissionInfo(Long id) {
        try {
            String sql = "SELECT * FROM tbl_mission WHERE id = :id AND is_active is true AND is_delete is false";

            HashMap<String, Object> params = new HashMap<>();
            params.put("id", id);

            List<Mission> list = superappJdbcTemplate.query(sql, params, new RowMapper<Mission>() {
                public Mission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Mission info = Mission.builder()
                            .id(rs.getLong("id"))
                            .nameCode(rs.getString("name_code"))
                            .name(rs.getString("name"))
                            .description(rs.getString("description"))
                            .typeMission(rs.getInt("type_mission"))
                            .valueReceived(rs.getInt("value_received"))
                            .typeValueReceived(rs.getString("type_value_received"))
                            .icon(rs.getString("icon"))
                            .deeplink(rs.getString("deeplink"))
                            .timeToAchieve(rs.getInt("time_to_achieve"))
                            .isActive(rs.getBoolean("is_active"))
                            .isDelete(rs.getBoolean("is_delete"))
                            .createdAt(rs.getDate("created_at"))
                            .updatedAt(rs.getDate("updated_at"))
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

    public List<Mission> getListMissionActive (Integer typeMission) {
        try {
            String sql = "SELECT * FROM tbl_mission WHERE is_active is true AND is_delete is false AND type_mission = :type_mission";

            HashMap<String, Object> params = new HashMap<>();
            params.put("type_mission", typeMission);

            return superappJdbcTemplate.query(sql, params, new RowMapper<Mission>() {
                public Mission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Mission info = Mission.builder()
                            .id(rs.getLong("id"))
                            .nameCode(rs.getString("name_code"))
                            .name(rs.getString("name"))
                            .description(rs.getString("description"))
                            .typeMission(rs.getInt("type_mission"))
                            .valueReceived(rs.getInt("value_received"))
                            .typeValueReceived(rs.getString("type_value_received"))
                            .timeToAchieve(rs.getInt("time_to_achieve"))
                            .icon(rs.getString("icon"))
                            .deeplink(rs.getString("deeplink"))
                            .isActive(rs.getBoolean("is_active"))
                            .isDelete(rs.getBoolean("is_delete"))
                            .createdAt(rs.getDate("created_at"))
                            .updatedAt(rs.getDate("updated_at"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public List<Mission> getListMission () {
        try {
            String sql = "SELECT * FROM tbl_mission WHERE is_active is true AND is_delete is false";

            HashMap<String, Object> params = new HashMap<>();

            return superappJdbcTemplate.query(sql, params, new RowMapper<Mission>() {
                public Mission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Mission info = Mission.builder()
                            .id(rs.getLong("id"))
                            .nameCode(rs.getString("name_code"))
                            .name(rs.getString("name"))
                            .description(rs.getString("description"))
                            .typeMission(rs.getInt("type_mission"))
                            .valueReceived(rs.getInt("value_received"))
                            .typeValueReceived(rs.getString("type_value_received"))
                            .timeToAchieve(rs.getInt("time_to_achieve"))
                            .icon(rs.getString("icon"))
                            .deeplink(rs.getString("deeplink"))
                            .isActive(rs.getBoolean("is_active"))
                            .isDelete(rs.getBoolean("is_delete"))
                            .createdAt(rs.getDate("created_at"))
                            .updatedAt(rs.getDate("updated_at"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public Mission getMissionInfo(String nameCode) {
        try {
            String sql = "SELECT * FROM tbl_mission WHERE name_code = :nameCode ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("nameCode", nameCode);

            List<Mission> list = superappJdbcTemplate.query(sql, params, new RowMapper<Mission>() {
                public Mission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Mission info = Mission.builder()
                            .id(rs.getLong("id"))
                            .nameCode(rs.getString("name_code"))
                            .name(rs.getString("name"))
                            .description(rs.getString("description"))
                            .typeMission(rs.getInt("type_mission"))
                            .valueReceived(rs.getInt("value_received"))
                            .typeValueReceived(rs.getString("type_value_received"))
                            .deeplink(rs.getString("deeplink"))
                            .timeToAchieve(rs.getInt("time_to_achieve"))
                            .isActive(rs.getBoolean("is_active"))
                            .isDelete(rs.getBoolean("is_delete"))
                            .createdAt(rs.getDate("created_at"))
                            .updatedAt(rs.getDate("updated_at"))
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

    public Mission getMissionInfoV2(String nameCode, Integer amount) {
        try {
            String sql = "SELECT * FROM tbl_mission WHERE name_code = :nameCode AND :amount >= min_value AND :amount <= max_value";

            HashMap<String, Object> params = new HashMap<>();
            params.put("nameCode", nameCode);
            params.put("amount", amount);

            List<Mission> list = superappJdbcTemplate.query(sql, params, new RowMapper<Mission>() {
                public Mission mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Mission info = Mission.builder()
                            .id(rs.getLong("id"))
                            .nameCode(rs.getString("name_code"))
                            .name(rs.getString("name"))
                            .description(rs.getString("description"))
                            .typeMission(rs.getInt("type_mission"))
                            .valueReceived(rs.getInt("value_received"))
                            .typeValueReceived(rs.getString("type_value_received"))
                            .deeplink(rs.getString("deeplink"))
                            .timeToAchieve(rs.getInt("time_to_achieve"))
                            .isActive(rs.getBoolean("is_active"))
                            .isDelete(rs.getBoolean("is_delete"))
                            .createdAt(rs.getDate("created_at"))
                            .updatedAt(rs.getDate("updated_at"))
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
}
