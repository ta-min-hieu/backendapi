package com.ringme.superapp.api.dao.mysql.telemor;

import com.ringme.superapp.api.dao.mysql.entity.telemor.TelemorStore;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
@Repository
public class TelemorApiDao {
    private static final Logger logger = LogManager.getLogger(TelemorApiDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate jdbcTemplateTelemorApi;


    public List<TelemorStore> getAllStoreList() {
        List<TelemorStore> telemorStoreList = new ArrayList<>();
        try {
            String sqlCMD = "select * from `selfcare_store_list`";
            Map<String, Object> paramMap = new HashMap<String, Object>();
            telemorStoreList = jdbcTemplateTelemorApi.query(sqlCMD, paramMap, new RowMapper<TelemorStore>() {
                @Override
                public TelemorStore mapRow(ResultSet resultSet, int i) throws SQLException {
                    TelemorStore telemorStore = new TelemorStore();
                    telemorStore.setAddress(resultSet.getString("address"));
                    telemorStore.setName(resultSet.getString("name"));
                    telemorStore.setCenter(resultSet.getString("center"));
                    telemorStore.setLatitude(resultSet.getString("latitude"));
                    telemorStore.setLongitude(resultSet.getString("longitude"));
                    telemorStore.setOpen_time(resultSet.getString("open_time"));
                    telemorStore.setHotline(resultSet.getString("hotline"));
                    return telemorStore;
                }
            });
            return telemorStoreList;
        } catch (Exception e) {
            logger.error("getUserPackage: " + e.getMessage(), e);
        }
        return null;
    }

    public boolean insertLogReg(String msisdn, String vas_type, String package_name, String channel, String action_type,
                                int http_code, int reg_code) {
        String log  = "[TelemorApiDao]|insertLogReg|msisdn|" + msisdn + "|vas_type|" + vas_type + "|package_name|" + package_name
                + "|channel|" + channel + "|action_type|" + action_type;
        try {
            String sql = "INSERT INTO reg_log(msisdn, vas_type, package_name, channel, action_type, http_code, reg_code, create_date) "
                    + "VALUES(:msisdn, :vas_type, :package_name, :channel, :action_type, :http_code, :reg_code, NOW())";
            logger.info("[APPDAO]|saveAppLog|sql=" + sql);

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("vas_type", vas_type);
            paramMap.put("package_name", package_name);
            paramMap.put("channel", channel);
            paramMap.put("action_type", action_type);
            paramMap.put("http_code", http_code);
            paramMap.put("reg_code", reg_code);

            jdbcTemplateTelemorApi.update(sql, paramMap);
            return true;
        } catch (Exception ex) {
            logger.error("insertLogReg: " + ex.getMessage(), ex);
        }
        logger.info(log);
        return false;
    }

    public boolean insertLogRegMps(String msisdn,String shortCode,String content,String code,String mess) {
        String log  = "[TelemorApiDao]|insertLogReg|msisdn|" + msisdn + "|shortCode|" + shortCode + "|content|" + content
                + "|code|" + code + "|mess|" + mess;
        try {
            String sql = "INSERT INTO reg_mps_log(msisdn, shortCode, content, code, mess, create_date) "
                    + "VALUES(:msisdn, :shortCode, :content, :code, :mess, NOW())";
            logger.info("[APPDAO]|saveAppLog|sql=" + sql);

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("msisdn", msisdn);
            paramMap.put("shortCode", shortCode);
            paramMap.put("content", content);
            paramMap.put("code", code);
            paramMap.put("mess", mess);

            jdbcTemplateTelemorApi.update(sql, paramMap);
            return true;
        } catch (Exception ex) {
            logger.error("insertLogRegMps: " + ex.getMessage(), ex);
        }
        logger.info(log);
        return false;
    }


    private Date getFutureDate(int increateDay) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 30);
        return cal.getTime();
    }
}
