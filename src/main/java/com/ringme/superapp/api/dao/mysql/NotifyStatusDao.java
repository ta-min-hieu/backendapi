package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.NotifyStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class NotifyStatusDao {
	private static final Logger logger = LogManager.getLogger(NotifyStatusDao.class);
	@Autowired
	@Qualifier("superappNamedJdbcTemplate")
	private NamedParameterJdbcTemplate superappJdbcTemplate;
	
	public boolean insert(NotifyStatus notifyStatus) {
		try {
			String sql = "INSERT INTO notify_status (from_notify, to_notify, type_notify, status )"
					+ " VALUES (:from, :to, :type, :status)";
			Map<String, Object> paramMap = new HashMap<String, Object>();
			paramMap.put("from", notifyStatus.getFrom_notify());
			paramMap.put("to", notifyStatus.getTo_notify());
			paramMap.put("type", notifyStatus.getType_notify());
			paramMap.put("status", notifyStatus.getStatus());
			superappJdbcTemplate.update(sql, paramMap);
			return true;
		} catch (Exception e) {
			logger.error("insert error: " + e.getMessage(), e);
		}
		return false;
	}

	// ==================== UPDATE ====================

	public void update(NotifyStatus notifyStatus) {
		try {
			String sql = "update notify_status set status =:status where from_notify=:from and to_notify=:to and type_notify=:type";
			Map<String, Object> paramMap = new HashMap<String, Object>();
			paramMap.put("from", notifyStatus.getFrom_notify());
			paramMap.put("to", notifyStatus.getTo_notify());
			paramMap.put("type", notifyStatus.getType_notify());
			paramMap.put("status", notifyStatus.getStatus());
			superappJdbcTemplate.update(sql, paramMap);
		} catch (Exception e) {
			logger.error("update: ", e);
		}
	}
	public NotifyStatus getNotifyStatus(String from , String to) {
		String sql = "select from_notify, to_notify, type_notify from notify_status";
		List<NotifyStatus> lists = superappJdbcTemplate.query(sql,
				new RowMapper<NotifyStatus>() {
					@Override
					public NotifyStatus mapRow(ResultSet rs, int rowNum)throws SQLException {
						NotifyStatus item = new NotifyStatus();
						item.setFrom_notify(rs.getString("from_notify"));
						item.setTo_notify(rs.getString("to_notify"));
						item.setType_notify(rs.getString("type_notify"));
						return item;
					}
				});
		if(lists!=null && lists.size()>0){
			return lists.get(0);
		}else{
			return new NotifyStatus();	
		}
	}
}
