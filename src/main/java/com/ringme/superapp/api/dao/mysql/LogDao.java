package com.ringme.superapp.api.dao.mysql;

import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Log4j2
public class LogDao {
    public static final Logger logKpi = LogManager.getLogger("logKpi");
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public int saveLogKpi(String kpiName, String transactionTime, int status, int executeTime, String note) {
        String SQL = "INSERT INTO log_kpi (kpi_name, transaction_time, status, execute_time, note)" +
                " VALUES(:kpi_name, :transaction_time, :status, :execute_time, :note)";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("kpi_name", kpiName)
                    .addValue("transaction_time", transactionTime)
                    .addValue("status", status)
                    .addValue("execute_time", executeTime)
                    .addValue("note", note));
            logKpi.info("saveLogKpi|" + kpiName + "|" + transactionTime + "|" + status + "|" + executeTime + "|" + note + "|" + result);
        } catch (Exception e) {
            log.error("saveLogKpi|" + kpiName + "|" + transactionTime + "|" + status + "|" + executeTime + "|" + note + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int saveLogKpi(String kpiName, String startTime, int status, int executeTime, String note, String endTime, String transactionId) {
        String SQL = "INSERT INTO log_kpi (kpi_name, start_time, end_time, duration, status, note, transaction_id)" +
                " VALUES(:kpi_name, :start_time, :end_time, :duration, :status, :note, :transaction_id)";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("kpi_name", kpiName)
                    .addValue("start_time", startTime)
                    .addValue("end_time", endTime)
                    .addValue("duration", executeTime)
                    .addValue("status", status)
                    .addValue("note", note)
                    .addValue("transaction_id", transactionId));
            logKpi.info("saveLogKpi|" + kpiName + "|" + startTime + "|" + endTime + "|" + status + "|" + executeTime + "|" + note + "|" + transactionId + "|" + result);
        } catch (Exception e) {
            log.error("saveLogKpi|" + kpiName + "|" + startTime + "|" + endTime + "|" + status + "|" + executeTime + "|" + note + "|" + transactionId + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public void updateLogRegVas(String transactionId, String status, String errorCode) {
        try {
            String SQL = "UPDATE log_register_package SET status = :status, error_code = :error_code WHERE transactionId = :transactionId";
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("status", status)
                    .addValue("error_code", errorCode)
                    .addValue("transactionId", transactionId));
            log.info("updateLogRegVas|Transaction|" + transactionId + "|Status|" + status + "|ErrorCode|" + errorCode + "|" + result);
        } catch (Exception e) {
            log.error("updateLogRegVas|Transaction|" + transactionId + "|Status|" + status + "|ErrorCode|" + errorCode + "|Exception|" + e.getMessage(), e);
        }
    }

    public void clearLogDaily() {
        String SQL = "delete from log_kpi WHERE start_time < date_sub(now(), interval 15 day) order by start_time desc;";
        try {
            long start = System.currentTimeMillis();
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource());
            long proc = System.currentTimeMillis() - start;
            log.info("clearLogDaily|Total|" + result + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("clearLogDaily|Exception|" + e.getMessage(), e);
        }
    }
}
