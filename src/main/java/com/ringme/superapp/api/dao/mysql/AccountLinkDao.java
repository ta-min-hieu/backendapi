package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.AccountLink;
import com.ringme.superapp.api.dto.AccountLinkDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Log4j2
@Repository
public class AccountLinkDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:username:' + #msisdn")
    public List<AccountLinkDto> getListAccountLinkByMsisdn(String msisdn) {
        List<AccountLinkDto> list;

        Map<String, Object> params = new HashMap<>();
        params.put("msisdn", msisdn);

        String sql = "select u.username, u.name from account_link al " +
                "join users u on al.linked_username = u.username " +
                "where al.username = :msisdn";
        list = superappJdbcTemplate.query(sql, params, new RowMapper<AccountLinkDto>() {
            @Override
            public AccountLinkDto mapRow(ResultSet rs, int i) throws SQLException {
                AccountLinkDto a = new AccountLinkDto();
                a.setMsisdn(rs.getString("username"));
                a.setName(rs.getString("name"));
                return a;
            }
        });

        return list;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:linked_username:' + #linkedUsername")
    public List<AccountLinkDto> getListAccountLinkByLinkedUsername(String linkedUsername) {
        List<AccountLinkDto> list;

        Map<String, Object> params = new HashMap<>();
        params.put("linkedUsername", linkedUsername);

        String sql = "select u.username, u.name from account_link al " +
                "join users u on al.linked_username = u.username " +
                "where al.linked_username = :linkedUsername";
        list = superappJdbcTemplate.query(sql, params, new RowMapper<AccountLinkDto>() {
            @Override
            public AccountLinkDto mapRow(ResultSet rs, int i) throws SQLException {
                AccountLinkDto a = new AccountLinkDto();
                a.setMsisdn(rs.getString("username"));
                a.setName(rs.getString("name"));
                return a;
            }
        });

        return list;
    }

    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:username:' + #msisdn"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:linked_username:' + #linkedUsername")
    })
    public boolean insert(String msisdn, String linkedUsername) {
        try {
            String sql = "INSERT INTO account_link (username, linked_username) VALUES (:username, :linked_username)";

            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("username", msisdn);
            paramMap.put("linked_username", linkedUsername);

            int rs = superappJdbcTemplate.update(sql, paramMap);

            if(rs > 0) {
                log.info("success username: {}, linked_username: {}", msisdn, linkedUsername);
                return true;
            }
        } catch (Exception e) {
            log.error("insert error: " + e.getMessage(), e);
        }
        return false;
    }

    @Caching(evict = {
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:username:' + #msisdn"),
            @CacheEvict(cacheManager = "rc", cacheNames = "rc60m", key = "'account-links:linked_username:' + #linkedUsername")
    })
    public boolean remove(String msisdn, String linkedUsername) {
        try {
            String sql = "DELETE from account_link where username = :username and linked_username = :linked_username";

            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("username", msisdn);
            paramMap.put("linked_username", linkedUsername);

            int rs = superappJdbcTemplate.update(sql, paramMap);

            if(rs > 0) {
                log.info("success username: {}, linked_username: {}", msisdn, linkedUsername);
                return true;
            }
        } catch (Exception e) {
            log.error("insert error: " + e.getMessage(), e);
        }
        return false;
    }
}
