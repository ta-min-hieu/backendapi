package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.Sticker;
import com.ringme.superapp.api.dao.mysql.entity.StickerResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.nio.file.Paths;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class StickerDao {

    private static final Logger log = LogManager.getLogger(StickerDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate superapp_cmsNamedParameterJdbcTemplate;

    @Autowired
    AppConfig appConfig;

    private List<Sticker> getStickerCollecDeletedAndDisabledDb() {
        List<Sticker> lsStickerId = new ArrayList<Sticker>();
        try {

            String sql = " SELECT id, active FROM sticker a  WHERE (active = -1 or active = -2) ";


            MapSqlParameterSource nameParameterSource = new MapSqlParameterSource();
            lsStickerId = loadStickerWithSqlNew2(sql, nameParameterSource);
        } catch (Exception e) {
            log.error("Sticker error ", e);
        }
        return lsStickerId;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker-del-col'")
    public StickerResult getStickerCollecDeletedAndDisabled(String countryCode) {
        List<Integer> listDeleted = new ArrayList<Integer>();
        List<Integer> lstDisabled = new ArrayList<Integer>();
        StickerResult result = new StickerResult();
        try {
            List<Sticker> lsSticker = getStickerCollecDeletedAndDisabledDb();
            for (Sticker sticker : lsSticker) {
                listDeleted.add(sticker.getId());
                if (sticker.getActive() == -2) {
                    lstDisabled.add(sticker.getId());
                }
            }
            result.setListDeleted(listDeleted);
            result.setListDisabled(lstDisabled);
        } catch (Exception e) {
            log.error("Sticker error getStickerCollecDeletedAndDisabled  ", e);
        }
        return result;
    }

    private List<Sticker> getStickerStickyv22DbTimor(String countryCode) {
        List<Sticker> lsSticker = new ArrayList<Sticker>();
        try {

            String sql = "SELECT a.id, b.sticker_name  AS NAME, a.icon_url, a.preview_url, a.sticker_url, "
                    + " a.tick, a.iorder, a.type, a.general, a.item_total, a.modify_date, a.modify_item,a.is_new,a.active "
                    + " FROM sticker a JOIN  sticker_country_code b ON a.id=b.sticker_id "
                    + " WHERE a.active = 1 AND  UPPER(b.country_code)=:stickerCountrycode  " + "ORDER BY iorder DESC";

            MapSqlParameterSource nameParameterSource = new MapSqlParameterSource("stickerCountrycode", countryCode);

            lsSticker = loadStickerWithSqlNew(sql, nameParameterSource);

        } catch (Exception e) {
            log.error("Sticker error ", e);
        }
        return lsSticker;
    }

    private List<Sticker> getStickerStickyv22DbTimor() {
        List<Sticker> lsSticker = new ArrayList<Sticker>();
        try {

            String sql = "SELECT id, name, icon_url, preview_url, sticker_url, sticky, " +
                    "iorder, item_total, modified, modified_item_date, is_new, active  " +
                    "FROM sticker " +
                    "WHERE active = 1 ORDER BY iorder ASC";


            lsSticker = loadStickerWithSqlNew(sql);

        } catch (Exception e) {
            log.error("Sticker error ", e);
        }
        return lsSticker;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker-sticky'")
    public StickerResult getStickerStickyv22New() {
        List<Sticker> lsSticker = new ArrayList<Sticker>();
        List<Integer> listNew = new ArrayList<Integer>();
        long countAllSticker = 0;
        StickerResult result = new StickerResult();
        try {
            List<Sticker> lst = getStickerStickyv22DbTimor();
            countAllSticker = 0;
            for (Sticker sticker : lst) {
                if (sticker.getGeneral() == 0) {
                    countAllSticker += 1; // countAllSticker
                }
                if (sticker.getIsNew() == 1) { // getNewStickerCollection
                    listNew.add(sticker.getId());
                }
                lsSticker.add(sticker);
            }
            result.setListNew(listNew);
            result.setLsSticker(lsSticker);
            result.setStoreNumber(countAllSticker);
        } catch (Exception e) {
            log.error("Sticker error getStickerStickyv22New ", e);
        }
        return result;
    }

    private List<Sticker> loadStickerWithSqlNew(String sql, SqlParameterSource nameParameterSource) {

        List<Sticker> lsSticker = superappJdbcTemplate.query(sql, nameParameterSource, new RowMapper<Sticker>() {

            @Override
            public Sticker mapRow(ResultSet rs, int rowNum) throws SQLException {

                Sticker st = new Sticker();
                st.setId(rs.getInt("id"));
                st.setName(rs.getString("name"));
                st.setIcon_url(Paths.get(appConfig.getStickerPrefixRelativePath(), rs.getString("icon_url")).toString());
                st.setPreview_url(Paths.get(appConfig.getStickerPrefixRelativePath(), rs.getString("preview_url")).toString());
                st.setSticker_url(Paths.get(appConfig.getStickerPrefixRelativePath(), rs.getString("sticker_url")).toString());
                st.setTick(rs.getInt("sticky"));
                st.setOrder(rs.getInt("iorder"));
                st.setIsNew(rs.getInt("is_new"));
                st.setActive(rs.getInt("active"));
                st.setItem_total(rs.getInt("item_total"));
                st.setModifyDate(rs.getTimestamp("modified"));
                st.setModifyItem(rs.getTimestamp("modified_item_date"));

                return st;
            }
        });

        return lsSticker;
    }

    private List<Sticker> loadStickerWithSqlNew2(String sql, SqlParameterSource nameParameterSource) {

        List<Sticker> lsSticker = superapp_cmsNamedParameterJdbcTemplate.query(sql, nameParameterSource, new RowMapper<Sticker>() {

            @Override
            public Sticker mapRow(ResultSet rs, int rowNum) throws SQLException {

                Sticker st = new Sticker();
                st.setId(rs.getInt("id"));
                st.setActive(rs.getInt("active"));
                return st;
            }
        });

        return lsSticker;
    }

    private List<Sticker> loadStickerWithSqlNew(String sql) {

        List<Sticker> lsSticker = superapp_cmsNamedParameterJdbcTemplate.query(sql, new RowMapper<Sticker>() {

            @Override
            public Sticker mapRow(ResultSet rs, int rowNum) throws SQLException {

                Sticker st = new Sticker();
                st.setId(rs.getInt("id"));
                st.setName(rs.getString("name"));
                st.setIcon_url(appConfig.getCdnDomainUrl() + Paths.get( appConfig.getStickerPrefixRelativePath() , rs.getString("icon_url")));
                st.setPreview_url(appConfig.getCdnDomainUrl() + Paths.get( appConfig.getStickerPrefixRelativePath() , rs.getString("preview_url")));
                st.setSticker_url(appConfig.getCdnDomainUrl() + Paths.get( appConfig.getStickerPrefixRelativePath() , rs.getString("sticker_url")));

                st.setTick(rs.getInt("sticky"));
                st.setOrder(rs.getInt("iorder"));
//				st.setType(rs.getInt("type"));
                st.setIsNew(rs.getInt("is_new"));
                st.setActive(rs.getInt("active"));
                st.setGeneral(0);
                st.setItem_total(rs.getInt("item_total"));
                st.setModifyDate(rs.getTimestamp("modified"));
                st.setModifyItem(rs.getTimestamp("modified_item_date"));

                return st;
            }
        });

        return lsSticker;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'sticker:' + #stickerId")
    public String getStickerUrl(int stickerId) {
        List<String> lsSticker = new ArrayList<String>();
        try {
            String sql = "SELECT sticker_url FROM sticker WHERE id=:stickerId";
            SqlParameterSource param = new MapSqlParameterSource().addValue("stickerId", stickerId);
            lsSticker = superapp_cmsNamedParameterJdbcTemplate.query(sql, param, new RowMapper<String>() {

                @Override
                public String mapRow(ResultSet rs, int rowNum) throws SQLException {
                    return Paths.get(appConfig.getStickerPrefixRelativePath(), rs.getString("sticker_url")).toString();
                }
            });

        } catch (Exception e) {
            log.error("Sticker error ", e);
        }

        if (lsSticker == null || lsSticker.size() == 0) {
            return null;
        }
        return lsSticker.get(0);
    }
}
