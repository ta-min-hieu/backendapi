package com.ringme.superapp.api.feature.luckywheel.dao;

import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionDetail;
import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionLog;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class MissionLogDao {
    private static final Logger logger = LogManager.getLogger(MissionLogDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public int insertMissionLog(MissionLog missionLog) {
        try {
            String sql = "INSERT INTO tbl_mission_log(msisdn, mission_id, time_of_execution, amount, status, note, created_at) "
                    + " VALUES(:msisdn, :mission_id, :time_of_execution, :amount, :status, :note, :createdAt) ";
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", missionLog.getMsisdn());
            paramMap.put("mission_id", missionLog.getMissionId());
            paramMap.put("time_of_execution", missionLog.getTimeOfExecution());
            paramMap.put("amount", missionLog.getAmount());
            paramMap.put("status", missionLog.getStatus());
            paramMap.put("note", missionLog.getNote());
            paramMap.put("createdAt", new Date());

            return superappJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("insertMissionLog | Insert error:" + e.getMessage(), e);
        }
        return -1;
    }

    public Long insertMissionLogV2(MissionLog missionLog) {
        try {
            String sql = "INSERT INTO tbl_mission_log(msisdn, mission_id, time_of_execution, amount, status, note, created_at) "
                    + " VALUES(:msisdn, :mission_id, :time_of_execution, :amount, :status, :note, :createdAt) ";
            MapSqlParameterSource params = new MapSqlParameterSource();
            params.addValue("msisdn", missionLog.getMsisdn());
            params.addValue("mission_id", missionLog.getMissionId());
            params.addValue("time_of_execution", missionLog.getTimeOfExecution());
            params.addValue("amount", missionLog.getAmount());
            params.addValue("status", missionLog.getStatus());
            params.addValue("note", missionLog.getNote());
            params.addValue("createdAt", missionLog.getCreatedAt());

            KeyHolder keyHolder = new GeneratedKeyHolder();
            superappJdbcTemplate.update(sql, params, keyHolder);
            return keyHolder.getKey() != null ? keyHolder.getKey().longValue() : null;
        } catch (Exception e) {
            logger.error("insertMissionLog | Insert error:" + e.getMessage(), e);
        }
        return null;
    }

    public List<MissionLog> getListLogSuccessInfo (String msisdn, String date) {
        try {
            String sql = "WITH ranked_missions AS (\n" +
                    "    SELECT \n" +
                    "        t.*, \n" +
                    "        ROW_NUMBER() OVER (PARTITION BY t.mission_id ORDER BY t.created_at) AS rn\n" +
                    "    FROM tbl_mission_log t \n" +
                    "    WHERE t.msisdn = :msisdn \n" +
                    "      AND t.created_at LIKE :date \n" +
                    "      AND t.status = 1\n" +
                    ")\n" +
                    "SELECT * \n" +
                    "FROM ranked_missions\n" +
                    "WHERE rn = 1;";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);
            params.put("date", "%" + date + "%");

            return superappJdbcTemplate.query(sql, params, new RowMapper<MissionLog>() {
                public MissionLog mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionLog info = MissionLog.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .timeOfExecution(rs.getInt("time_of_execution"))
                            .amount(rs.getInt("amount"))
                            .status(rs.getInt("status"))
                            .note(rs.getString("note"))
                            .createdAt(rs.getDate("created_at"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public List<MissionLog> getListLogSuccessInfoV2 (Long id, String msisdn, Long missionId, String date) {
        try {
            String sql = "SELECT * FROM tbl_mission_log t " +
                    "WHERE t.id = :id " +
                    "AND t.msisdn = :msisdn " +
                    "AND t.mission_id = :missionId " +
                    "AND t.created_at LIKE :date";

            HashMap<String, Object> params = new HashMap<>();
            params.put("id", id);
            params.put("msisdn", msisdn);
            params.put("missionId", missionId);
            params.put("date", "%" + date + "%");

            return superappJdbcTemplate.query(sql, params, new RowMapper<MissionLog>() {
                public MissionLog mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionLog info = MissionLog.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .timeOfExecution(rs.getInt("time_of_execution"))
                            .amount(rs.getInt("amount"))
                            .status(rs.getInt("status"))
                            .note(rs.getString("note"))
                            .createdAt(rs.getDate("created_at"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public MissionLog getMissionLogInfo(String msisdn, Long missionId, Date createdAt) {
        try {
            String sql = "SELECT * FROM tbl_mission_log WHERE msisdn = :msisdn AND mission_id = :missionId AND created_at = :createdAt";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);
            params.put("missionId", missionId);
            params.put("createdAt", createdAt);

            List<MissionLog> list = superappJdbcTemplate.query(sql, params, new RowMapper<MissionLog>() {
                public MissionLog mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionLog info = MissionLog.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .timeOfExecution(rs.getInt("time_of_execution"))
                            .amount(rs.getInt("amount"))
                            .status(rs.getInt("status"))
                            .createdAt(rs.getDate("created_at"))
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
