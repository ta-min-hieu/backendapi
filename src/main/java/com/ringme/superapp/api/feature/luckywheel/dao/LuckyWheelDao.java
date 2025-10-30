package com.ringme.superapp.api.feature.luckywheel.dao;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.LuckySpinLog;
import com.ringme.superapp.api.dao.mysql.entity.LwCampaign;
import com.ringme.superapp.api.exception.LuckyWheelException;
import com.ringme.superapp.api.feature.luckywheel.dao.model.*;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Package;
import com.ringme.superapp.api.feature.luckywheel.queue.ConfigItem;
import com.ringme.superapp.api.feature.luckywheel.service.ConfigLoader;
import com.ringme.superapp.api.utils.ErrorUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;

@Repository
public class LuckyWheelDao {

    private static final Logger logger = LogManager.getLogger(LuckyWheelDao.class);
    private static final String LOG_PREFIX = "[LuckyWheelDAO] ";

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

//    @Autowired
//    @Qualifier("superappNamedJdbcTemplate")
//    private NamedParameterJdbcTemplate superappJdbcTemplate;

    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate superapp_cmsNamedParameterJdbcTemplate;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    @Lazy
    private ConfigLoader configLoader;

    public String getLink() {
        String SQL = "SELECT link FROM lucky_spin_image order by date desc\n" +
                     "limit 0,1";
        String result = "";
        try {
            result = superapp_cmsNamedParameterJdbcTemplate.queryForObject(SQL, new MapSqlParameterSource(), String.class);
        } catch (Exception e) {
            logger.error("getLuckySpinImage|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public List<WheelCell> getRewardPercent(long currentCampaign) {
        List<WheelCell> list = new ArrayList<>();
        try {
            String sql = "SELECT per.id, per.reward_key, per.percent, per.special_percent, per.odd, per.current_reward_num, per.prizeId, per.prizeCode, per.note, reward_name, reward_type, reward_value, " +
                         "    popup_icon, popup_title, popup_desc, popup_close_label, reward_per_day, total_reward , priority, popup_desc_fr, popup_desc_rn " +
                         "FROM lw_reward_percent per " +
                         "LEFT JOIN lw_reward_info inf ON per.reward_key = inf.reward_key and per.campaign_id = inf.campaign_id " +
                         "where per.campaign_id = :campaignId and inf.status = 1 order by priority asc";

            HashMap<String, Object> params = new HashMap<>();
            params.put("campaignId", currentCampaign);
            list = superappJdbcTemplate.query(sql, params, new RowMapper<WheelCell>() {
                public WheelCell mapRow(ResultSet rs, int rowNum) throws SQLException {
                    WheelCell wheelCell = WheelCell.builder()
                            .id(rs.getInt("id"))
                            .rewardKey(rs.getString("reward_key"))
                            .percent(rs.getFloat("percent"))
                            .percent_special(rs.getFloat("special_percent"))
                            .rewardName(rs.getString("reward_name"))
                            .rewardType(rs.getString("reward_type"))
                            .rewardValue(rs.getFloat("reward_value"))
                            .popupIcon(appConfig.getCdnDomainUrl() + rs.getString("popup_icon"))
                            .popupTitle(rs.getString("popup_title"))
                            .popupDesc(rs.getString("popup_desc"))
                            .popupDesc_fr(rs.getString("popup_desc_fr"))
                            .popupDesc_rn(rs.getString("popup_desc_rn"))
                            .popupCloseLabel(rs.getString("popup_close_label"))
                            .rewardPerDay(rs.getInt("reward_per_day"))
                            .totalReward(rs.getInt("total_reward"))
                            .priority(rs.getInt("priority"))
                            .prizeId(rs.getInt("prizeId"))
                            .prizeCode(rs.getString("prizeCode"))
                            .note(rs.getString("note"))
                            .odd(rs.getDouble("odd"))
                            .curReward(rs.getInt("current_reward_num"))
                            .build();
                    return wheelCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public int checkRewardRemain(String rewardKey) {
        String sql = "SELECT total_reward - current_reward_num AS remain " +
                     "FROM lw_reward_percent " +
                     "WHERE reward_key = :rewardKey and campaign_id = :campaignId";

        HashMap<String, Object> params = new HashMap<>();
        params.put("rewardKey", rewardKey);
        params.put("campaignId", configLoader.getCurrentCampaign());

        List<Integer> list = superappJdbcTemplate.query(sql, params, new RowMapper<Integer>() {
            public Integer mapRow(ResultSet rs, int rowNum) throws SQLException {
                return rs.getInt("remain");
            }
        });
        logger.info("List|" + list);
        if (CollectionUtils.isEmpty(list) || list.size() > 2) {
            throw new LuckyWheelException(201, "Good luck");
        } else {
            return list.get(0);
        }
    }

    public int currentRewardNumber(String rewardKey, int num) {
        String sql = "UPDATE lw_reward_percent " +
                     "SET current_reward_num = current_reward_num + :num  " +
                     "WHERE reward_key = :rewardKey and campaign_id = :campaignId";
        HashMap<String, Object> params = new HashMap<String, Object>();
        params.put("rewardKey", rewardKey);
        params.put("num", num);
        params.put("campaignId", configLoader.getCurrentCampaign());
        return superappJdbcTemplate.update(sql, params);
    }

    public List<SecretCell> getSecretPercent() {
        List<SecretCell> list = new ArrayList<>();
        try {
            String sql = "SELECT sec.reward_key, sec.percent, reward_name, reward_type, reward_value, " +
                         "    popup_icon, popup_title, popup_desc, popup_close_label, reward_per_day " +
                         "FROM lw_reward_secret sec " +
                         "LEFT JOIN lw_reward_info inf ON sec.reward_key = inf.reward_key ";

            HashMap<String, Object> params = new HashMap<>();
            list = superappJdbcTemplate.query(sql, params, new RowMapper<SecretCell>() {
                public SecretCell mapRow(ResultSet rs, int rowNum) throws SQLException {
                    SecretCell secretCell = SecretCell.builder()
                            .rewardKey(rs.getString("reward_key"))
                            .percent(rs.getFloat("percent"))
                            .rewardName(rs.getString("reward_name"))
                            .rewardType(rs.getString("reward_type"))
                            .rewardValue(rs.getFloat("reward_value"))
                            .popupIcon(rs.getString("popup_icon"))
                            .popupTitle(rs.getString("popup_title"))
                            .popupDesc(rs.getString("popup_desc"))
                            .popupCloseLabel(rs.getString("popup_close_label"))
                            .rewardPerDay(rs.getInt("reward_per_day"))
                            .build();
                    return secretCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public List<FailoverCell> getFailoverPercent() {
        List<FailoverCell> list = new ArrayList<>();
        try {
            String sql = "SELECT sec.reward_key, sec.percent, reward_name, reward_type, reward_value, " +
                         "    popup_icon, popup_title, popup_desc, popup_close_label, reward_per_day " +
                         "FROM lw_reward_failover sec " +
                         "LEFT JOIN lw_reward_info inf ON sec.reward_key = inf.reward_key ";

            HashMap<String, Object> params = new HashMap<>();
            list = superappJdbcTemplate.query(sql, params, new RowMapper<FailoverCell>() {
                public FailoverCell mapRow(ResultSet rs, int rowNum) throws SQLException {
                    FailoverCell failoverCell = FailoverCell.builder()
                            .rewardKey(rs.getString("reward_key"))
                            .percent(rs.getFloat("percent"))
                            .rewardName(rs.getString("reward_name"))
                            .rewardType(rs.getString("reward_type"))
                            .rewardValue(rs.getFloat("reward_value"))
                            .popupIcon(rs.getString("popup_icon"))
                            .popupTitle(rs.getString("popup_title"))
                            .popupDesc(rs.getString("popup_desc"))
                            .popupCloseLabel(rs.getString("popup_close_label"))
                            .rewardPerDay(rs.getInt("reward_per_day"))
                            .build();
                    return failoverCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public Integer countReward(int rewardId) {
        Integer ret = 0;
        try {
            String sql = "SELECT COUNT(id) AS counter " +
                         "FROM lw_spinning_log " +
                         "WHERE reward_id = :rewardId AND DATE(created_at) = CURDATE() ";
            HashMap<String, Object> params = new HashMap<>();
            params.put("rewardId", rewardId);

            SqlRowSet rowSet = superappJdbcTemplate.queryForRowSet(sql, params);
            while (rowSet.next()) {
                ret = rowSet.getInt("counter");
            }
        } catch (Exception e) {
            logger.error(LOG_PREFIX + "|rewardId=" + rewardId + "|ERROR|" + e.getMessage(), e);
        }
        return ret;
    }

    public String getConfigKey(String key) {
        try {
            String sql = "SELECT config_value " +
                         "FROM lw_reward_config " +
                         "WHERE config_key = :config_key ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("config_key", key);

            List<String> list = superappJdbcTemplate.query(sql, params, new RowMapper<String>() {
                public String mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return rs.getString("config_value");
                }
            });
            if (list != null && list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public Map<String, Object> getConfig() {
        try {
            String sql = "SELECT config_key, config_value " +
                         "FROM lw_reward_config " +
                         "WHERE config_type = 'config' ";

            HashMap<String, Object> params = new HashMap<>();

            List<ConfigItem> list = superappJdbcTemplate.query(sql, params, new RowMapper<ConfigItem>() {
                public ConfigItem mapRow(ResultSet rs, int rowNum) throws SQLException {
                    ConfigItem item = new ConfigItem();
                    item.setConfigKey(rs.getString("config_key"));
                    item.setConfigValue(rs.getString("config_value"));
                    return item;
                }
            });
            if (CollectionUtils.isNotEmpty(list)) {
                Map<String, Object> map = new HashMap<>();
                for (ConfigItem i : list) map.put(i.getConfigKey(), i.getConfigValue());
                return map;
            } else {
                return new HashMap<>();
            }
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public LuckyWheelInfo getLuckyWheelInfo(Long id) {
        try {
            String sql = "SELECT * " +
                         "FROM lw_luckywheel_info " +
                         "WHERE id = :id ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("id", id);

            List<LuckyWheelInfo> list = superappJdbcTemplate.query(sql, params, new RowMapper<LuckyWheelInfo>() {
                public LuckyWheelInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
                    LuckyWheelInfo info = LuckyWheelInfo.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .turnFree(rs.getInt("turn_free"))
                            .turnExtra(rs.getInt("turn_extra"))
                            .dayOfTurn(rs.getDate("day_of_turn"))
                            .turnPaid(rs.getInt("turn_paid"))
                            .unprocessedMission(rs.getString("unperformed_mission"))
                            .unprocessedMissionDate(rs.getDate("unperformed_mission_date"))
                            .quotaTask(rs.getInt("quota_task"))
                            .updatedAt(rs.getTime("updated_at"))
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

    public LuckyWheelInfo getLuckyWheelInfo(String msisdn) {
        try {
            String sql = "SELECT * " +
                         "FROM lw_luckywheel_info " +
                         "WHERE msisdn = :msisdn ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);

            List<LuckyWheelInfo> list = superappJdbcTemplate.query(sql, params, new RowMapper<LuckyWheelInfo>() {
                public LuckyWheelInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
                    LuckyWheelInfo info = LuckyWheelInfo.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .turnFree(rs.getInt("turn_free"))
                            .turnExtra(rs.getInt("turn_extra"))
                            .dayOfTurn(rs.getDate("day_of_turn"))
                            .turnPaid(rs.getInt("turn_paid"))
                            .unprocessedMission(rs.getString("unperformed_mission"))
                            .unprocessedMissionDate(rs.getDate("unperformed_mission_date"))
                            .quotaTask(rs.getInt("quota_task"))
                            .updatedAt(rs.getTime("updated_at"))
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

    public int updateLuckyWheelInfo(String msisdn, LuckyWheelInfo info) {
        try {
            String sql = "UPDATE lw_luckywheel_info " +
                         "SET turn_free = :turnFree, day_of_turn = :dayOfTurn, " +
                         "   quota_task = :quota_task, " +
                         "   unperformed_mission = :unperformed_mission, unperformed_mission_date = :unperformed_mission_date " +
                         "WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("turnFree", info.getTurnFree());
//            params.put("turnExtra", info.getTurnExtra());
            params.put("dayOfTurn", new Date());
//            params.put("turnPaid", info.getTurnPaid());
            params.put("unperformed_mission", info.getUnprocessedMission());
            params.put("unperformed_mission_date", info.getUnprocessedMissionDate());
            params.put("quota_task", info.getQuotaTask());
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int updateTurnInfo(String msisdn, int turnFree, int turnExtra, int turnPaid) {
        try {
            String sql = "UPDATE lw_luckywheel_info " +
                         "SET turn_free = :turnFree, turn_extra = :turnExtra, day_of_turn = :dayOfTurn, " +
                         "  turn_paid = :turnPaid  " +
                         "WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("turnFree", turnFree);
            params.put("turnExtra", turnExtra);
            params.put("dayOfTurn", new Date());
            params.put("turnPaid", turnPaid);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int incrementTurnPaid(String msisdn, int turnPaid) {
        try {
            String sqlUpdate = "UPDATE lw_luckywheel_info " +
                    "SET turn_paid = turn_paid + :turnPaid " +
                    "WHERE msisdn = :msisdn";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);
            params.put("turnPaid", turnPaid);

            int rowsAffected = superappJdbcTemplate.update(sqlUpdate, params);

            if (rowsAffected == 0) { // Không có bản ghi nào được cập nhật, thực hiện INSERT
                String sqlInsert = "INSERT INTO lw_luckywheel_info (msisdn, turn_free, turn_extra, day_of_turn, turn_paid, quota_task, updated_at, created_at) " +
                        "VALUES (:msisdn, 0, 0, now(), :turnPaid, 1, now(), now())";
                return superappJdbcTemplate.update(sqlInsert, params);
            }

            return rowsAffected;
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int incrementTurnExtra(String msisdn, int turnExtra) {
        try {
            String sql = "UPDATE lw_luckywheel_info " +
                         "SET turn_extra = turn_extra + :turnExtra  " +
                         "WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("turnExtra", turnExtra);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int decrementQuotaTask(String msisdn, int num) {
        try {
            String sql = "UPDATE lw_luckywheel_info " +
                         "SET quota_task = quota_task - :num  " +
                         "WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("num", num);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public int insertLuckyWheelInfo(String msisdn, LuckyWheelInfo info) {
        try {
            String sql = "INSERT INTO lw_luckywheel_info(msisdn, turn_free, turn_extra, day_of_turn, turn_paid, " +
                         "   quota_task, updated_at, created_at) "
                         + " VALUES(:msisdn, :turnFree, :turnExtra, :dayOfTurn, :turnPaid, " +
                         "   :quota_task, :updatedAt, :createdAt) ";
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("turnFree", info.getTurnFree());
            paramMap.put("turnExtra", info.getTurnExtra());
            paramMap.put("dayOfTurn", new Date());
            paramMap.put("turnPaid", info.getTurnPaid());
            paramMap.put("quota_task", info.getQuotaTask());
            paramMap.put("updatedAt", new Date());
            paramMap.put("createdAt", new Date());

            return superappJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("insertLuckyWheelInfo|Insert error:" + e.getMessage(), e);
        }
        return 0;
    }

    public int insertBuyTurnLog(String msisdn, int turn, float price) {
        try {
            String sql = "INSERT INTO lw_buy_turn_log(msisdn, turn, price, created_at) "
                         + " VALUES(:msisdn, :turn, :price, :createdAt) ";
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("turn", turn);
            paramMap.put("price", price);
            paramMap.put("createdAt", new Date());

            return superappJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("insertBuyTurnLog|Insert error:" + e.getMessage(), e);
        }
        return 0;
    }

    public int insertSpinningLog(String msisdn, int rewardId, String rewardKey, int turnRemain, String note, Date createdAt, int status) {
        try {
            String sql = "INSERT INTO lw_spinning_log(msisdn, reward_id, reward_key, turn_remain, note, spin_day, status, campaign_id) "
                         + " VALUES(:msisdn, :rewardId, :rewardKey, :turnRemain, :note, :spinDay,:status,:campaignId)";
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("rewardId", rewardId);
            paramMap.put("rewardKey", rewardKey);
            paramMap.put("turnRemain", turnRemain);
            paramMap.put("note", note);
            paramMap.put("spinDay", createdAt);
            paramMap.put("status", status);
            paramMap.put("campaignId", configLoader.getCurrentCampaign());

            return superappJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("insertSpinningLog|Insert error:" + e.getMessage(), e);
        }
        return 0;
    }

    public int assigneeMission(String msisdn, String mission) {
        logger.info("assigneeMission: msisdn={}, mission={} ", msisdn, mission);
        int ret = -1;
        try {
            String sqlInsert = "Update lw_luckywheel_info " +
                               "SET unperformed_mission = :mission, unperformed_mission_date = CURDATE() " +
                               "WHERE msisdn = :msisdn ";

            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("mission", mission);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("assigneeMission: " + e.getMessage(), e);
        }
        logger.info("assigneeMission: msisdn={} return={}", msisdn, ret);
        return ret;
    }

    public int insertSharingLog(String msisdn, int state, String note) {
        logger.info("insertSharingLog: msisdn={} state={}", msisdn, state);
        int ret = -1;
        try {
            String sqlInsert = "INSERT INTO lw_mission_sharing_log(msisdn, state, note) "
                               + " VALUES (:msisdn, :state, :note)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("state", state);
            paramMap.put("note", note);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("insertSharingLog: " + e.getMessage(), e);
        }
        logger.info("insertSharingLog: msisdn={} return={}", msisdn, ret);
        return ret;
    }

    public int insertNewUserLog(String msisdn, int state, String note) {
        logger.info("insertNewUserLog: msisdn={} state={}", msisdn, state);
        int ret = -1;
        try {
            String sqlInsert = "INSERT INTO lw_newuser_log(msisdn, state, note) "
                               + " VALUES (:msisdn, :state, :note)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("state", state);
            paramMap.put("note", note);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("insertNewUserLog: " + e.getMessage(), e);
        }
        logger.info("insertNewUserLog: msisdn={} return={}", msisdn, ret);
        return ret;
    }

    public int approveSharingMission(String msisdn) {
        logger.info("approveSharingMission: msisdn={}: ", msisdn);
        int ret = -1;
        try {
            String sqlInsert = "Update lw_luckywheel_info " +
                               "SET unperformed_mission = '' " +
                               "WHERE msisdn = :msisdn AND unperformed_mission = 'SHARE' AND unperformed_mission_date = CURDATE() ";

            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", msisdn);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("approveSharingMission: " + e.getMessage(), e);
        }
        logger.info("approveSharingMission: inviter={} return={}", msisdn, ret);
        return ret;
    }

    public int insertAcceptInviteLog(String inviter, int state, String note) {
        logger.info("insertAcceptInviteLog: inviter={}, state={}", inviter, state);
        int ret = -1;
        try {
            String sqlInsert = "INSERT INTO lw_mission_accept_invite_log( inviter, state, note) "
                               + " VALUES (:inviter, :state, :note)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("inviter", inviter);
            paramMap.put("state", state);
            paramMap.put("note", note);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("insertAcceptInviteLog: " + e.getMessage(), e);
        }
        logger.info("insertAcceptInviteLog: inviter={} return={}", inviter, ret);
        return ret;
    }

    public int approveInvitationMission(String inviter) {
        logger.info("approveMission: inviter={} ", inviter);
        int ret = -1;
        try {
            String sqlInsert = "Update lw_luckywheel_info " +
                               "SET unperformed_mission = '' " +
                               "WHERE msisdn = :msisdn AND unperformed_mission = 'INVITE' AND unperformed_mission_date = CURDATE() ";

            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("msisdn", inviter);
            ret = superappJdbcTemplate.update(sqlInsert, paramMap);
        } catch (Exception e) {
            logger.error("approveMission: " + e.getMessage(), e);
        }
        logger.info("approveMission: inviter={} return={}", inviter, ret);
        return ret;
    }

    public List<LuckyWheelInfo> getListRemind() {
        try {
            String sql = "SELECT msisdn, turn_free, turn_extra " +
                         "FROM lw_luckywheel_info " +
                         "WHERE turn_free + turn_extra > 0 ";

            HashMap<String, Object> params = new HashMap<>();

            return superappJdbcTemplate.query(sql, params, new RowMapper<LuckyWheelInfo>() {
                public LuckyWheelInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
                    LuckyWheelInfo info = LuckyWheelInfo.builder()
                            .msisdn(rs.getString("msisdn"))
                            .turnFree(rs.getInt("turn_free"))
                            .turnExtra(rs.getInt("turn_extra"))
                            .build();
                    return info;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return null;
    }

    public String getUserLanguage(String msisdn) {
        String SQL = "SELECT language_code FROM users WHERE username = :msisdn;";
        String result = "";
        try {
            result = superappJdbcTemplate.queryForObject(SQL, new MapSqlParameterSource().addValue("msisdn", msisdn), String.class);
            if (StringUtils.isNotEmpty(result)) {
                return result;
            }
        } catch (Exception e) {
            logger.error("getUserLanguage|Exception|Msisdn|" + msisdn + "|" + e.getMessage(), e);
            return "";
        }
        return result;
    }

    public int insertAddTurnLog(AddTurnForGame addTurnForGame) {
        String SQL = "INSERT INTO lw_add_turn_for_vas_log (vas_type, msisdn, turn, created_at) VALUES(:vas_type, :msisdn, :turn, :created_at);";
        int result = -1;
        try {
            result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("vas_type", "GAME")
                    .addValue("msisdn", addTurnForGame.getMsisdn())
                    .addValue("created_at", new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").format(new Date()))
                    .addValue("turn", addTurnForGame.getTurn()));
        } catch (Exception e) {
            logger.error("insertAddTurnLog|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public int getTotalUser(Date start, Date end) {
        String SQL = "select count(distinct msisdn) as count from lw_spinning_log where created_at between :start_date and :end_date;";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("start_date", start)
                    .addValue("end_date", end), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getTotalUser|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getTotalTurnPlay(Date start, Date end) {
        String SQL = "select  count(*) as count from lw_spinning_log where created_at between :start_date and :end_date;";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("start_date", start)
                    .addValue("end_date", end), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getTotalTurnPlay|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getTotalTurnPlay(String dateString) {
        String SQL = "select  count(*) as count from lw_spinning_log where date(created_at)=:date;";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("date", dateString), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getTotalTurnPlay|Date|" + dateString + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getTotalUser(String date) {
        String SQL = "select count(distinct msisdn) as count from lw_spinning_log where date(created_at) =:date;";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("date", date), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getTotalUser|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public LuckyWheelInfo getLuckyWheelInfoMsisdn(String msisdn) {
        try {
            String sql = "SELECT * FROM lw_luckywheel_info WHERE msisdn = :msisdn ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("msisdn", msisdn);

            List<LuckyWheelInfo> list = superappJdbcTemplate.query(sql, params, new RowMapper<LuckyWheelInfo>() {
                public LuckyWheelInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
                    LuckyWheelInfo info = LuckyWheelInfo.builder()
                            .id(rs.getLong("id"))
                            .msisdn(rs.getString("msisdn"))
                            .turnFree(rs.getInt("turn_free"))
                            .turnExtra(rs.getInt("turn_extra"))
                            .dayOfTurn(rs.getDate("day_of_turn"))
                            .turnPaid(rs.getInt("turn_paid"))
                            .unprocessedMission(rs.getString("unperformed_mission"))
                            .unprocessedMissionDate(rs.getDate("unperformed_mission_date"))
                            .quotaTask(rs.getInt("quota_task"))
                            .updatedAt(rs.getTime("updated_at"))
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

    public int updateTurnFreeLuckyWheelInfo(String msisdn, Integer turnFree) {
        try {
            String sql = "UPDATE lw_luckywheel_info SET turn_free = :turnFree WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("turnFree", turnFree);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'lw_his:'+@configLoader.currentCampaign+':'+#msisdn+':'+#page+':'+#size+':'+#lang")
    public List<LuckySpinLog> getHisSpin(String msisdn, int page, int size, String lang) {
//        String SQL = "SELECT a.*, b.reward_name, b.reward_type, b.popup_icon FROM lw_spinning_log a LEFT JOIN lw_reward_info b\n" +
//                     "ON a.reward_key = b.reward_key and a.campaign_id = b.campaign_id WHERE msisdn = :msisdn and a.campaign_id = :campaignId ORDER BY\n" +
//                     "CASE WHEN b.reward_type = 'lott' THEN 1\n" +
//                     "ELSE 2 END,\n" +
//                     "STATUS ASC, spin_day DESC\n" +
//                     "LIMIT :page,:size;";
        String SQL = "SELECT a.*, b.reward_name, b.reward_type, b.popup_icon FROM lw_spinning_log a LEFT JOIN lw_reward_info b\n" +
                "ON a.reward_key = b.reward_key and a.campaign_id = b.campaign_id WHERE msisdn = :msisdn ORDER BY\n" +
                "CASE WHEN b.reward_type = 'lott' THEN 1\n" +
                "ELSE 2 END,\n" +
                "STATUS ASC, spin_day DESC\n" +
                "LIMIT :page,:size;";
        try {
            List<LuckySpinLog> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn)
//                    .addValue("campaignId", configLoader.getCurrentCampaign())
                    .addValue("page", page * size)
                    .addValue("size", size), new RowMapper<LuckySpinLog>() {
                @Nullable
                @Override
                public LuckySpinLog mapRow(ResultSet resultSet, int i) throws SQLException {
                    LuckySpinLog luckySpinLog = new LuckySpinLog();
                    luckySpinLog.setId(resultSet.getInt("id"));
                    luckySpinLog.setMsisdn(resultSet.getString("msisdn"));
                    luckySpinLog.setReward_id(resultSet.getString("reward_id"));
                    luckySpinLog.setReward_key(resultSet.getString("reward_key"));
                    luckySpinLog.setReward_type(resultSet.getString("reward_type"));
                    luckySpinLog.setReward_name(resultSet.getString("reward_name"));
                    luckySpinLog.setNote(resultSet.getString("note"));
                    luckySpinLog.setStatus(resultSet.getInt("status"));
                    Timestamp timestamp = resultSet.getTimestamp("spin_day");
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    String formattedDate = sdf.format(timestamp);
                    luckySpinLog.setSpin_day(formattedDate);
                    luckySpinLog.setIcon(appConfig.getCdnDomainUrl() + resultSet.getString("popup_icon"));
                    if (luckySpinLog.getReward_type().equals("lott")) {
                        if (luckySpinLog.getStatus() == 1) {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.received", lang));
                        } else {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.contact.lumitel", lang));
                        }
                    } else {
                        if (luckySpinLog.getStatus() == 1) {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.received", lang));
                        } else {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.not.received", lang));
                        }
                    }
                    return luckySpinLog;
                }
            });
            return list;
        } catch (Exception e) {
            logger.error("getHisSpin|Msisdn|" + msisdn + "|page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public int incrementTurnFree(String msisdn, int turnExtra) {
        try {
            String sql = "UPDATE lw_luckywheel_info " +
                         "SET turn_free = :turnExtra  " +
                         "WHERE msisdn = :msisdn";
            HashMap<String, Object> params = new HashMap<String, Object>();
            params.put("msisdn", msisdn);
            params.put("turnExtra", turnExtra);
            return superappJdbcTemplate.update(sql, params);
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return -1;
    }

    public String getRewardLog(String msisdn, String rewardId) {
        try {
            String SQL = "SELECT * FROM lw_spinning_log WHERE id = :id AND msisdn = :msisdn AND status = 0 -- AND spin_day>=date_add(now(), interval - 7 day)";
            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("id", rewardId)
                    .addValue("msisdn", msisdn), new RowMapper<String>() {
                @Nullable
                @Override
                public String mapRow(ResultSet resultSet, int i) throws SQLException {
                    String reward_key = resultSet.getString("reward_key");
                    return reward_key;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("");
        }
        return null;
    }

    public int updateRewardLog(String id, int status) {
        try {
            String SQL = "UPDATE lw_spinning_log SET status = :status WHERE id = :id";
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", id)
                    .addValue("status", status));
        } catch (Exception e) {

        }
        return 0;
    }

    public void increaseCurrentRewardNum(String rewardKey) {
        String SQL = "UPDATE lw_reward_percent SET current_reward_num = current_reward_num + 1 " +
                     "WHERE reward_key = :reward_key and campaign_id = :campaignId";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("reward_key", rewardKey)
                    .addValue("campaignId", configLoader.getCurrentCampaign()));
        } catch (Exception e) {
            logger.error("increaseCurrentRewardNum|RewardKey|" + rewardKey + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateRewardLogClaim(String rewardId, int i, String transId, String errorCode) {
        String SQL = "INSERT INTO lw_spining_log_claim(reward_id, status, transId, errorCode, campaign_id)" +
                     " VALUES(:reward_id, :status, :transId, :errorCode, :campaignId)";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("reward_id", rewardId)
                    .addValue("status", i)
                    .addValue("transId", transId)
                    .addValue("errorCode", errorCode)
                    .addValue("campaignId", configLoader.getCurrentCampaign()));
        } catch (Exception e) {
            logger.error("updateRewardLogClaim|RewardId|" + rewardId + "|Status|" + i + "|TransId|" + transId + "|ErrorCode|" + errorCode + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateRewardLog(WheelCell w) {
        String SQL = "UPDATE lw_reward_percent SET reward_per_day = :reward_per_day, odd = :odd WHERE id = :id";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("reward_per_day", w.getRewardPerDay())
                    .addValue("odd", w.getOdd())
                    .addValue("id", w.getId()));
        } catch (Exception e) {
            logger.error("updateRewardLog|Data|" + w + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateOddReward(WheelCell w) {
        String SQL = "UPDATE lw_reward_percent SET odd = odd + :new_odd WHERE id = :id";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("new_odd", w.getOdd())
                    .addValue("id", w.getId()));
        } catch (Exception e) {
            logger.error("updateOddReward|Data|" + w + "|Exception|" + e.getMessage(), e);
        }
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'lw_num_reward:' + @configLoader.currentCampaign + ':' + #msisdn")
    public int getNumberReward(String msisdn) {
        try {
            String SQL = "SELECT count(*) as count FROM lw_spinning_log WHERE msisdn = :msisdn";
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn), new RowMapper<Integer>() {
                @Nullable
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getNumberReward|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'lw_his:' + @configLoader.currentCampaign + ':' + #msisdn+':'+#page+':'+#size+':'+#lang")
    public List<LuckySpinLog> getHisSpinV2(String msisdn, int page, int size, String lang) {
//        String SQL = "SELECT a.*, b.reward_name, b.reward_type, b.popup_icon FROM lw_spinning_log a LEFT JOIN lw_reward_info b\n" +
//                     "ON a.reward_key = b.reward_key and a.campaign_id = b.campaign_id WHERE msisdn = :msisdn and a.campaign_id = :campaignId AND b.reward_type != 'good_luck' ORDER BY\n" +
//                     "CASE WHEN b.reward_type = 'lott' THEN 1\n" +
//                     "ELSE 2 END,\n" +
//                     "STATUS ASC, spin_day DESC\n" +
//                     "LIMIT :page,:size;";
        String SQL = "SELECT a.*, b.reward_name, b.reward_type, b.popup_icon FROM lw_spinning_log a LEFT JOIN lw_reward_info b\n" +
                "ON a.reward_key = b.reward_key and a.campaign_id = b.campaign_id WHERE msisdn = :msisdn AND b.reward_type != 'good_luck' ORDER BY\n" +
                "CASE WHEN b.reward_type = 'lott' THEN 1\n" +
                "ELSE 2 END,\n" +
                "STATUS ASC, spin_day DESC\n" +
                "LIMIT :page,:size;";
        try {
            List<LuckySpinLog> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn)
//                    .addValue("campaignId", configLoader.getCurrentCampaign())
                    .addValue("page", page * size)
                    .addValue("size", size), new RowMapper<LuckySpinLog>() {
                @Nullable
                @Override
                public LuckySpinLog mapRow(ResultSet resultSet, int i) throws SQLException {
                    LuckySpinLog luckySpinLog = new LuckySpinLog();
                    luckySpinLog.setId(resultSet.getInt("id"));
                    luckySpinLog.setMsisdn(resultSet.getString("msisdn"));
                    luckySpinLog.setReward_id(resultSet.getString("reward_id"));
                    luckySpinLog.setReward_key(resultSet.getString("reward_key"));
                    luckySpinLog.setReward_type(resultSet.getString("reward_type"));
                    luckySpinLog.setReward_name(resultSet.getString("reward_name"));
                    luckySpinLog.setNote(resultSet.getString("note"));
                    luckySpinLog.setStatus(resultSet.getInt("status"));
                    Timestamp timestamp = resultSet.getTimestamp("spin_day");
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    String formattedDate = sdf.format(timestamp);
                    luckySpinLog.setSpin_day(formattedDate);
                    luckySpinLog.setIcon(appConfig.getCdnDomainUrl() + resultSet.getString("popup_icon"));
                    if (luckySpinLog.getReward_type().equals("lott")) {
                        if (luckySpinLog.getStatus() == 1) {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.received", lang));
                        } else {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.contact.lumitel", lang));
                        }
                    } else {
                        if (luckySpinLog.getStatus() == 1) {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.received", lang));
                        } else {
                            luckySpinLog.setButton_text(errorUtils.getErrorDesc("lucky.spin.not.received", lang));
                        }
                    }
                    return luckySpinLog;
                }
            });
            return list;
        } catch (Exception e) {
            logger.error("getHisSpinV2|Msisdn|" + msisdn + "|page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public Package getPackage(String packageCode) {
        String SQL = "SELECT * FROM lw_package WHERE code = :code";
        try {
            List<Package> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("code", packageCode), new RowMapper<Package>() {
                @Nullable
                @Override
                public Package mapRow(ResultSet resultSet, int i) throws SQLException {
                    Package p = new Package();
                    p.setId(resultSet.getInt("id"));
                    p.setCode(resultSet.getString("code"));
                    p.setDesc(resultSet.getString("description"));
                    p.setName(resultSet.getString("name"));
                    p.setPrice(resultSet.getDouble("price"));
                    p.setStatus(resultSet.getInt("status"));
                    p.setSms(resultSet.getInt("sms"));
                    p.setType(resultSet.getInt("type"));
                    p.setTurn(resultSet.getInt("turn"));
                    p.setIcon(resultSet.getString("icon"));
                    p.setRenew(resultSet.getInt("renew"));
                    return p;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getPackage|Code|" + packageCode + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public void savePaymentLog(PaymentLog paymentLog, Package p) {
        String SQL = "INSERT INTO lw_package_log(msisdn, package_code, registered_at, status, campaign_id, turn, name, price)" +
                     " VALUES(:msisdn, :package_code, now(), :status, :campaignId, :turn, :name, :price)";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", paymentLog.getSaUser())
                    .addValue("package_code", paymentLog.getPackage_code())
                    .addValue("status", paymentLog.getStatus())
                    .addValue("turn", p.getTurn())
                    .addValue("name", p.getName())
                    .addValue("price", p.getPrice())
                    .addValue("detail", paymentLog.getDetail())
                    .addValue("campaignId", configLoader.getCurrentCampaign()));
            logger.info("savePaymentLog|Data|" + new Gson().toJsonTree(paymentLog) + "|" + result);
        } catch (Exception e) {
            logger.error("savePaymentLog|Data|" + new Gson().toJsonTree(paymentLog) + "|Exception|" + e.getMessage(), e);
        }
    }

    public List<Package> getListPackage(int page, int size, String lang) {
        String SQL = "SELECT * FROM lw_package WHERE status = 1 LIMIT :offset,:limit";
        try {
            List<Package> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("offset", page * size)
                    .addValue("limit", size), new RowMapper<Package>() {
                @Nullable
                @Override
                public Package mapRow(ResultSet resultSet, int i) throws SQLException {
                    Package p = new Package();
                    p.setId(resultSet.getInt("id"));
                    p.setCode(resultSet.getString("code"));
                    if (lang.equals("en")) {
                        p.setDesc(resultSet.getString("description"));
                    } else if (lang.equals("rn")) {
                        p.setDesc(resultSet.getString("desc_rn"));
                    } else {
                        p.setDesc(resultSet.getString("desc_fr"));
                    }
                    p.setName(resultSet.getString("name"));
                    p.setPrice(resultSet.getDouble("price"));
                    p.setSms(resultSet.getInt("sms"));
                    p.setTurn(resultSet.getInt("turn"));
                    p.setIcon(resultSet.getString("icon"));
                    p.setType(resultSet.getInt("type"));
                    p.setStatus(resultSet.getInt("status"));
                    p.setRenew(resultSet.getInt("renew"));
                    return p;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            logger.error("getListPackage|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public double getTotalRevenue() {
        String SQL = "select sum(a.price) as total from lw_package a " +
                     "join lw_package_log b on a.code = b.package_code " +
                     "where b.status = 1 and b.campaign_id = :campaignId";
        try {
            List<Double> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("campaignId", configLoader.getCurrentCampaign()), new RowMapper<Double>() {
                @Nullable
                @Override
                public Double mapRow(ResultSet resultSet, int i) throws SQLException {
                    double total = resultSet.getDouble("total");
                    return total;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getTotalRevenue|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public void reloadTurnPaid() {
        String SQL = "UPDATE lw_luckywheel_info SET turn_paid = 0 WHERE turn_paid >0";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource());
            logger.info("reloadTurnPaid|Result|" + result);
        } catch (Exception e) {
            logger.error("reloadTurnPaid|Exception|" + e.getMessage(), e);
        }
    }

    public Optional<LwCampaign> getCurrentCampaign() {
        try {
            String SQL = "SELECT * FROM lw_campaign WHERE status = 1 LIMIT 1";
            MapSqlParameterSource params = new MapSqlParameterSource();
            LwCampaign result = superappJdbcTemplate.queryForObject(SQL, params, (rs, rowNum) -> {
                return LwCampaign.builder()
                        .id(rs.getLong("id"))
                        .name(rs.getString("name"))
                        .startDate(rs.getTimestamp("start_date"))
                        .endDate(rs.getTimestamp("end_date"))
                        .lottFromDate(rs.getTimestamp("lott_from_date"))
                        .lottToDate(rs.getTimestamp("lott_to_date"))
                        .lottPointIncr(rs.getInt("lott_point_incr"))
                        .lottRewardMission(rs.getInt("lott_reward_mission"))
                        .lottRewardRevenue(rs.getInt("lott_reward_revenue"))
                        .bigRewardMission(rs.getInt("big_reward_mission"))
                        .freeTurnDaily(rs.getInt("free_turn_daily"))
                        .build();
            });
            return Optional.ofNullable(result);
        } catch (Exception e) {
            logger.error("getCurrentCampaign|Exception|" + e.getMessage(), e);
        }
        return Optional.empty();
    }

    public int getCurrentLottPoint() {
        String SQL = "select COALESCE(current_lott_point, 0) as current_lott_point from lw_campaign WHERE id = :campaignId LIMIT 0,1";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("campaignId", configLoader.getCurrentCampaign()), (rs, rowNum) -> {
                return rs.getInt("current_lott_point");
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getCurrentLottPoint|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int incrementLottPoint() {
        String SQL = "update lw_campaign set current_lott_point = current_lott_point + :incr WHERE id = :campaignId";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("campaignId", configLoader.getCurrentCampaign())
                    .addValue("incr", configLoader.getLottPointIncr()));
        } catch (Exception e) {
            logger.error("incrementLottPoint|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public List<String> getListPackageOwned(String msisdn) {
        String SQL = "SELECT package_code FROM lw_user_package WHERE msisdn = :msisdn and status = 1";
        try {
            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn), (rs, rowNum) -> {
                return rs.getString("package_code");
            });
            return list;
        } catch (Exception e) {
            logger.error("getListPackageOwned|{}|Exception|{}", msisdn, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public void saveLwUserPackage(String msisdn, String packageCode, Integer status) {
        long start = System.currentTimeMillis();
        try {
            String sqlGet = "select * from lw_user_package where msisdn = :msisdn and package_code = :packageCode";

            MapSqlParameterSource paramsGet = new MapSqlParameterSource()
                    .addValue("msisdn", msisdn)
                    .addValue("packageCode", packageCode);
            List<LwUserPackage> listGet = superappJdbcTemplate.query(sqlGet, paramsGet, (rs, rowNum) -> {
                return LwUserPackage.builder().build();
            });

            if (listGet.isEmpty()) {
                String sqlCreate = "INSERT INTO lw_user_package(msisdn, package_code, status, created_at, updated_at)" +
                                   " VALUES(:msisdn, :packageCode, :status, now(), now())";

                MapSqlParameterSource paramsCreate = new MapSqlParameterSource()
                        .addValue("msisdn", msisdn)
                        .addValue("packageCode", packageCode)
                        .addValue("status", status);

                int resultCreate = superappJdbcTemplate.update(sqlCreate, paramsCreate);
                logger.info("Result create: {} | msisdn: {} | packageCode: {} | status: {}", resultCreate, msisdn, packageCode, status);
            } else {
                String sqlUpdate = "UPDATE lw_user_package SET status = :status WHERE msisdn = :msisdn and package_code = :packageCode";

                MapSqlParameterSource paramsUpdate = new MapSqlParameterSource()
                        .addValue("msisdn", msisdn)
                        .addValue("packageCode", packageCode)
                        .addValue("status", status);

                int resultUpdate = superappJdbcTemplate.update(sqlUpdate, paramsUpdate);
                logger.info("Result update: {} | msisdn: {} | packageCode: {} | status: {}", resultUpdate, msisdn, packageCode, status);
            }
        } catch (Exception e) {
            logger.error("Exe: {} | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
        }
    }
}
