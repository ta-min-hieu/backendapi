package com.ringme.superapp.api.dao.mysql.telemor;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.Loyalty_Tier;
import com.ringme.superapp.api.dao.mysql.entity.PackageInfo;
import com.ringme.superapp.api.dao.mysql.entity.telemor.AppBanner;
import com.ringme.superapp.api.dao.mysql.entity.telemor.BannerDesItem;
import com.ringme.superapp.api.dao.mysql.entity.telemor.CmsTelemorBanner;
import com.ringme.superapp.api.dto.layout.LayoutBanner;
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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;


@Repository
public class BannerDao {
    private static final Logger Logger = LogManager.getLogger(BannerDao.class);
//    @Autowired
//    @Qualifier("superappNamedJdbcTemplate")
//    private NamedParameterJdbcTemplate superappJdbcTemplateTelemorApi;

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate superapp_cmsNamedParameterJdbcTemplate;
    @Autowired
    private AppConfig appConfig;

    public List<CmsTelemorBanner> loadBanner(Integer offset, Integer limit, String language) {
        try {
            String sql = "";
            if (("en").toLowerCase().equals(language)) {
                sql = "SELECT `id`,`href`,`deeplink`,`imgUrl`,`shortDescription_EN` shortDescription,`description_EN` description FROM `telemor_api`.`news_banner_selfcare`\n" +
                        "WHERE `is_active` = 1 \n" +
                        "ORDER BY `created_at` DESC\n" +
                        "LIMIT :offset, :limit";
            } else {
                sql = "SELECT `id`,`href`,`deeplink`,`imgUrl`,`shortDescription_LO` shortDescription,`description_LO` description FROM `telemor_api`.`news_banner_selfcare`\n" +
                        "WHERE `is_active` = 1 \n" +
                        "ORDER BY `created_at` DESC\n" +
                        "LIMIT :offset, :limit";
            }

            SqlParameterSource namedParameters = new MapSqlParameterSource("offset", offset).addValue("limit", limit);
            ArrayList<CmsTelemorBanner> bannerItems = (ArrayList<CmsTelemorBanner>) superappJdbcTemplate.query(sql, namedParameters,
                    new RowMapper<CmsTelemorBanner>() {
                        @Override
                        public CmsTelemorBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
                            CmsTelemorBanner items = new CmsTelemorBanner();
                            items.setId("BANNER_" + rs.getInt("id"));
                            items.setHref(rs.getString("href"));
                            items.setDeepLink(rs.getString("deepLink"));
                            items.setImgUrl(rs.getString("imgUrl"));

                            BannerDesItem descItem = new BannerDesItem();
                            descItem.setId(rs.getInt("id"));
                            descItem.setShortDescription(rs.getString("shortDescription"));
                            descItem.setDescription(rs.getString("description"));
                            ArrayList<BannerDesItem> lstBannerDescItem = new ArrayList<>();
                            lstBannerDescItem.add(descItem);

                            items.setDescription(lstBannerDescItem);


                            return items;
                        }
                    });
            if (bannerItems.size() > 0) {
                return bannerItems;
            }
        } catch (Exception ex) {
            Logger.error("|TELEMOR|loadBanner|error", ex.getMessage());
        }
        return null;
    }

    public List<CmsTelemorBanner> loadBannerv2(Integer offset, Integer limit, String language) {
        try {
            String sql = "";

            sql = "SELECT id, image_url, deeplink, name FROM `selfcare_banner` WHERE `is_active` = 1 and start_date < now() and end_date > now() ORDER BY created_at DESC";


            SqlParameterSource namedParameters = new MapSqlParameterSource("offset", offset).addValue("limit", limit);
            ArrayList<CmsTelemorBanner> bannerItems = (ArrayList<CmsTelemorBanner>) superappJdbcTemplate.query(sql, namedParameters,
                    new RowMapper<CmsTelemorBanner>() {
                        @Override
                        public CmsTelemorBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
                            CmsTelemorBanner items = new CmsTelemorBanner();
                            items.setId("BANNER_" + rs.getInt("id"));
                            items.setHref(rs.getString("deeplink"));
                            items.setDeepLink(rs.getString("deepLink"));
                            items.setImgUrl(appConfig.getCdnDomainUrl() + rs.getString("image_url"));

                            BannerDesItem descItem = new BannerDesItem();
                            descItem.setId(rs.getInt("id"));
                            descItem.setShortDescription(rs.getString("name"));
                            descItem.setDescription(rs.getString("name"));
                            ArrayList<BannerDesItem> lstBannerDescItem = new ArrayList<>();
                            lstBannerDescItem.add(descItem);

                            items.setDescription(lstBannerDescItem);


                            return items;
                        }
                    });
            if (bannerItems.size() > 0) {
                return bannerItems;
            }
        } catch (Exception ex) {
            Logger.error("|TELEMOR|loadBanner|error" + ex.getMessage(), ex);
        }
        return new ArrayList<>();
    }

    public List<AppBanner> loadAppBanner(String position) {
        try {
            String sql = "SELECT id, bn_position, image_url, deeplink, btn_label " +
                    "FROM app_banner " +
                    "WHERE is_active = 1 " +
                    "   AND bn_position = :bnPosition " +
                    "   AND start_date < now() AND end_date > now() " +
                    "ORDER BY created_at DESC ";

            SqlParameterSource namedParameters = new MapSqlParameterSource("bnPosition", position);
            return superapp_cmsNamedParameterJdbcTemplate.query(sql, namedParameters,
                    new RowMapper<AppBanner>() {
                        @Override
                        public AppBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
                            AppBanner items = new AppBanner();
                            items.setId(rs.getInt("id"));
                            items.setBnPosition(rs.getString("bn_position"));
                            items.setImageUrl(appConfig.getCdnDomainUrl() + rs.getString("image_url"));
                            items.setDeepLink(rs.getString("deeplink"));
                            items.setBtnLabel(rs.getString("btn_label"));
                            return items;
                        }
                    });
        } catch (Exception ex) {
            Logger.error("|loadBloadAppBanneranner|error" + ex.getMessage(), ex);
        }
        return new ArrayList<>();
    }

    public List<AppBanner> loadAppBannerHome(String position) {
        try {
            String sql = "SELECT id, bn_position, image_url, deeplink, btn_label " +
                    "FROM app_banner " +
                    "WHERE is_active = 1 " +
                    "   AND bn_position = :bnPosition " +
                    "   AND start_date < now() AND end_date > now() " +
                    "ORDER BY created_at DESC ";

            SqlParameterSource namedParameters = new MapSqlParameterSource("bnPosition", position);
            return superapp_cmsNamedParameterJdbcTemplate.query(sql, namedParameters,
                    new RowMapper<AppBanner>() {
                        @Override
                        public AppBanner mapRow(ResultSet rs, int rowNum) throws SQLException {
                            AppBanner items = new AppBanner();
                            items.setId(rs.getInt("id"));
                            items.setBnPosition(rs.getString("bn_position"));
                            items.setImageUrl(appConfig.getCdnDomainUrl() + rs.getString("image_url"));
                            items.setDeepLink(rs.getString("deeplink"));
                            items.setBtnLabel(rs.getString("btn_label"));
                            return items;
                        }
                    });
        } catch (Exception ex) {
            Logger.error("|loadBloadAppBanneranner|error" + ex.getMessage(), ex);
        }
        return new ArrayList<>();
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'banner-home-v2' + ':' + #position + ':' + #page + ':' + #size")
    public List<LayoutBanner> loadAppBannerHomeV2(String position, Integer page, Integer size) {
        long start = System.currentTimeMillis();
        try {
            String sql = "SELECT id, bn_position, image_url, deeplink, btn_label " +
                    "FROM app_banner " +
                    "WHERE is_active = 1 " +
                    "   AND (:position is null or bn_position = :position) " +
                    "   AND start_date < now() AND end_date > now() " +
                    "ORDER BY created_at DESC " +
                    "LIMIT :offset, :limit ";

            MapSqlParameterSource params = new MapSqlParameterSource()
                    .addValue("position", position)
                    .addValue("offset", page * size)
                    .addValue("limit", size);
            List<LayoutBanner> layoutBanners = superapp_cmsNamedParameterJdbcTemplate.query(sql, params, (rs, rowNum) -> {
                return LayoutBanner.builder()
                        .id(rs.getString("id"))
                        .image(appConfig.getCdnDomainUrl() + rs.getString("image_url"))
                        .deeplink(rs.getString("deeplink"))
                        .build();
            });

            Logger.info("size: {} | Exe: {}",  layoutBanners.size(), System.currentTimeMillis() - start);
            return layoutBanners;
        } catch (Exception ex) {
            Logger.error("|Exe: {} | Error: {}", System.currentTimeMillis() - start, ex.getMessage(), ex);
        }
        return new ArrayList<>();
    }

    public int getCurrentVersionDao(String client_type) {
        String SQL = "SELECT revision from app_version where type=:client_type";
        try {
            int result = superapp_cmsNamedParameterJdbcTemplate.queryForObject(SQL, new MapSqlParameterSource().addValue("client_type", client_type), Integer.class);
            //Logger.info("getCurrentVersion|" + result);
            return result;
        } catch (Exception e) {
            Logger.error("getCurrentVersionDao|Client_type|" + client_type + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public List<Loyalty_Tier> getLoyalty_Tier() {
        String SQL = "SELECT * FROM loyalty_type";
        try {
            List<Loyalty_Tier> list = superapp_cmsNamedParameterJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<Loyalty_Tier>() {
                @Override
                public Loyalty_Tier mapRow(ResultSet resultSet, int i) throws SQLException {
                    Loyalty_Tier loyaltyTier = new Loyalty_Tier();
                    loyaltyTier.setId(resultSet.getString("id"));
                    loyaltyTier.setTier(resultSet.getString("tier"));
                    loyaltyTier.setContent(resultSet.getString("content"));
                    loyaltyTier.setMax_point(resultSet.getString("max_point"));
                    loyaltyTier.setMin_point(resultSet.getString("min_point"));
                    return loyaltyTier;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            Logger.error("getLoyalty_Tier|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public List<PackageInfo> getListPackageInfo() {
        String SQL = "SELECT * FROM package_info WHERE actived = 1";
        try {
            List<PackageInfo> list = superapp_cmsNamedParameterJdbcTemplate.query(SQL, new RowMapper<PackageInfo>() {
                @Override
                public PackageInfo mapRow(ResultSet resultSet, int i) throws SQLException {
                    PackageInfo p = new PackageInfo();
                    p.setPackageName(resultSet.getString("name"));
                    p.setBonus(resultSet.getString("bonus"));
                    p.setExpired(resultSet.getString("expired"));
                    p.setDesc(resultSet.getString("description"));
                    return p;
                }
            });
            return list;
        } catch (Exception e) {
            Logger.error("getListPackageInfo|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public void addPackageInfo(String pkgName, String desc) {
        String SQL = "INSERT INTO package_info(name,description) VALUES(:name,:desc)";
        String SQL_UPDATE = "UPDATE package_info SET description = :desc WHERE name=:name";
        try {
            int result = superapp_cmsNamedParameterJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("name", pkgName)
                    .addValue("desc", desc));
            if (result == 1) {
                Logger.info("addPackageInfo|Name|" + pkgName + "|Desc|" + desc + "|Insert success");
            } else {
                result = superapp_cmsNamedParameterJdbcTemplate.update(SQL_UPDATE, new MapSqlParameterSource()
                        .addValue("name", pkgName)
                        .addValue("desc", desc));
                if (result == 1) {
                    Logger.info("addPackageInfo|Name|" + pkgName + "|Desc|" + desc + "|Update success");
                }
            }
        } catch (Exception e) {
            Logger.error("addPackageInfo|Name|" + pkgName + "|Desc|" + desc + "|Exception|" + e.getMessage(), e);
        }
    }
}