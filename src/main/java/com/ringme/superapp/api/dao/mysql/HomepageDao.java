package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.HomePageCategoryItem;
import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.HomeCategory;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@Log4j2
public class HomepageDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate cmsJdbcTemplate;
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappNamedJdbcTemplate;

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category'")
    public List<HomeCategory> getListHomeCategory() {
        long start = System.currentTimeMillis();
        String SQL = "SELECT * FROM home_category order by priority";
        try {
            List<HomeCategory> list = cmsJdbcTemplate.query(SQL, new MapSqlParameterSource(), (resultSet, i) -> {
                HomeCategory homeCategory = new HomeCategory();
                homeCategory.setId(resultSet.getInt("id"));
                homeCategory.setCategory(resultSet.getString("category"));
                homeCategory.setPriority(resultSet.getInt("priority"));
                return homeCategory;
            });
            long proc = System.currentTimeMillis() - start;
            log.info("QueryDB|ExecuteTime|" + proc);
            return list;
        } catch (Exception e) {
            log.error("getHomeCategory|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'home-category-items:' + #language")
    public List<HomePageCategoryItem> getListHomeCategoryItem(String language) {
        long start = System.currentTimeMillis();
        String SQL = "SELECT * FROM homepage_category_item where status = 1 order by position asc";
        try {
            List<HomePageCategoryItem> list = cmsJdbcTemplate.query(SQL, new MapSqlParameterSource(), (rs, rowNum) -> {
                String title = "";
                if (language.equals("en")) {
                    title = rs.getString("title_en");
                } else if (language.equals("fr")) {
                    title = rs.getString("title_fr");
                } else {
                    title = rs.getString("title_rn");
                }
                return HomePageCategoryItem.builder()
                        .id(rs.getInt("id"))
                        .api(rs.getString("api"))
                        .deeplink(rs.getString("deeplink"))
                        .layout(rs.getInt("layout"))
                        .title(title)
                        .position(rs.getInt("position"))
                        .build();
            });
            log.info("Size: {} | Exe: {}", list.size(), System.currentTimeMillis() - start);
            return list;
        } catch (Exception e) {
            log.error("Exe: {} | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public List<HomePageCategoryItem> getListHomeCategoryItemForReview(String language, List<Long> ids) {
        long start = System.currentTimeMillis();
        String SQL = "SELECT * FROM homepage_category_item where status = 1 and id in (:ids) order by position asc";
        try {
            List<HomePageCategoryItem> list = cmsJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("ids", ids), (rs, rowNum) -> {
                String title = "";
                if (language.equals("en")) {
                    title = rs.getString("title_en");
                } else if (language.equals("fr")) {
                    title = rs.getString("title_fr");
                } else {
                    title = rs.getString("title_rn");
                }
                return HomePageCategoryItem.builder()
                        .id(rs.getInt("id"))
                        .api(rs.getString("api"))
                        .deeplink(rs.getString("deeplink"))
                        .layout(rs.getInt("layout"))
                        .title(title)
                        .position(rs.getInt("position"))
                        .build();
            });
            log.info("Size: {} | Exe: {}", list.size(), System.currentTimeMillis() - start);
            return list;
        } catch (Exception e) {
            log.error("Exe: {} | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc10m", key = "'revision-review:' + #name")
    public String getRevisionReview(String name) {
        try {
            String sql = "select value from app_settings where `name` = :name";
            Map<String, Object> params = new HashMap<>();
            params.put("name", name);
            String result = superappNamedJdbcTemplate.queryForObject(sql, params, String.class);
            return result != null ? result : "0";
        } catch (DataAccessException e) {
            log.error("Error: {}", e.getMessage(), e);
            return "0";
        }
    }
}
