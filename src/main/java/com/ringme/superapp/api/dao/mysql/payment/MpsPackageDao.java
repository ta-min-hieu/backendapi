package com.ringme.superapp.api.dao.mysql.payment;

import com.ringme.superapp.api.dao.mysql.entity.payment.MpsKey;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Log4j2
@Repository
public class MpsPackageDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    NamedParameterJdbcTemplate jdbcTemplate;

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsPackage:pkgCode:' + #pkgCode + ':partnerId:' + #partnerId")
    public MpsPackage getMPSPackageByCode(String pkgCode, int partnerId) {
        try {
            String sql = "SELECT * FROM tbl_mini_app_package_v2 WHERE code = :package_code and partner_id = :partnerId";

            SqlParameterSource namedParameters = new MapSqlParameterSource()
                    .addValue("package_code", pkgCode)
                    .addValue("partnerId", partnerId);
            List<MpsPackage> list = jdbcTemplate.query(sql, namedParameters, new RowMapper<MpsPackage>() {
                @Override
                public MpsPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return MpsPackage.builder()
                            .id(rs.getLong("id"))
                            .name(rs.getString("name"))
                            .code(rs.getString("code"))
                            .price(rs.getDouble("price"))
                            .status(rs.getInt("status"))
                            .description(rs.getString("description"))
                            .autoRenew(rs.getInt("auto_renew"))
                            .sms(rs.getInt("sms"))
                            .type(rs.getInt("type"))
                            .partnerId(rs.getInt("partner_id"))
                            .appId(rs.getInt("app_id"))
                            .ser(rs.getString("ser"))
                            .sub(rs.getString("sub"))
                            .command(rs.getString("command"))
                            .cate(rs.getString("cate"))
                            .cycle(rs.getInt("cycle"))
                            .build();
                }
            });

            if (CollectionUtils.isNotEmpty(list))
                return list.get(0);
        } catch (Exception e) {
            log.info("Error", e);
        }
        return null;
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsPackage:pkgCode:' + #pkgCode + ':partnerId:' + #partnerId")
    public void deleteCacheMPSPackageByCode(String pkgCode, int partnerId) {
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsPackage:sub:' + #sub + ':command:' + #command")
    public MpsPackage getMPSPackageBySub(String sub, String command) {
        try {
            String sql = "SELECT * FROM tbl_mini_app_package_v2 WHERE sub = :sub and command = :command and status = 2";

            SqlParameterSource namedParameters = new MapSqlParameterSource()
                    .addValue("sub", sub)
                    .addValue("command", command);
            List<MpsPackage> list = jdbcTemplate.query(sql, namedParameters, new RowMapper<MpsPackage>() {
                @Override
                public MpsPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return MpsPackage.builder()
                            .id(rs.getLong("id"))
                            .name(rs.getString("name"))
                            .code(rs.getString("code"))
                            .price(rs.getDouble("price"))
                            .status(rs.getInt("status"))
                            .description(rs.getString("description"))
                            .autoRenew(rs.getInt("auto_renew"))
                            .sms(rs.getInt("sms"))
                            .type(rs.getInt("type"))
                            .partnerId(rs.getInt("partner_id"))
                            .appId(rs.getInt("app_id"))
                            .sub(rs.getString("sub"))
                            .command(rs.getString("command"))
                            .cate(rs.getString("cate"))
                            .cycle(rs.getInt("cycle"))
                            .build();
                }
            });

            if (CollectionUtils.isNotEmpty(list))
                return list.get(0);
        } catch (Exception e) {
            log.info("Error", e);
        }
        return null;
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsPackage:sub:' + #sub + ':command:' + #command")
    public void deleteCacheMPSPackageBySub(String sub, String command) {
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsKey:sub:' + #sub")
    public MpsKey getMpsKeyBySub(String sub) {
        try {
            String sql = "SELECT * FROM mps_key WHERE sub = :sub";

            SqlParameterSource namedParameters = new MapSqlParameterSource()
                    .addValue("sub", sub);
            List<MpsKey> list = jdbcTemplate.query(sql, namedParameters, new RowMapper<MpsKey>() {
                @Override
                public MpsKey mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return MpsKey.builder()
                            .id(rs.getInt("id"))
                            .sub(rs.getString("sub"))
                            .privateKeyCP(rs.getString("private_key_cp"))
                            .publicKeyCP(rs.getString("public_key_cp"))
                            .publicKeyVT(rs.getString("public_key_vt"))
                            .build();
                }
            });
            if (CollectionUtils.isNotEmpty(list)) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.info("Error", e);
        }
        return null;
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'mpsKey:sub:' + #sub")
    public void deleteCacheMpsKeyBySub(String sub) {
    }

    public MpsPackage getPackageByCode(String code, String language) {
        try {
            String sql = "SELECT * FROM tbl_mini_app_package_v2 WHERE code = :code";

            SqlParameterSource namedParameters = new MapSqlParameterSource()
                    .addValue("code", code);
            List<MpsPackage> list = jdbcTemplate.query(sql, namedParameters, new RowMapper<MpsPackage>() {
                @Override
                public MpsPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return MpsPackage.builder()
                            .id(rs.getLong("id"))
                            .name(rs.getString("name"))
                            .code(rs.getString("code"))
                            .price(rs.getDouble("price"))
                            .status(rs.getInt("status"))
                            .description(language.equals("rn") ? rs.getString("des_rn") :
                                    language.equals("fr") ? rs.getString("des_fr") :
                                            rs.getString("description"))
                            .autoRenew(rs.getInt("auto_renew"))
                            .sms(rs.getInt("sms"))
                            .type(rs.getInt("type"))
                            .partnerId(rs.getInt("partner_id"))
                            .appId(rs.getInt("app_id"))
                            .ser(rs.getString("ser"))
                            .sub(rs.getString("sub"))
                            .command(rs.getString("command"))
                            .cate(rs.getString("cate"))
                            .cycle(rs.getInt("cycle"))
                            .build();
                }
            });

            if (CollectionUtils.isNotEmpty(list))
                return list.get(0);
        } catch (Exception e) {
            log.info("Error", e);
        }
        return null;
    }
}
