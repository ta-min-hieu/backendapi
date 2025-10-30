package com.ringme.superapp.api.dao.mysql.payment;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.payment.MiniAppRewardHistory;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dao.mysql.entity.payment.UserMpsSubscription;
import com.ringme.superapp.api.dto.payment.PackageInfo;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Log4j2
@Repository
public class PaymentLogDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    NamedParameterJdbcTemplate jdbcTemplate;
    @Autowired
    AppConfig appConfig;

    public boolean save(PaymentLog paymentLog) {
        try {
            String SQL = "INSERT INTO tbl_payment_history (user_id, msisdn, partner_id, app_id, type, amount, " +
                    "package_code, partner_tx, lumitel_tx, status, detail, otp, expired_at, sub, command, cate, payment_type, error_code) " +
                    "VALUES (:user_id, :msisdn, :partner_id, :app_id, :type, :amount, :package_code, :partner_tx" +
                    ", :lumitel_tx, :status, :detail, :otp, :expired_at, :sub, :command, :cate, :payment_type, :error_code)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("user_id", paymentLog.getUserId());
            paramMap.put("msisdn", paymentLog.getUserPhone());
            paramMap.put("partner_id", paymentLog.getPartnerId());
            paramMap.put("app_id", paymentLog.getMiniAppId());
            paramMap.put("type", paymentLog.getType());
            paramMap.put("amount", paymentLog.getAmount());
            paramMap.put("package_code", paymentLog.getPackageCode());
            paramMap.put("partner_tx", paymentLog.getPartnerTransaction());
            paramMap.put("lumitel_tx", paymentLog.getLumitelTransaction());
            paramMap.put("status", paymentLog.getStatus());
            paramMap.put("detail", paymentLog.getNote());
            paramMap.put("otp", paymentLog.getOtp());
            paramMap.put("expired_at", paymentLog.getExpiredAt());
            paramMap.put("sub", paymentLog.getSub());
            paramMap.put("command", paymentLog.getCommand());
            paramMap.put("cate", paymentLog.getCate());
            paramMap.put("payment_type", paymentLog.getPaymentType());
            paramMap.put("error_code", paymentLog.getErrorCode());
            jdbcTemplate.update(SQL, paramMap);

            log.info("SUCCESS paymentLog|{}", paymentLog);
            return true;
        } catch (Exception e) {
            log.error("Failed paymentLog|{}|{}", paymentLog, e.getMessage(), e);
            return false;
        }
    }

    public PaymentLog getPaymentLogByPartnerTx(Integer partnerId, String partnerTrx) {
        String sql = "SELECT * FROM tbl_payment_history WHERE partner_id= :partner_id AND partner_tx = :partner_tx ORDER BY created_at desc;";

        SqlParameterSource namedParameters = new MapSqlParameterSource("partner_tx", partnerTrx).addValue("partner_id", partnerId);
        return jdbcTemplate.query(sql, namedParameters,  resultSet -> {
            if(resultSet.next()) {
                return paymentLogMapping(resultSet);
            }
            return null;
        });
    }

    public List<PaymentLog> getPaymentLogCallPartnerErrorByDate(String dateStart, String dateEnd) {
        String sql = "SELECT * FROM superapp_cms.tbl_payment_history " +
                "where status = 200 and call_partner_status = -1 " +
                "and created_at >= :dateStart and created_at <= :dateEnd order by created_at asc";

        SqlParameterSource namedParameters = new MapSqlParameterSource()
                .addValue("dateStart", dateStart)
                .addValue("dateEnd", dateEnd);

        return jdbcTemplate.query(sql, namedParameters,
                (resultSet, i) -> {
                    return paymentLogMapping(resultSet);
                });
    }

    public Integer update(PaymentLog paymentLog) {
        try {
            String sql = "UPDATE tbl_payment_history " +
                    " SET status = :status, detail = :detail, lumitel_tx = :lumitel_tx, command = :command, cate = :cate, error_code = :error_code, amount = :amount " +
                    " WHERE id = :id and status != 200";

            MapSqlParameterSource mapValues = new MapSqlParameterSource()
                    .addValue("id", paymentLog.getId())
                    .addValue("status", paymentLog.getStatus())
                    .addValue("detail", paymentLog.getNote())
                    .addValue("command", paymentLog.getCommand())
                    .addValue("cate", paymentLog.getCate())
                    .addValue("error_code", paymentLog.getErrorCode())
                    .addValue("amount", paymentLog.getAmount())
                    .addValue("lumitel_tx", paymentLog.getLumitelTransaction());
            jdbcTemplate.update(sql, mapValues);

            return 1;
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
        return 0;
    }

    public void updateCallApiPartnerStatus(PaymentLog paymentLog) {
        try {
            String sql = "UPDATE tbl_payment_history " +
                    "SET call_partner_at = :call_partner_at, call_partner_status = :call_partner_status " +
                    "WHERE partner_id = :partner_id and partner_tx = :partner_tx";

            MapSqlParameterSource mapValues = new MapSqlParameterSource()
                    .addValue("id", paymentLog.getId())
                    .addValue("call_partner_at", paymentLog.getCallPartnerAt())
                    .addValue("call_partner_status", paymentLog.getCallPartnerStatus())
                    .addValue("partner_id", paymentLog.getPartnerId())
                    .addValue("partner_tx", paymentLog.getPartnerTransaction());
            int rs = jdbcTemplate.update(sql, mapValues);
            if(rs > 0)
                log.info("Success paymentLog|{}", paymentLog);
            else
                log.info("Failed update: {} row, paymentLog|{}", rs, paymentLog);
        } catch (Exception e) {
            log.error("ERROR paymentLog|{}|{}", paymentLog, e.getMessage(), e);
        }
    }

    private PaymentLog paymentLogMapping(ResultSet rs) throws SQLException {
        return PaymentLog.builder()
                .id(rs.getLong("id"))
                .userId(rs.getString("user_id"))
                .userPhone(rs.getString("msisdn"))
                .partnerId(rs.getInt("partner_id"))
                .miniAppId(rs.getInt("app_id"))
                .type(rs.getInt("type"))
                .amount(rs.getDouble("amount"))
                .packageCode(rs.getString("package_code"))
                .partnerTransaction(rs.getString("partner_tx"))
                .lumitelTransaction(rs.getString("lumitel_tx"))
                .status(rs.getInt("status"))
                .note(rs.getString("detail"))
                .otp(rs.getString("otp"))
                .expiredAt(rs.getDate("expired_at"))
                .paymentType(rs.getInt("payment_type"))
                .errorCode(rs.getString("error_code"))
                .build();
    }

    public boolean save(UserMpsSubscription u) {
        try {
            String SQL = "INSERT INTO `user_mps_subscription` (`phone`, `package_code`, `status`, `sub`, `expired_at`, `registration_at`, `renew_at`) " +
                    "VALUES (:phone, :package_code, :status, :sub, :expired_at, :registration_at, :renew_at)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("phone", u.getPhone());
            paramMap.put("package_code", u.getPackageCode());
            paramMap.put("status", u.getStatus());
            paramMap.put("sub", u.getSub());
            paramMap.put("expired_at", u.getExpiredAt());
            paramMap.put("renew_at", u.getRenewAt());
            paramMap.put("registration_at", u.getRegistrationAt());
            jdbcTemplate.update(SQL, paramMap);

            log.info("SUCCESS user|{}", u);
            return true;
        } catch (Exception e) {
            log.info("EROR failed to save UserMpsSubscription|{}|{}", u, e.getMessage(), e);
            return false;
        }
    }

    public void update(UserMpsSubscription u) {
        try {
            String sql = "UPDATE user_mps_subscription " +
                    "SET expired_at = :expired_at, status = :status, registration_at = :registration_at, renew_at = :renew_at " +
                    "WHERE phone = :phone and sub = :sub";

            MapSqlParameterSource mapValues = new MapSqlParameterSource()
                    .addValue("expired_at", u.getExpiredAt())
                    .addValue("registration_at", u.getRegistrationAt())
                    .addValue("renew_at", u.getRenewAt())
                    .addValue("phone", u.getPhone())
                    .addValue("status", u.getStatus())
                    .addValue("sub", u.getSub());
            jdbcTemplate.update(sql, mapValues);

            log.info("SUCCESS user|{}", u);
        } catch (Exception e) {
            log.error("ERROR user|{}|{}", u, e.getMessage(), e);
        }
    }

    public UserMpsSubscription getUserMpsSubscription(String phone, String sub) {
        String sql = "SELECT * FROM user_mps_subscription WHERE phone = :phone and sub = :sub";

        SqlParameterSource namedParameters = new MapSqlParameterSource("phone", phone).addValue("sub", sub);
        return jdbcTemplate.query(sql, namedParameters,  resultSet -> {
            if(resultSet.next()) {
                return userMpsSubscriptionMapping(resultSet);
            }
            return null;
        });
    }

    private UserMpsSubscription userMpsSubscriptionMapping(ResultSet rs) throws SQLException {
        return UserMpsSubscription.builder()
                .id(rs.getInt("id"))
                .phone(rs.getString("phone"))
                .packageCode(rs.getString("package_code"))
                .status(rs.getInt("status"))
                .sub(rs.getString("sub"))
                .expiredAt(rs.getDate("expired_at"))
                .renewAt(rs.getDate("renew_at"))
                .build();
    }

    @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'PackagesByMsisdn:' + #msisdn")
    public void clearCachePackagesByMsisdn(String msisdn) {
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'PackagesByMsisdn:' + #msisdn")
    public List<PackageInfo> getPackagesByMsisdn(String msisdn) {
        String sql = "SELECT a.id `app_id`, a.name `app_name`, p.price `price`, p.description `des`, p.code `package_code`, " +
                "u.registration_at `registration_at`, a.icon `icon`, u.status `status`, u.expired_at `expired_at`, p.type `type`, p.partner_id `partner_id` " +
                "FROM user_mps_subscription u " +
                "inner join tbl_mini_app_package_v2 p on u.package_code = p.code " +
                "inner join tbl_mini_app_v2 a on p.app_id = a.id " +
                "WHERE phone = :phone and u.status != 0 order by registration_at desc";

        return jdbcTemplate.query(sql, new MapSqlParameterSource().addValue("phone", msisdn),
                (resultSet, i) -> {
                    PackageInfo o = new PackageInfo();
                    o.setMiniappId(resultSet.getInt("app_id"));
                    o.setMiniappName(resultSet.getString("app_name"));
                    o.setDescribe(resultSet.getString("des"));
                    o.setPrice(resultSet.getDouble("price"));
                    o.setRegistrationAt(resultSet.getDate("registration_at"));
                    o.setPackageCode(resultSet.getString("package_code"));
                    o.setMiniappIcon(appConfig.getDomain_game_html5_media() + resultSet.getString("icon"));
                    o.setStatus(resultSet.getInt("status"));
                    o.setExpiredAt(resultSet.getDate("expired_at"));
                    o.setType(resultSet.getInt("type"));
                    o.setPartnerId(resultSet.getInt("partner_id"));
                    return o;
                });
    }

    public MiniAppRewardHistory getMiniappRewardHistoryByPartnerTx(int partnerId, String partnerTrx) {
        String sql = "SELECT * FROM miniapp_reward_history WHERE partner_id = :partner_id AND partner_transaction = :partner_transaction";

        SqlParameterSource namedParameters = new MapSqlParameterSource("partner_transaction", partnerTrx).addValue("partner_id", partnerId);
        return jdbcTemplate.query(sql, namedParameters,  rs -> {
            if(rs.next()) {
                return MiniAppRewardHistory.builder()
                        .id(rs.getLong("id"))
                        .partnerTransaction(rs.getString("partner_transaction"))
                        .partnerId(rs.getInt("partner_id"))
                        .miniappId(rs.getInt("miniapp_id"))
                        .status(rs.getInt("status"))
                        .requestId(rs.getString("request_id"))
                        .desMobile(rs.getString("des_mobile"))
                        .transAmount(rs.getDouble("trans_amount"))
                        .content(rs.getString("content"))
                        .description(rs.getString("description"))
                        .response(rs.getString("response"))
                        .build();
            }
            return null;
        });
    }

    public void save(MiniAppRewardHistory obj) {
        try {
            String SQL = "INSERT INTO `miniapp_reward_history` (`partner_transaction`, `partner_id`, `miniapp_id`, `status`, " +
                    "`request_id`, `des_mobile`, `trans_amount`, `content`, `description`, `response`)" +
                    "VALUES (:partner_transaction, :partner_id, :miniapp_id, :status, :request_id, :des_mobile, :trans_amount, " +
                    ":content, :description, :response)";

            Map<String, Object> paramMap = new HashMap<String, Object>();
            paramMap.put("partner_transaction", obj.getPartnerTransaction());
            paramMap.put("partner_id", obj.getPartnerId());
            paramMap.put("miniapp_id", obj.getMiniappId());
            paramMap.put("status", obj.getStatus());
            paramMap.put("request_id", obj.getRequestId());
            paramMap.put("des_mobile", obj.getDesMobile());
            paramMap.put("trans_amount", obj.getTransAmount());
            paramMap.put("content", obj.getContent());
            paramMap.put("description", obj.getDescription());
            paramMap.put("response", obj.getResponse());
            jdbcTemplate.update(SQL, paramMap);

            log.info("SUCCESS MiniAppRewardHistory|{}", obj);
        } catch (Exception e) {
            log.error("Failed MiniAppRewardHistory|{}|{}", obj, e.getMessage(), e);
        }
    }

    public void update(MiniAppRewardHistory obj) {
        try {
            String sql = "UPDATE miniapp_reward_history " +
                    "SET status = :status, request_id = :request_id, des_mobile = :des_mobile, response = :response " +
                    "WHERE partner_transaction = :partner_transaction and partner_id = :partner_id";

            MapSqlParameterSource mapValues = new MapSqlParameterSource()
                    .addValue("partner_transaction", obj.getPartnerTransaction())
                    .addValue("partner_id", obj.getPartnerId())
                    .addValue("status", obj.getStatus())
                    .addValue("request_id", obj.getRequestId())
                    .addValue("des_mobile", obj.getDesMobile())
                    .addValue("response", obj.getResponse());
            jdbcTemplate.update(sql, mapValues);

            log.info("SUCCESS MiniAppRewardHistory|{}", obj);
        } catch (Exception e) {
            log.error("ERROR MiniAppRewardHistory|{}|{}", obj, e.getMessage(), e);
        }
    }
}
