package com.ringme.superapp.api.feature.luckywheel.dao;

import com.ringme.superapp.api.feature.luckywheel.dao.model.VasPackage;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.time.DateUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

@Repository
public class SynPackageDao {

    private static final Logger logger = LogManager.getLogger(SynPackageDao.class);
    private static final String LOG_PREFIX = "[SYN_PACKAGE] ";

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappNamedJdbcTemplate;

    public Date getDatetimeLatest(String vasType) {
        String sql = "SELECT created_at " +
                "FROM lw_add_turn_for_vas_log " +
                "WHERE vas_type = :vasType " +
                "ORDER BY created_at " +
                "DESC LIMIT 0,1 ";

        HashMap<String, Object> params = new HashMap<>();
        params.put("vasType", vasType);
        List<Date> list = superappNamedJdbcTemplate.query(sql, params, new RowMapper<Date>() {
            public Date mapRow(ResultSet rs, int rowNum) throws SQLException {
                return rs.getTimestamp("created_at");
            }
        });

        if (CollectionUtils.isNotEmpty(list)) {
            return list.get(0);
        }
        return DateUtils.addMinutes(new Date(), -10);
    }

    public int insertVasPackage(String vasType, List<VasPackage> list) {
        String sql = "INSERT INTO lw_add_turn_for_vas_log "
                + "(vas_type, msisdn, command, amount, turn, created_at, state, note) "
                + "VALUES(:vas_type, :msisdn, :command, :amount, :turn, :created_at, 0, :note)";

        List<MapSqlParameterSource> params = new ArrayList<>();
        for (VasPackage vas : list) {
            MapSqlParameterSource source = new MapSqlParameterSource();

            source.addValue("vas_type", vasType);
            source.addValue("msisdn", vas.getMsisdn());
            source.addValue("command", vas.getCommand());
            source.addValue("amount", vas.getAmount());
            source.addValue("turn", vas.getTurn());
            source.addValue("created_at", vas.getReceiveTime());
            source.addValue("note", vas.getNote());

            params.add(source);
        }
        MapSqlParameterSource[] itemsArray = new MapSqlParameterSource[list.size()];
        superappNamedJdbcTemplate.batchUpdate(sql, params.toArray(itemsArray));

        logger.info("Insert into insertVasPackage success with size : {}", list.size());
        return 0;
    }

    public List<VasPackage> getTopupTransaction(Date fromTime) {
        List<VasPackage> list = new ArrayList<>();
        try {
            String sql = "SELECT PRODUCT_NAME, CREATE_DATE, AMOUNT " +
                    "FROM \"TRANSACTION\" " +
                    "WHERE CREATE_DATE > :fromTime ";

            HashMap<String, Object> params = new HashMap<>();
            params.put("fromTime", fromTime);
            list = superappNamedJdbcTemplate.query(sql, params, new RowMapper<VasPackage>() {
                public VasPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    VasPackage secretCell = VasPackage.builder()
                            .vasType("TOPUP")
                            .msisdn("+670" + rs.getString("PRODUCT_NAME"))
                            .receiveTime(rs.getTimestamp("CREATE_DATE"))
                            .amount(rs.getInt("AMOUNT"))
                            .build();
                    return secretCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public List<VasPackage> getPackageTransaction(Date fromTime) {
        List<VasPackage> list = new ArrayList<>();
        try {
            String sql = "SELECT MSISDN, RECEIVE_TIME, UPPER(COMMAND) AS COMMAND " +
                    "FROM TRANS_BUY_PACKAGE " +
                    "WHERE UPPER(COMMAND) in ('DU', 'DJ', 'DY', 'FB2', 'FB', 'PJ50', 'PJ25', 'PJ', 'FB2', 'DI', 'KING', 'GO', '4G1', " +
                    " 'D1', 'DF', '4G3', '4G20', '4G50', 'DT', 'DP', 'DU4G7', 'DU4G30')" +
                    "   AND RECEIVE_TIME > :fromTime ";
            HashMap<String, Object> params = new HashMap<>();
            params.put("fromTime", fromTime);
            list = superappNamedJdbcTemplate.query(sql, params, new RowMapper<VasPackage>() {
                public VasPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    VasPackage secretCell = VasPackage.builder()
                            .vasType("PACKAGE")
                            .msisdn("+" + rs.getString("MSISDN"))
                            .receiveTime(rs.getTimestamp("RECEIVE_TIME"))
                            .command(rs.getString("COMMAND"))
                            .build();
                    return secretCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public boolean sumLuckyWheelReport(String reportDate) {
        try {
            String sql = "CALL proc_sumup_luckywheel_report(:reportDate)";
            SqlParameterSource namedParameters = new MapSqlParameterSource("reportDate", reportDate);
            superappNamedJdbcTemplate.update(sql, namedParameters);
            return true;
        } catch (Exception ex) {
            logger.info(ex.getMessage(), ex);
        }
        return false;
    }

    public List<VasPackage> getTopupTransactionV2(Date fromTime, Date toTime) {
        List<VasPackage> list = new ArrayList<>();
        try {
            String sql = "SELECT PRODUCT_NAME, CREATE_DATE, AMOUNT " +
                    "FROM \"TRANSACTION\" " +
                    "WHERE CREATE_DATE > :fromTime AND CREATE_DATE < :toTime";

            HashMap<String, Object> params = new HashMap<>();
            params.put("fromTime", fromTime);
            params.put("toTime", toTime);
            list = superappNamedJdbcTemplate.query(sql, params, new RowMapper<VasPackage>() {
                public VasPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    VasPackage secretCell = VasPackage.builder()
                            .vasType("TOPUP")
                            .msisdn("+670" + rs.getString("PRODUCT_NAME"))
                            .receiveTime(rs.getTimestamp("CREATE_DATE"))
                            .amount(rs.getInt("AMOUNT"))
                            .build();
                    return secretCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }

    public List<VasPackage> getPackageTransactionV2(Date fromTime, Date toTime) {
        List<VasPackage> list = new ArrayList<>();
        try {
            String sql = "SELECT MSISDN, RECEIVE_TIME, UPPER(COMMAND) AS COMMAND " +
                    "FROM TRANS_BUY_PACKAGE " +
                    "WHERE UPPER(COMMAND) in ('DU', 'DJ', 'DY', 'FB2', 'FB', 'PJ50', 'PJ25', 'PJ', 'FB2', 'DI', 'KING', 'GO', '4G1', " +
                    " 'D1', 'DF', '4G3', '4G20', '4G50', 'DT', 'DP', 'DU4G7', 'DU4G30')" +
                    "   AND RECEIVE_TIME > :fromTime AND RECEIVE_TIME < :toTime";
            HashMap<String, Object> params = new HashMap<>();
            params.put("fromTime", fromTime);
            params.put("toTime", toTime);
            list = superappNamedJdbcTemplate.query(sql, params, new RowMapper<VasPackage>() {
                public VasPackage mapRow(ResultSet rs, int rowNum) throws SQLException {
                    VasPackage secretCell = VasPackage.builder()
                            .vasType("PACKAGE")
                            .msisdn("+" + rs.getString("MSISDN"))
                            .receiveTime(rs.getTimestamp("RECEIVE_TIME"))
                            .command(rs.getString("COMMAND"))
                            .build();
                    return secretCell;
                }
            });
        } catch (Exception ex) {
            logger.error(ex.getMessage(), ex);
        }
        return list;
    }
}
