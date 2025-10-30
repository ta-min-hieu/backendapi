package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.VoteContent;
import com.ringme.superapp.api.dao.mysql.entity.VoteEvent;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Repository
@Log4j2
public class VoteDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate jdbcTemplateSuperappCms;

    public List<VoteEvent> getListEventHome() {
        String SQL = "(select * from vote_event where status=0 limit 5)\n" +
                "union\n" +
                "(select * from vote_event where status=1 limit 5)\n" +
                "union\n" +
                "(select * from vote_event where status=2 limit 5)";
        try {
            List<VoteEvent> list = jdbcTemplateSuperappCms.query(SQL, new RowMapper<VoteEvent>() {
                @SneakyThrows
                @Override
                public VoteEvent mapRow(ResultSet rs, int i) throws SQLException {
                    VoteEvent v = new VoteEvent();
                    v.setId(rs.getInt("id"));
                    v.setTitle(rs.getString("title"));
                    v.setAvatar(rs.getString("avatar"));
                    v.setTotal(rs.getInt("total"));
                    String created_at = rs.getString("created_at");
                    Date created_at_date = getDateTime(created_at);
                    String updated_at = rs.getString("updated_at");
                    Date updated_at_date = getDateTime(updated_at);
                    String started_at = rs.getString("started_at");
                    Date started_at_date = getDateTime(started_at);
                    String ended_at = rs.getString("ended_at");
                    Date ended_at_date = getDateTime(ended_at);
                    v.setCreated_at(created_at_date.getTime());
                    v.setUpdated_at(updated_at_date.getTime());
                    v.setStarted_at(started_at_date.getTime());
                    v.setEnded_at(ended_at_date.getTime());
                    v.setStatus(rs.getInt("status"));
                    v.setVote_number(rs.getInt("vote_number"));
                    v.setVote_block(rs.getInt("vote_block"));
                    v.setStart_button(rs.getString("start_button"));
                    v.setEnd_button(rs.getString("end_button"));
                    v.setEnable_edit(rs.getInt("enable_edit"));
                    return v;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            log.error("getListEventHome|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public VoteEvent getEventDetail(int id) {
        String SQL = "SELECT * FROM vote_event where id = :id";
        try {
            List<VoteEvent> list = jdbcTemplateSuperappCms.query(SQL, new MapSqlParameterSource()
                    .addValue("id", id), new RowMapper<VoteEvent>() {
                @SneakyThrows
                @Override
                public VoteEvent mapRow(ResultSet rs, int i) throws SQLException {
                    VoteEvent v = new VoteEvent();
                    v.setId(rs.getInt("id"));
                    v.setTitle(rs.getString("title"));
                    v.setAvatar(rs.getString("avatar"));
                    v.setTotal(rs.getInt("total"));
                    String created_at = rs.getString("created_at");
                    Date created_at_date = getDateTime(created_at);
                    String updated_at = rs.getString("updated_at");
                    Date updated_at_date = getDateTime(updated_at);
                    String started_at = rs.getString("started_at");
                    Date started_at_date = getDateTime(started_at);
                    String ended_at = rs.getString("ended_at");
                    Date ended_at_date = getDateTime(ended_at);
                    v.setCreated_at(created_at_date.getTime());
                    v.setUpdated_at(updated_at_date.getTime());
                    v.setStarted_at(started_at_date.getTime());
                    v.setEnded_at(ended_at_date.getTime());
                    v.setStatus(rs.getInt("status"));
                    v.setVote_number(rs.getInt("vote_number"));
                    v.setVote_block(rs.getInt("vote_block"));
                    v.setStart_button(rs.getString("start_button"));
                    v.setEnd_button(rs.getString("end_button"));
                    v.setEnable_edit(rs.getInt("enable_edit"));
                    return v;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getEventDetail|Id|" + id + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public List<VoteContent> getListContent(int id) {
        String SQL = "SELECT * FROM vote_content WHERE event_id = :id";
        try {
            List<VoteContent> list = jdbcTemplateSuperappCms.query(SQL, new MapSqlParameterSource()
                    .addValue("id", id), new RowMapper<VoteContent>() {
                @SneakyThrows
                @Override
                public VoteContent mapRow(ResultSet rs, int i) throws SQLException {
                    VoteContent vc = new VoteContent();
                    vc.setId(rs.getInt("id"));
                    vc.setTitle(rs.getString("title"));
                    vc.setAvatar(rs.getString("avatar"));
                    vc.setMedia_path(rs.getString("media_path"));
                    vc.setType(rs.getString("type"));
                    vc.setEvent_id(rs.getInt("event_id"));
                    String created_at = rs.getString("created_at");
                    Date created_at_date = getDateTime(created_at);
                    String updated_at = rs.getString("updated_at");
                    Date updated_at_date = getDateTime(updated_at);
                    vc.setCreated_at(created_at_date.getTime());
                    vc.setUpdated_at(updated_at_date.getTime());
                    vc.setTotal(rs.getInt("total"));
                    vc.setDuration(rs.getInt("duration"));
                    return vc;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            log.error("getListContent|Id|" + id + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public List<VoteEvent> getListEvent(int status, int page, int size) {
        String SQL = "SELECT * FROM vote_event WHERE status = :status" +
                " order by created_at desc limit :offset, :limit";
        try {
            List<VoteEvent> list = jdbcTemplateSuperappCms.query(SQL, new MapSqlParameterSource()
                    .addValue("status", status)
                    .addValue("offset", page * size)
                    .addValue("limit", size), new RowMapper<VoteEvent>() {
                @SneakyThrows
                @Override
                public VoteEvent mapRow(ResultSet rs, int i) throws SQLException {
                    VoteEvent v = new VoteEvent();
                    v.setId(rs.getInt("id"));
                    v.setTitle(rs.getString("title"));
                    v.setAvatar(rs.getString("avatar"));
                    v.setTotal(rs.getInt("total"));
                    String created_at = rs.getString("created_at");
                    Date created_at_date = getDateTime(created_at);
                    String updated_at = rs.getString("updated_at");
                    Date updated_at_date = getDateTime(updated_at);
                    String started_at = rs.getString("started_at");
                    Date started_at_date = getDateTime(started_at);
                    String ended_at = rs.getString("ended_at");
                    Date ended_at_date = getDateTime(ended_at);
                    v.setCreated_at(created_at_date.getTime());
                    v.setUpdated_at(updated_at_date.getTime());
                    v.setStarted_at(started_at_date.getTime());
                    v.setEnded_at(ended_at_date.getTime());
                    v.setStatus(rs.getInt("status"));
                    v.setVote_number(rs.getInt("vote_number"));
                    v.setVote_block(rs.getInt("vote_block"));
                    v.setStart_button(rs.getString("start_button"));
                    v.setEnd_button(rs.getString("end_button"));
                    v.setEnable_edit(rs.getInt("enable_edit"));
                    return v;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            log.error("getListEvent|Status|" + status + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public static Date getDateTime(String date) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S");
            LocalDateTime localDateTime = LocalDateTime.parse(date, formatter);
            // Đặt múi giờ GMT cho ngày giờ
//            ZonedDateTime gmtDateTime = localDateTime.atZone(ZoneId.of("GMT"));
//            return Date.from(gmtDateTime.toLocalDateTime().atZone(ZoneId.systemDefault()).toInstant());
            return Date.from(localDateTime.atZone(ZoneId.of("GMT")).toInstant());
        } catch (Exception e) {
            log.error("getDateTime|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return new Date();
    }

    public static void main(String[] args) {
        String date = "2024-06-27 04:17:34.0";
        System.out.println("--------|" + getDateTime(date));
        System.out.println("--------|" + getDateTime(date).getTime());
    }
}
