package com.ringme.superapp.api.dao.mysql;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public class WeatherDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;
    private static final Logger logger = LogManager.getLogger(WeatherDao.class);

    public List<String>  getListUser(int offset, int limit) {
        String SQL = "SELECT username from users where active=1 and country_code='TL' " +
                " and username not in (select msisdn from users_oa_setup where oa_id='PredisaunKlima')\n" +
                "  limit :offset,:limit";
        try {
            List<String> list = superappJdbcTemplate.queryForList(SQL, new MapSqlParameterSource().
                    addValue("offset", offset).
                    addValue("limit", limit), String.class);
            return list;
        } catch (Exception e) {
            logger.error("getListUsername|Exception|" + e.getMessage(), e);
            return null;
        }
    }

    public int getCountUser() {

        String SQL = "select count(*) as count from users where active=1 and country_code=:code" +
                " and username not in (select msisdn from users_oa_setup where oa_id='PredisaunKlima')";
        try {
            MapSqlParameterSource param = new MapSqlParameterSource();
            param.addValue("code", "TL");
            int num = superappJdbcTemplate.queryForObject(SQL, param, Integer.class);
            return num;
        } catch (Exception e) {
            logger.error("getCountUser|Exception|" + e.getMessage(), e);
            return 0;
        }
    }
}
