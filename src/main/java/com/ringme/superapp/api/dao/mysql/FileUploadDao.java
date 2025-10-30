package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mongo.entity.FileUpload;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
@Log4j2
public class FileUploadDao {
    @Autowired
    @Qualifier("videoNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    NamedParameterJdbcTemplate cmsJdbcTemplate;

    public int saveFileUpload(FileUpload fileUpload, String type) {
        String SQL = "INSERT INTO file_upload(msisdn, media_path, thumb) VALUES(:msisdn, :media_path, :thumb)";
        String SQL_GROUP = "INSERT INTO file_upload(msisdn, media_path, thumb, group_id) VALUES(:msisdn, :media_path, :thumb, :group_id)";
        try {
            if (type.equals("group")) {
                return jdbcTemplate.update(SQL_GROUP, new MapSqlParameterSource()
                        .addValue("msisdn", fileUpload.getMsisdn())
                        .addValue("media_path", fileUpload.getMedia_path())
                        .addValue("thumb", fileUpload.getThumb())
                        .addValue("group_id", fileUpload.getGroup_id()));
            } else {
                return jdbcTemplate.update(SQL, new MapSqlParameterSource()
                        .addValue("msisdn", fileUpload.getMsisdn())
                        .addValue("media_path", fileUpload.getMedia_path())
                        .addValue("thumb", fileUpload.getThumb()));
            }
        } catch (Exception e) {
            log.error("saveFileUpload|Data|" + fileUpload + "|Exception|" + e.getMessage(), e);
        }
        return -1;
    }


    public String getApkPath(String app, String enviroment) {
        String SQL = "select * from apk_download where enviroment = :enviroment and app = :app";
        try {
            List<String> list = cmsJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("enviroment", enviroment)
                    .addValue("app", app), new RowMapper<String>() {
                @Override
                public String mapRow(ResultSet resultSet, int i) throws SQLException {
                    return resultSet.getString("path");
                }
            });
            if (!list.isEmpty())
                return list.get(0);

        } catch (Exception e) {
            log.error("Error|{}", e.getMessage(), e);
        }
        return null;
    }
}
