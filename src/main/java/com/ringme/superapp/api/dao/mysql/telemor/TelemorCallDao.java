package com.ringme.superapp.api.dao.mysql.telemor;


import com.ringme.superapp.api.dao.mysql.entity.telemor.UserBalanceTelemor;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
//Test commit
@Repository
public class TelemorCallDao {
    private static final Logger logger = LogManager.getLogger(TelemorCallDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappNamedJdbcTemplate;


    public boolean insertNewUserBalanceCallAndSMSOut(String user) {
        try {

            String sql = "INSERT INTO user_balance (user, package_id, start_charge_date, end_charge_date,call_remaining, sms_remaining, active)"
                    + " VALUES (:username, :package_id,:start_charge_date,:end_charge_date,:call_remaining,:sms_remaining,:active)";
            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("username", user);
            paramMap.put("package_id", 1);
            paramMap.put("start_charge_date", new Date());
            paramMap.put("end_charge_date", getFutureDate(30));
            paramMap.put("call_remaining", 600);
            paramMap.put("sms_remaining", 10);
            paramMap.put("active", 1);
            superappNamedJdbcTemplate.update(sql, paramMap);
            return true;
        } catch (Exception e) {
            logger.error("Insert user error:" + e.getMessage(), e);
        }
        return false;
    }

    public List<UserBalanceTelemor> getUserBalance(String user) {
        List<UserBalanceTelemor> listAllUserBalance = new ArrayList<>();
        try {
            String sqlCMD = "select * from telemor_sms_call.`user_balance` a  where a.`user` = :user and active =:active and now() <= a.`end_charge_date`";
            SqlParameterSource nameParameterSource = new MapSqlParameterSource("user", user)
                    .addValue("active", 1);

            listAllUserBalance = superappNamedJdbcTemplate.query(sqlCMD, nameParameterSource,
                    new RowMapper<UserBalanceTelemor>() {
                        @Override
                        public UserBalanceTelemor mapRow(ResultSet rs, int rowNum) throws SQLException {
                            UserBalanceTelemor userBalanceTelemor = new UserBalanceTelemor();
                            userBalanceTelemor.setUser(rs.getString("user"));
                            userBalanceTelemor.setPackage_id(rs.getInt("package_id"));
                            userBalanceTelemor.setStart_charge_date(rs.getDate("start_charge_date"));
                            userBalanceTelemor.setEnd_charge_date(rs.getDate("end_charge_date"));
                            userBalanceTelemor.setCall_remaining(rs.getInt("call_remaining"));
                            userBalanceTelemor.setSms_remaining(rs.getInt("sms_remaining"));
                            userBalanceTelemor.setActive(rs.getInt("active"));
                            return userBalanceTelemor;
                        }
                    });
            return listAllUserBalance;
        } catch (Exception e) {
            logger.error("getUserBalance: " + e.getMessage(), e);
        }
        return listAllUserBalance;
    }

    public void updateUserSMSRemaining(String user, int packageId, double inc) {
        try {
            String sql = "update telemor_sms_call.`user_balance` a  set sms_remaining = sms_remaining + :inc  where a.`user` = :user and package_id = :packageId and ((sms_remaining + :inc) > 0)";
            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("user", user);
            paramMap.put("packageId", packageId);
            paramMap.put("inc", inc);
            superappNamedJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("updateUserSMSRemaining: " + e.getMessage(), e);
        }

    }


    public void updateUserCallRemaining(String user, int packageId, double inc) {
        try {
            String sql = "update telemor_sms_call.`user_balance` a  set call_remaining = call_remaining + :inc  where a.`user` = :user and package_id = :packageId and ((call_remaining + :inc) > 0)";
            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("user", user);
            paramMap.put("packageId", packageId);
            paramMap.put("inc", inc);
            superappNamedJdbcTemplate.update(sql, paramMap);
        } catch (Exception e) {
            logger.error("updateUserCallRemaining: " + e.getMessage(), e);
        }

    }


    public UserBalanceTelemor getUserBalanceByPackageId(String user, int package_id) {
        List<UserBalanceTelemor> userBalanceTelemorList = new ArrayList<>();
        try {
            String sqlCMD = "select * from telemor_sms_call.`user_balance` a  where a.`user` = :user and package_id = :package_id";
            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("user", user);
            paramMap.put("package_id", package_id);
            userBalanceTelemorList = superappNamedJdbcTemplate.query(sqlCMD, paramMap,
                    new RowMapper<UserBalanceTelemor>() {
                        @Override
                        public UserBalanceTelemor mapRow(ResultSet rs, int rowNum) throws SQLException {
                            UserBalanceTelemor userBalanceTelemor = new UserBalanceTelemor();
                            userBalanceTelemor.setUser(rs.getString("user"));
                            userBalanceTelemor.setPackage_id(rs.getInt("package_id"));
                            userBalanceTelemor.setStart_charge_date(rs.getDate("start_charge_date"));
                            userBalanceTelemor.setEnd_charge_date(rs.getDate("end_charge_date"));
                            userBalanceTelemor.setCall_remaining(rs.getInt("call_remaining"));
                            userBalanceTelemor.setSms_remaining(rs.getInt("sms_remaining"));
                            userBalanceTelemor.setActive(rs.getInt("active"));
                            return userBalanceTelemor;
                        }
                    });
            return userBalanceTelemorList.size() > 0 ? userBalanceTelemorList.get(0) : null;
        } catch (Exception e) {
            logger.error("getUserBalance: " + e.getMessage(), e);
        }
        return null;
    }


    private Date getFutureDate(int increateDay) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 30);
        return cal.getTime();
    }


}
