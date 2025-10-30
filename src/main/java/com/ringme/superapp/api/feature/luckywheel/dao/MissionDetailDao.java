package com.ringme.superapp.api.feature.luckywheel.dao;

import com.ringme.superapp.api.feature.luckywheel.dao.model.Mission;
import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionDetail;
import org.apache.commons.collections.CollectionUtils;
import org.apache.kafka.common.protocol.types.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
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
public class MissionDetailDao {
    private static final Logger logger = LogManager.getLogger(MissionDetailDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public List<MissionDetail> getListsMissionDetailInfo(String msisdn, String dateNow) {
        try {
            String sql = "SELECT * FROM tbl_mission_detail t WHERE t.msisdn = :msisdn AND t.date like :dateNow ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);
            params.put("dateNow", "%" + dateNow + "%");

            return superappJdbcTemplate.query(sql, params, new RowMapper<MissionDetail>() {
                public MissionDetail mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionDetail info = MissionDetail.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .status(rs.getInt("status"))
                            .date(rs.getDate("date"))
                            .sumSpins(rs.getInt("sum_spins"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public List<MissionDetail> listsMissionDetailInfo(String msisdn) {
        try {
            String sql = "SELECT * FROM tbl_mission_detail t WHERE t.msisdn = :msisdn";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);

            return superappJdbcTemplate.query(sql, params, new RowMapper<MissionDetail>() {
                public MissionDetail mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionDetail info = MissionDetail.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .status(rs.getInt("status"))
                            .date(rs.getDate("date"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }


    public MissionDetail getMissionDetailInfo(String msisdn, Long missionId, String dateNow) {
        try {
            String sql = "SELECT * FROM tbl_mission_detail t WHERE t.msisdn = :msisdn AND t.mission_id = :missionId AND t.date like :dateNow";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);
            params.put("missionId", missionId);
            params.put("dateNow", "%" + dateNow + "%");

            List<MissionDetail> list = superappJdbcTemplate.query(sql, params, new RowMapper<MissionDetail>() {
                public MissionDetail mapRow(ResultSet rs, int rowNum) throws SQLException {
                    MissionDetail info = MissionDetail.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .missionId(rs.getLong("mission_id"))
                            .status(rs.getInt("status"))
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

    public int updateMissionDetailInfoV2(String msisdn, Long missionId, Integer status, String date) {
        try {
            String sql = "UPDATE tbl_mission_detail t SET t.status = :status WHERE t.msisdn = :msisdn AND t.mission_id = :mission_id and t.status = -1 and t.date like :date";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("mission_id", missionId);
            params.put("status", status);
            params.put("date", "%" + date + "%");
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int updateMissionDetailInfo(String msisdn, Long missionId, Integer status) {
        try {
            String sql = "UPDATE tbl_mission_detail SET status = :status WHERE msisdn = :msisdn AND mission_id = :mission_id  AND status = 0";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("mission_id", missionId);
            params.put("status", status);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int resetMissionDetail(String msisdn, Long missionId, Integer status,
                                  Date date, Integer timeOfExecution, Integer timeAchieved) {
        try {
            String sql = "UPDATE tbl_mission_detail SET status = :status, date = :date, " +
                    "time_of_execution = :time_of_execution, time_achieved = :time_achieved " +
                    "WHERE msisdn = :msisdn AND mission_id = :mission_id";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("mission_id", missionId);
            params.put("status", status);
            params.put("date", date);
            params.put("time_of_execution", timeOfExecution);
            params.put("time_achieved", timeAchieved);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int insertMissionDetail(MissionDetail missionDetail) {
        try {
            String sql = "INSERT INTO tbl_mission_detail(msisdn, mission_id, time_of_execution, time_achieved, status, date) "
                    + " VALUES(:msisdn, :mission_id, :time_of_execution, :time_achieved, :status, :date) ";
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", missionDetail.getMsisdn());
            paramMap.put("mission_id", missionDetail.getMissionId());
            paramMap.put("time_of_execution", missionDetail.getTimeOfExecution());
            paramMap.put("time_achieved", missionDetail.getTimeAchieved());
            paramMap.put("status", missionDetail.getStatus());
            paramMap.put("date", new Date());

            return superappJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("insertMissionDetail|Insert error:" + e.getMessage(), e);
        }
        return -1;
    }
    public int updateMissionDetailInfoV2(String msisdn, Long missionId, Integer status) {
        try {
            String sql = "UPDATE tbl_mission_detail SET status = :status WHERE msisdn = :msisdn AND mission_id = :mission_id ";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("mission_id", missionId);
            params.put("status", status);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int countSpinsInfoV2 (String msisdn, Long missionId, String date, Integer spins) {
        try {
            String sql = "UPDATE tbl_mission_detail t SET t.sum_spins = t.sum_spins + :spins WHERE t.msisdn = :msisdn AND t.mission_id = :mission_id and t.date like :date";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("mission_id", missionId);
            params.put("spins", spins);
            params.put("date", "%" + date + "%");
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }
}
