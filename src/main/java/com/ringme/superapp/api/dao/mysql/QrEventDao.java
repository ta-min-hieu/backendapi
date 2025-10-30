package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.QrCodeCheckin;
import com.ringme.superapp.api.dao.mysql.entity.QrCodeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class QrEventDao {
    private static final Logger logger = LogManager.getLogger(QrEventDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate jdbcTemplate;

    public QrCodeEvent getQrEventByIdAndStatus1(Long id ) {
        try {
            String sql = "SELECT * FROM qr_event qe where qe.id = :id and qe.status = 1";
            MapSqlParameterSource params = new MapSqlParameterSource()
                    .addValue("id", id);
            return jdbcTemplate.queryForObject(sql, params, new RowMapper<QrCodeEvent>() {
                @Override
                public QrCodeEvent mapRow(ResultSet resultSet, int i) throws SQLException {
                    return QrCodeEvent.builder()
                            .id(resultSet.getLong("id"))
                            .nameEvent(resultSet.getString("name_event"))
                            .startEvent(resultSet.getTimestamp("start_time"))
                            .endEvent(resultSet.getTimestamp("end_time"))
                            .messageBefore(resultSet.getString("message_before"))
                            .messageAfter(resultSet.getString("message_after"))
                            .build();
                }
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return null;
    }
//    public QrCodeEvent getTimeByIdEvent(String id){
//        try {
//            String sql = "SELECT qe.start_time, qe.end_time FROM qr_event qe where qe.id = :id ;";
//            MapSqlParameterSource params = new MapSqlParameterSource()
//                    .addValue("id", id);
//            return jdbcTemplate.queryForObject(sql, params, new RowMapper<QrCodeEvent>() {
//                @Override
//                public QrCodeEvent mapRow(ResultSet resultSet, int i) throws SQLException {
//                    return QrCodeEvent.builder()
//                            .startEvent(resultSet.getTimestamp("start_time"))
//                            .endEvent(resultSet.getTimestamp("end_time"))
//                            .build();
//                }
//            });
//        } catch (Exception e) {
//            logger.error(e.getMessage(), e);
//        }
//        return null;
//    }

    public QrCodeCheckin getQrCheckinByMsisdn(String msisdn, Long idEvent) {
        try {
            String sql = "SELECT * FROM qr_client_checkin where id_event = :id_event and msisdn = :msisdn;";
            MapSqlParameterSource params = new MapSqlParameterSource()
                    .addValue("id_event", idEvent)
                    .addValue("msisdn", msisdn);
            return jdbcTemplate.queryForObject(sql, params, new RowMapper<QrCodeCheckin>() {
                @Override
                public QrCodeCheckin mapRow(ResultSet resultSet, int i) throws SQLException {
                    return QrCodeCheckin.builder()
                            .idEvent(resultSet.getLong("id_event"))
                            .msisdn(resultSet.getString("msisdn"))
                            .timeCheckin(resultSet.getTimestamp("time_checkin"))
                            .build();
                }
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return null;
    }


    public Integer saveQrCodeCheckin(QrCodeCheckin qrCodeCheckin) {
        String sql = "INSERT INTO qr_client_checkin (id_event, msisdn, time_checkin) VALUE(:id_event, :msisdn, :time_checkin);";

        try {
            MapSqlParameterSource params = new MapSqlParameterSource();
            params.addValue("id_event", qrCodeCheckin.getIdEvent());
            params.addValue("msisdn", qrCodeCheckin.getMsisdn());
            params.addValue("time_checkin", qrCodeCheckin.getTimeCheckin());
            return jdbcTemplate.update(sql, params);

        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return 0;
    }

    public List<QrCodeCheckin> getListCheckin(Long idEvent) {
        try {
            String sql = "SELECT * FROM qr_client_checkin where id_event = :id_event";
            List<QrCodeCheckin> qrCodeCheckins = jdbcTemplate.query(sql, new MapSqlParameterSource().addValue("id_event", idEvent), new RowMapper<QrCodeCheckin>() {
                @Override
                public QrCodeCheckin mapRow(ResultSet resultSet, int i) throws SQLException {
                    QrCodeCheckin qrCodeCheckin = QrCodeCheckin.builder()
                            .id(resultSet.getLong("id"))
                            .idEvent(resultSet.getLong("id_event"))
                            .msisdn(resultSet.getString("msisdn"))
                            .timeCheckin(resultSet.getTimestamp("time_checkin"))
                            .build();
                    return qrCodeCheckin;
                }
            });
            return qrCodeCheckins;
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return new ArrayList<>();
    }
}
