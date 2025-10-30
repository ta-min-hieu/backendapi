package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.LumicashConfig;
import com.ringme.superapp.api.dao.mysql.entity.LumicashUser;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
@Log4j2
public class LumicashDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public void saveLumicashUser(LumicashUser lumicashUser) {
        String SQL = "INSERT INTO lumicash_user(msisdn, username, token, id_number, iat, exp, actived) " +
                "VALUES (:msisdn, :username, :token, :id_number, :iat, :exp, :actived)";
        try {
            MapSqlParameterSource mapSqlParameterSource = new MapSqlParameterSource()
                    .addValue("msisdn", lumicashUser.getMsisdn())
                    .addValue("username", lumicashUser.getUsername())
                    .addValue("token", lumicashUser.getToken())
                    .addValue("iat", lumicashUser.getIat())
                    .addValue("exp", lumicashUser.getExp())
                    .addValue("id_number", lumicashUser.getIdNumber())
                    .addValue("actived",lumicashUser.getActived());
            int result = superappJdbcTemplate.update(SQL, mapSqlParameterSource);
            log.info("saveLumicashUser|Data|" + lumicashUser + "|Insert|" + result);
        } catch (Exception e) {
            log.error("saveLumicashUser|Data|" + lumicashUser + "|Exception|" + e.getMessage(), e);
        }
    }

    @CachePut(cacheManager = "rc", cacheNames = "rc24h", key = "'link-acc:'+#lumicashUser.msisdn")
    public int updateLumicashUser(LumicashUser lumicashUser) {
        String SQL_UPDATE = "UPDATE lumicash_user SET actived = :actived, token = :token " +
                " WHERE msisdn = :msisdn";
        try {
            MapSqlParameterSource mapSqlParameterSource = new MapSqlParameterSource()
                    .addValue("msisdn", lumicashUser.getMsisdn())
                    .addValue("token", lumicashUser.getToken())
                    .addValue("actived", lumicashUser.getActived());
            int result = superappJdbcTemplate.update(SQL_UPDATE, mapSqlParameterSource);
            if (result == 0) {
                saveLumicashUser(lumicashUser);
            }
            log.info("updateLumicashUser|Data|" + lumicashUser + "|Update|" + result);
        } catch (Exception e) {
            log.error("updateLumicashUser|Data|" + lumicashUser + "|Exception|" + e.getMessage(), e);
        }
        return lumicashUser.getActived();
    }

    public int checkLinkAccount(String msisdn) {
        String SQL = "SELECT actived FROM lumicash_user WHERE msisdn = :username AND actived = 1";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", msisdn), new RowMapper<Integer>() {
                @Nullable
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int actived = resultSet.getInt("actived");
                    return actived;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("checkLinkAccount|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'lumicash-acc:'+#fromMsisdn", unless = "#result==null")
    public LumicashUser getLumicashUser(String fromMsisdn) {
        String SQL = "SELECT * FROM lumicash_user WHERE msisdn = :msisdn AND actived = 1;";
        try {
            List<LumicashUser> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", fromMsisdn), new RowMapper<LumicashUser>() {
                @Nullable
                @Override
                public LumicashUser mapRow(ResultSet resultSet, int i) throws SQLException {
                    LumicashUser lumicashUser = new LumicashUser();
                    lumicashUser.setMsisdn(resultSet.getString("msisdn"));
                    lumicashUser.setUsername(resultSet.getString("username"));
                    lumicashUser.setActived(resultSet.getInt("actived"));
                    lumicashUser.setExp(resultSet.getString("exp"));
                    lumicashUser.setIat(resultSet.getString("iat"));
                    lumicashUser.setIdNumber(resultSet.getString("id_number"));
                    lumicashUser.setToken(resultSet.getString("token"));
                    lumicashUser.setAccountId(resultSet.getString("accountId"));
                    lumicashUser.setAccountName(resultSet.getString("accountName"));
                    lumicashUser.setAccountCode(resultSet.getString("accountCode"));
                    lumicashUser.setRoleId(resultSet.getString("roleId"));
                    return lumicashUser;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getLumicashUser|Msisdn|" + fromMsisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public List<LumicashConfig> getLumicashConfig() {
        String SQL = "SELECT * FROM lumicash_config WHERE active = 1";
        try {
            List<LumicashConfig> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<LumicashConfig>() {
                @Nullable
                @Override
                public LumicashConfig mapRow(ResultSet resultSet, int i) throws SQLException {
                    LumicashConfig lumicashConfig = new LumicashConfig();
                    lumicashConfig.setId(resultSet.getInt("id"));
                    lumicashConfig.setType(resultSet.getString("type"));
                    lumicashConfig.setValue(resultSet.getString("value"));
                    lumicashConfig.setUnit(resultSet.getString("unit"));
                    return lumicashConfig;
                }
            });
            return list;
        } catch (Exception e) {
            log.error("getLumicashConfig|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    //    public LumicashUser checkHasAccount(String msisdn) {
//        String SQL = "SELECT * FROM lumicash_user WHERE msisdn = :msisdn AND accountId is not null";
//        try {
//            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
//                    .addValue("msisdn", msisdn), new RowMapper<String>() {
//                @Nullable
//                @Override
//                public String mapRow(ResultSet resultSet, int i) throws SQLException {
//                    String accountId = resultSet.getString("accountId");
//                    return accountId;
//                }
//            });
//            if (list.size() > 0) {
//                return list.get(0);
//            }
//        } catch (Exception e) {
//            log.error("checkHasAccount|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
//        }
//        return null;
//    }
    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'lumicash-acc:'+#fromMsisdn")
    public void getLumicashUserRemoveCache(String fromMsisdn) {

    }

    public void updateLumicashUserInfo(LumicashUser lumicashUser) {
        String SQL_UPDATE = "UPDATE lumicash_user SET username = :username, id_number = :id_number, accountId = :accountId, accountName = :accountName, " +
                " accountCode = :accountCode, roleId = :roleId" +
                " WHERE msisdn = :msisdn";
        String SQL_INSERT = "INSERT INTO lumicash_user(msisdn, id_number, username, accountId, accountName, accountCode,roleId)" +
                " VALUES(:msisdn, :id_number, :username, :accountId, :accountName, :accountCode, :roleId)";
        try {

            MapSqlParameterSource mapSqlParameterSource = new MapSqlParameterSource()
                    .addValue("accountId", lumicashUser.getAccountId())
                    .addValue("accountName", lumicashUser.getAccountName())
                    .addValue("accountCode", lumicashUser.getAccountCode())
                    .addValue("roleId", lumicashUser.getRoleId())
                    .addValue("msisdn", lumicashUser.getMsisdn())
                    .addValue("username", lumicashUser.getAccountName())
                    .addValue("id_number", lumicashUser.getIdNumber());
            int update_result = superappJdbcTemplate.update(SQL_UPDATE, mapSqlParameterSource);
            if (update_result == 0) {
                superappJdbcTemplate.update(SQL_INSERT, mapSqlParameterSource);
            }
        } catch (Exception e) {
            log.error("updateLumicashUserInfo|Data|" + lumicashUser + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateIdNumberLumicash(String msisdn, String idNumber) {
        String SQL = "UPDATE lumicash_user SET id_number = :id_number WHERE msisdn = :msisdn";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id_number", idNumber)
                    .addValue("msisdn", msisdn));
            log.info("updateIdNumberLumicash|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|" + result);
        } catch (Exception e) {
            log.error("updateIdNumberLumicash|Msisdn|" + msisdn + "|IdNumber|" + idNumber + "|Exception|" + e.getMessage(), e);
        }
    }

    public List<String> getErrorLumicashUser() {
        String SQL = " select msisdn from lumicash_user where id_number is null";
        try {
            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<String>() {
                @Nullable
                @Override
                public String mapRow(ResultSet resultSet, int i) throws SQLException {
                    String msisdn = resultSet.getString("msisdn");
                    return msisdn;
                }
            });
            return list;
        } catch (Exception e) {
            log.error("getErrorLumicashUser|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }
}
