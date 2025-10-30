package com.ringme.superapp.api.dao.mysql;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.dao.mysql.entity.OASetupEntity;
import com.ringme.superapp.api.service.RedisService;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.concurrent.TimeUnit;

@Repository
@Log4j2
public class OASetupDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;
    @Autowired
    private RedisService redisService;

    public int saveOaSetup(OASetupEntity oaSetupEntity) {
        String SQL = "INSERT INTO users_oa_setup (id, msisdn, oa_id) VALUES (:id, :msisdn, :oa_id)\n" +
                "ON DUPLICATE KEY UPDATE id = VALUES(id);";
        try {
            String key = "oaSetup:" + oaSetupEntity.getMsisdn() + ":" + oaSetupEntity.getOa_id();
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", oaSetupEntity.getId())
                    .addValue("msisdn", oaSetupEntity.getMsisdn())
                    .addValue("oa_id", oaSetupEntity.getOa_id()));
            if (result == 1) {
                redisService.getRedisUICluster().delete(key);
                return 1;
            }
        } catch (Exception e) {
            log.info("getOaSetup|Msisdn|" + oaSetupEntity.getMsisdn() + "|OaId|" + oaSetupEntity.getOa_id() + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public OASetupEntity getOaSetup(String msisdn, String oa_id) {
        OASetupEntity oaSetupEntity = new OASetupEntity();
        oaSetupEntity.setMsisdn(msisdn);
        oaSetupEntity.setOa_id(oa_id);
        long start = System.currentTimeMillis();
        String SQL = "SELECT count(*) as count FROM users_oa_setup WHERE msisdn = :msisdn AND oa_id = :oa_id";
        try {
            String key = "oaSetup:" + msisdn + ":" + oa_id;
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                int count = superappJdbcTemplate.queryForObject(SQL, new MapSqlParameterSource()
                        .addValue("msisdn", msisdn)
                        .addValue("oa_id", oa_id), Integer.class);

                if (count > 0) {
                    oaSetupEntity.setStatus("0");
                } else {
                    oaSetupEntity.setStatus("1");
                }
                redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(oaSetupEntity));
                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                long proc = System.currentTimeMillis() - start;
                log.info("getOaSetup|ToRedis|Msisdn|" + msisdn + "|OAId|" + oa_id + "|Status|"
                        + oaSetupEntity.getStatus() + "|ExecuteTime|" + proc);
            } else {
                TypeToken<OASetupEntity> token = new TypeToken<OASetupEntity>() {
                };
                oaSetupEntity = new Gson().fromJson(redisResult, token.getType());
                long proc = System.currentTimeMillis() - start;
                log.info("getOaSetup|FromRedis|Msisdn|" + msisdn + "|OAId|" + oa_id + "|Status|"
                        + oaSetupEntity.getStatus() + "|ExecuteTime|" + proc);
            }
        } catch (Exception e) {
            log.info("getOaSetup|Msisdn|" + msisdn + "|OaId|" + oa_id + "|Exception|" + e.getMessage(), e);
        }
        return oaSetupEntity;
    }

    public void removeSetup(String msisdn, String oaId) {
        String SQL = "DELETE FROM users_oa_setup WHERE id = :id";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", msisdn + oaId));
            log.info("removeSetup|Msisdn|" + msisdn + "|OaId|" + oaId + "|" + result);
        } catch (Exception e) {
            log.error("removeSetup|Msisdn|" + msisdn + "|OaId|" + oaId + "|Exception|" + e.getMessage(), e);
        }
    }
}
