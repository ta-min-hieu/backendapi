package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.VasRegEntity;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
@Log4j2
public class VasRegDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    NamedParameterJdbcTemplate superappNamedJdbcTemplate;

    public void saveLogVasReg(VasRegEntity vasRegEntity) {
        try {
            String SQL = "INSERT INTO log_register_package(msisdn, receiver, package_type, package_name, payment_method, transactionId, status, des, error_code, transactionId_lumicash, amount, fail_step, created_at, amount_init) " +
                    " VALUES(:msisdn, :receiver, :package_type, :package_name, :payment_method, :transactionId, :status, :desc, :error_code, :transactionId_lumicash, :amount, :fail_step, :created_at, :amount_init)";
            int result = superappNamedJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", vasRegEntity.getMsisdn())
                    .addValue("receiver", vasRegEntity.getReceiver())
                    .addValue("package_type", vasRegEntity.getPackage_type())
                    .addValue("package_name", vasRegEntity.getPackage_name())
                    .addValue("payment_method", vasRegEntity.getPayment_method())
                    .addValue("transactionId", vasRegEntity.getTransactionId())
                    .addValue("status", vasRegEntity.getStatus())
                    .addValue("desc", vasRegEntity.getDesc())
                    .addValue("error_code", vasRegEntity.getError_code())
                    .addValue("transactionId_lumicash", vasRegEntity.getTransactionId_lumicash())
                    .addValue("amount", vasRegEntity.getAmount())
                    .addValue("fail_step", vasRegEntity.getFail_step())
                    .addValue("created_at", vasRegEntity.getCreated_at())
                    .addValue("amount_init", vasRegEntity.getAmount_init()));
            log.info("saveLogVasReg|DATA|" + vasRegEntity + "|Result|" + result);
        } catch (Exception e) {
            log.error("saveLogVasReg|DATA|" + vasRegEntity + "|Exception|" + e.getMessage(), e);
        }
    }

    public VasRegEntity getVasRegEntity(String transactionId) {
        String SQL = "SELECT * FROM log_register_package WHERE transactionId = :transactionId";
        try {
            List<VasRegEntity> list = superappNamedJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("transactionId", transactionId), new RowMapper<VasRegEntity>() {
                @Nullable
                @Override
                public VasRegEntity mapRow(ResultSet resultSet, int i) throws SQLException {
                    VasRegEntity vasReg = new VasRegEntity();
                    vasReg.setMsisdn(resultSet.getString("msisdn"));
                    vasReg.setReceiver(resultSet.getString("receiver"));
                    vasReg.setPackage_type(resultSet.getString("package_type"));
                    vasReg.setPackage_name(resultSet.getString("package_name"));
                    vasReg.setPayment_method(resultSet.getString("payment_method"));
                    vasReg.setCreated_at(resultSet.getString("created_at"));
                    vasReg.setDesc(resultSet.getString("des"));
                    vasReg.setTransactionId_lumicash(resultSet.getString("transactionId_lumicash"));
                    vasReg.setAmount(resultSet.getString("amount"));
                    vasReg.setFail_step(resultSet.getString("fail_step"));
                    vasReg.setAmount_init(resultSet.getString("amount_init"));
                    return vasReg;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getVasRegEntity|TransactionId|" + transactionId + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }
}
