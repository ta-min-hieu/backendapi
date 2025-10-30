package com.ringme.superapp.api.dao.mysql.payment;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dto.layout.LayoutMiniApp;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Log4j2
@Repository
public class MiniAppDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    NamedParameterJdbcTemplate cmsJdbcTemplate;

    @Autowired
    AppConfig appConfig;

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app:' + #miniAppId")
    public MiniApp getMiniAppById(Integer miniAppId) {
        String sql = "SELECT * FROM tbl_mini_app_v2 WHERE id = :miniAppId";

        SqlParameterSource namedParameters = new MapSqlParameterSource("miniAppId", miniAppId);
        return cmsJdbcTemplate.query(sql, namedParameters, resultSet -> {
            if (resultSet.next()) {
                return mappingMiniAppValue(resultSet);
            }
            return null;
        });
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'mini-app:' + #miniAppId")
    public void deleteCacheMiniAppByAppId(Integer miniAppId) {
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'approved-mini-app'")
    public List<MiniApp> getApprovedMiniApps() {
        String SQL = "SELECT * FROM tbl_mini_app_v2 where status = 2 order by display_order asc, created_at desc";

        List<com.ringme.superapp.api.dao.mysql.entity.MiniApp> list = cmsJdbcTemplate.query(SQL, new MapSqlParameterSource(), (resultSet, i) -> mappingMiniAppValue(resultSet));
        log.info("Data|" + list.size());
        return list;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'all-mini-app'")
    public List<MiniApp> getAllMiniApps() {
        String SQL = "SELECT * FROM tbl_mini_app_v2 WHERE status in (1, 2) ORDER BY status asc, display_order ASC, created_at ASC;";

        return cmsJdbcTemplate.query(SQL, new MapSqlParameterSource(), (resultSet, i) -> mappingMiniAppValue(resultSet));
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m",
            key = "'mini-app-by-conditions' + ':' + T(java.lang.String).join(',', #status) + ':' + T(java.lang.String).join(',', #type) + ':' + #page + ':' + #size")
    public List<LayoutMiniApp> getMiniAppsByConditions(List<String> status, List<String> type, Integer page, Integer size) {
        long start = System.currentTimeMillis();
        try {
            String SQL = "SELECT * FROM tbl_mini_app_v2 WHERE status in (:status) and type in (:type) " +
                    "ORDER BY status asc, display_order ASC, created_at ASC ";
//                    "LIMIT :offset, :limit ";

            Map<String, Object> params = new HashMap<>();
            params.put("status", status);
            params.put("type", type);
//            params.put("offset", page * size);
//            params.put("limit", size);

            List<LayoutMiniApp> layoutMiniApps = cmsJdbcTemplate.query(SQL, params, (rs, i) -> {
                String deeplink =  rs.getString("url");
                if (rs.getInt("type") != 1) {
                    deeplink = "https://my.lumitel.bi?m=miniapp&appid=" + rs.getLong("id") + "&ref=";
                }
                return LayoutMiniApp.builder()
                        .id(rs.getLong("id"))
                        .image(appConfig.getCdnDomainUrl() + rs.getString("icon"))
                        .deeplink(deeplink)
                        .title(rs.getString("name"))
                        .status(rs.getInt("status"))
                        .pId(rs.getInt("partner_id"))
                        .screenType(rs.getInt("screentype"))
                        .headerStyle(rs.getInt("ic_header_style"))
                        .type(rs.getInt("type"))
                        .isMiniAppWeb(rs.getInt("is_mini_app_web"))
                        .bannerWeb(appConfig.getCdnDomainUrl() + rs.getString("banner_web"))
                        .build();
            });

            log.info("status: {} |  type: {} | offset: {} | limit: {} | Exe: {}", status, type, page, size, System.currentTimeMillis() - start);
            return layoutMiniApps;
        } catch (Exception e) {
            log.error("status: {} |  type: {} | offset: {} | limit: {} | Exe: {} | Error: {}", status, type, page, size, System.currentTimeMillis() - start, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public List<LayoutMiniApp> getMiniAppsAddition(List<String> status, List<Long> id) {
        long start = System.currentTimeMillis();
        try {
            String SQL = "SELECT * FROM tbl_mini_app_v2 WHERE status in (:status) and id in (:id) " +
                    "ORDER BY status asc, display_order ASC, created_at ASC ";

            Map<String, Object> params = new HashMap<>();
            params.put("status", status);
            params.put("id", id);

            List<LayoutMiniApp> layoutMiniApps = cmsJdbcTemplate.query(SQL, params, (rs, i) -> {
                String deeplink =  rs.getString("url");
                if (rs.getInt("type") != 1) {
                    deeplink = "https://my.lumitel.bi?m=miniapp&appid=" + rs.getLong("id") + "&ref=";
                }
                return LayoutMiniApp.builder()
                        .id(rs.getLong("id"))
                        .image(appConfig.getCdnDomainUrl() + rs.getString("icon"))
                        .deeplink(deeplink)
                        .title(rs.getString("name"))
                        .status(rs.getInt("status"))
                        .pId(rs.getInt("partner_id"))
                        .screenType(rs.getInt("screentype"))
                        .headerStyle(rs.getInt("ic_header_style"))
                        .type(rs.getInt("type"))
                        .build();
            });

            log.info("status: {} |  id: {} | Exe: {}", status, id, System.currentTimeMillis() - start);
            return layoutMiniApps;
        } catch (Exception e) {
            log.error("status: {} |  id: {} | Exe: {} | Error: {}", status, id, System.currentTimeMillis() - start, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'partner:' + #partnerId")
    public Partner findById(Integer partnerId) {
        try {
            String sql = "SELECT id, name, status, token, description, webhook_url FROM tbl_partner_v2 " +
                    "WHERE id = :id AND status = 1;";

            SqlParameterSource namedParameters = new MapSqlParameterSource("id", partnerId);
            return cmsJdbcTemplate.query(sql, namedParameters, rs -> {
                if (rs.next())
                    return Partner.builder()
                            .id(rs.getInt("id"))
                            .name(rs.getString("name"))
                            .status(rs.getInt("status"))
                            .token(rs.getString("token"))
                            .description(rs.getString("description"))
//                            .callbackUrl(rs.getString("webhook_url"))
                            .build();
                return null;
            });
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
        return null;
    }

    public void deductAmountByAppId(Integer miniAppId, BigDecimal prepaidAmount, String transactionId) {
        try {
            String sql = "{CALL DeductAmountMiniApp(:miniAppId, :prepaidAmount)}";

            SqlParameterSource namedParameters = new MapSqlParameterSource()
                    .addValue("miniAppId", miniAppId)
                    .addValue("prepaidAmount", prepaidAmount);

            cmsJdbcTemplate.update(sql, namedParameters);

            log.info("SUCCESS transactionId|{}|miniAppId|{}|prepaidAmount|{}|", transactionId, miniAppId, prepaidAmount);
        } catch (Exception e) {
            log.error("Fail transactionId|{}|miniAppId|{}|prepaidAmount|{}|ERROR|{}", transactionId, miniAppId, prepaidAmount, e.getMessage(), e);
        }
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'partner-domains:' + #partnerId")
    public List<String> getDomainByPartnerId(int partnerId) {
        String sql = "SELECT pd.domain FROM tbl_partner_domain pd inner join tbl_partner_v2 p ON pd.partner_id = p.id WHERE partner_id = :partnerId AND  p.status = 1";
        SqlParameterSource namedParameters = new MapSqlParameterSource("partnerId", partnerId);
        return cmsJdbcTemplate.query(sql, namedParameters, (resultSet, i) -> resultSet.getString("domain"));
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'partner:' + #partnerId")
    public void clearPartnerCache(int partnerId) {

    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'partner-domains:' + #partnerId")
    public void clearDomainCache(int partnerId) {

    }

    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'approved-mini-app'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'approved-mini-app'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'all-mini-app'"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'all-mini-app'"),
    })

    public void clearAppCache() {

    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc24h", key = "'reviewer:' + #msisdn")
    public void clearReviewerCache() {

    }

    private MiniApp mappingMiniAppValue(ResultSet resultSet) throws SQLException {
        MiniApp miniApp = new MiniApp();
        miniApp.setId(resultSet.getInt("id"));
        miniApp.setTitle(resultSet.getString("name"));
        miniApp.setIcon(appConfig.getCdnDomainUrl() + resultSet.getString("icon"));
        miniApp.setPriority(resultSet.getInt("display_order"));
        miniApp.setType(resultSet.getInt("type"));
        miniApp.setStatus(resultSet.getInt("status"));
        miniApp.setDeeplink(resultSet.getString("url"));
        miniApp.setUrl(resultSet.getString("url"));
        miniApp.setPartnerId(resultSet.getInt("partner_id"));
        miniApp.setServiceId(resultSet.getLong("id"));
        miniApp.setIos_back_touch(resultSet.getInt("ios_back_touch"));
        miniApp.setIs_horizontal(resultSet.getInt("is_horizontal"));
        miniApp.setScreentype(resultSet.getInt("screentype"));
        miniApp.setIc_header_style(resultSet.getInt("ic_header_style"));
        miniApp.setPrepaidAmount(resultSet.getDouble("prepaid_amount"));
        miniApp.setEwalletCode(resultSet.getString("ewallet_code"));
        miniApp.setWalletUser(resultSet.getString("wallet_user"));
        miniApp.setWalletPass(resultSet.getString("wallet_pass"));
        miniApp.setWalletMackey(resultSet.getString("wallet_mackey"));
        miniApp.setCallbackUrl(resultSet.getString("callback_url"));
        return miniApp;
    }
}
