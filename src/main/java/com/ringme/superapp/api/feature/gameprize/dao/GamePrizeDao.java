package com.ringme.superapp.api.feature.gameprize.dao;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.GameRewardConfig;
import com.ringme.superapp.api.dao.mysql.entity.UserRank;
import com.ringme.superapp.api.feature.gameprize.dao.entity.GameReward;
import com.ringme.superapp.api.feature.gameprize.dao.entity.GameScoreDaily;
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
import java.text.SimpleDateFormat;
import java.util.*;

@Repository
@Log4j2
public class GamePrizeDao {
    @Autowired
    @Qualifier("superapp_cmsNamedParameterJdbcTemplate")
    private NamedParameterJdbcTemplate superapp_cmsNamedParameterJdbcTemplate;
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;
    @Autowired
    private AppConfig appConfig;

    public boolean getEnableStatus() {
        try {
            String SQL = "SELECT * FROM app_version where type ='game_prize';";
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int enable = resultSet.getInt("revision");
                    return enable;
                }
            });
            if (list.size() > 0) {
                if (list.get(0) == 1) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.error("getEnableStatus|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    //    public void createNewRow(String dateString, String username, int score) {
//        String SQL = "INSERT INTO game_dashboard_log(id,msisdn,total_score) VALUES(:id,:msisdn,:total_score)";
//        try {
//            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
//                    .addValue("id", username + dateString)
//                    .addValue("msisdn", username)
//                    .addValue("total_score", score));
//        } catch (Exception e) {
//            log.error("createNewRow|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
//        }
//    }
    public void createNewRow(String username, int score) {
        String SQL = "INSERT INTO game_dashboard_week(msisdn,score) VALUES(:msisdn,:score)";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", username)
                    .addValue("score", score));
        } catch (Exception e) {
            log.error("createNewRow|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateRow(String dateString, String username, int score) {
        String SQL = "UPDATE game_dashboard_log SET total_score = total_score + :total_score WHERE id = :id";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", username + dateString)
                    .addValue("total_score", score));
        } catch (Exception e) {
            log.error("createNewRow|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
        }
    }

    //    public List<GameScoreDaily> getTopPlayer(String dateNow, int page, int size) {
//        String SQL = "select ls.msisdn, u.name, u.gender, ls.score, ls1.latest_updated_at from (\n" +
//                "SELECT msisdn, sum(total_score) as score from game_dashboard_log \n" +
//                "where created_at >= :date and created_at <= now()\n" +
//                "group by msisdn order by score desc limit :page,:size) ls \n" +
//                "left join (SELECT msisdn, MAX(updated_at) AS latest_updated_at\n" +
//                "FROM game_dashboard_log\n" +
//                "GROUP BY msisdn) ls1\n" +
//                "on ls.msisdn = ls1.msisdn , users u where u.username=ls.msisdn order by score desc,latest_updated_at;;";
//        try {
//            List<GameScoreDaily> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
//                    .addValue("date", dateNow)
//                    .addValue("page", page * size)
//                    .addValue("size", size), new RowMapper<GameScoreDaily>() {
//                @Override
//                public GameScoreDaily mapRow(ResultSet resultSet, int i) throws SQLException {
//                    GameScoreDaily gameScoreDaily = new GameScoreDaily();
//                    gameScoreDaily.setMsisdn(resultSet.getString("msisdn"));
//                    gameScoreDaily.setName(resultSet.getString("name"));
//                    gameScoreDaily.setScore(resultSet.getInt("score"));
//                    gameScoreDaily.setGender(resultSet.getInt("gender"));
//                    gameScoreDaily.setDate(resultSet.getDate("latest_updated_at"));
//                    return gameScoreDaily;
//                }
//            });
//            if (list.size() > 0) {
//                return list;
//            }
//
//        } catch (Exception e) {
//            log.error("getTopPlayer|FromDate|" + dateNow + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
//        }
//        return new ArrayList<>();
//    }
    public List<GameScoreDaily> getTopPlayer(String dateNow, int page, int size) {
        String SQL = "select a.msisdn, a.score, a.updated_at as latest_updated_at, b.gender, b.name from game_dashboard_week a\n" +
                "left join users b on a.msisdn = b.username\n" +
                "order by a.score desc, a.updated_at asc\n" +
                "limit 10";
        try {
            List<GameScoreDaily> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<GameScoreDaily>() {
                @Override
                public GameScoreDaily mapRow(ResultSet resultSet, int i) throws SQLException {
                    GameScoreDaily gameScoreDaily = new GameScoreDaily();
                    gameScoreDaily.setMsisdn(resultSet.getString("msisdn"));
                    gameScoreDaily.setName(resultSet.getString("name"));
                    gameScoreDaily.setScore(resultSet.getInt("score"));
                    gameScoreDaily.setGender(resultSet.getInt("gender"));
                    gameScoreDaily.setDate(resultSet.getDate("latest_updated_at"));
                    return gameScoreDaily;
                }
            });
            if (list.size() > 0) {
                return list;
            }

        } catch (Exception e) {
            log.error("getTopPlayer|FromDate|" + dateNow + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public int getMyScore(String msisdn, String dateNow) {
        String SQL = "select sum(total_score) as score from game_dashboard_log where created_at >=:date and created_at <= now() \n" +
                "and msisdn = :msisdn;";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("date", dateNow)
                    .addValue("msisdn", msisdn), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int score = resultSet.getInt("score");
                    return score;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getMyScore|Msisdn|" + msisdn + "|From|" + dateNow + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public String getUpdateTime(String msisdn) {
        String SQL = "select updated_at from game_dashboard_log where msisdn = :msisdn order by updated_at desc limit 1";
        try {
            List<String> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource().addValue("msisdn", msisdn), new RowMapper<String>() {
                @Override
                public String mapRow(ResultSet resultSet, int i) throws SQLException {
                    String date = resultSet.getString("updated_at");
                    return date;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getUpdateTime|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return "";
    }

    public int getMyRank(int scoreDay, String date_now, String updated_at) {
        String SQL = "select count(1) + 1 as my_rank from (select msisdn, sum(total_score) as score,max(updated_at) as updated_at from game_dashboard_log where created_at >=:date_now and created_at <= now() \n" +
                "group by msisdn) ls where ls.score > :score or (ls.score=:score and ls.updated_at < :updated_at);";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("score", scoreDay)
                    .addValue("date_now", date_now)
                    .addValue("updated_at", updated_at), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int rank = resultSet.getInt("my_rank");
                    return rank;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getMyRank|Score|" + scoreDay + "|Date_now|" + date_now + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public List<GameScoreDaily> getListCountScore(Date date) {
        String SQL = "select user_id, sum(score) as score from game_log where date(date)=:date group by user_id;";
        try {
            String date_string = new SimpleDateFormat("yyyy-MM-dd").format(date);
            List<GameScoreDaily> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("date", date_string), new RowMapper<GameScoreDaily>() {
                @Override
                public GameScoreDaily mapRow(ResultSet resultSet, int i) throws SQLException {
                    GameScoreDaily gameScoreDaily = new GameScoreDaily();
                    gameScoreDaily.setMsisdn(resultSet.getString("user_id"));
                    gameScoreDaily.setScore(resultSet.getInt("score"));
                    gameScoreDaily.setId(gameScoreDaily.getMsisdn() + date_string);
                    gameScoreDaily.setDate(date);
                    return gameScoreDaily;
                }
            });
            if (list.size() > 0) {
                return list;
            }
        } catch (Exception e) {
            log.error("getListCountScore|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public void saveGameScore(GameScoreDaily gameScoreDaily) {
        String SQL = "REPLACE INTO game_dashboard_log(id,msisdn,total_score,created_at,updated_at) " +
                "VALUES(:id,:msisdn,:total_score,:created_at,:created_at)";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", gameScoreDaily.getId())
                    .addValue("msisdn", gameScoreDaily.getMsisdn())
                    .addValue("total_score", gameScoreDaily.getScore())
                    .addValue("created_at", gameScoreDaily.getDate()));
        } catch (Exception e) {
            log.error("saveGameScore|Data|" + new Gson().toJson(gameScoreDaily) + "|Exception|" + e.getMessage(), e);
        }
    }

    public int removeLog(String date) {
        String SQL = "DELETE FROM game_log WHERE date <= :date";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource().addValue("date", date));
        } catch (Exception e) {
            log.error("removeLog|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public GameReward getGameReward() {
        String SQL = " SELECT * FROM icon_prize where active = 1 limit 1";
        try {
            List<GameReward> list = superapp_cmsNamedParameterJdbcTemplate.query(SQL, new MapSqlParameterSource(), new RowMapper<GameReward>() {
                @Override
                public GameReward mapRow(ResultSet resultSet, int i) throws SQLException {
                    GameReward gameReward = new GameReward();
                    gameReward.setId(resultSet.getString("id"));
                    gameReward.setType(resultSet.getString("type"));
                    gameReward.setValue(resultSet.getString("value"));
                    gameReward.setName(resultSet.getString("name"));
                    gameReward.setUrl(appConfig.getCdnDomainUrl() + resultSet.getString("link_icon"));
                    return gameReward;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getGameReward|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public List<GameScoreDaily> getTopPlayer(String start_date, String end_date) {
        String SQL = "select ls.msisdn, ls.language_code, ls.gender, u.name, ls.score, ls1.latest_updated_at from ( \n" +
                " SELECT msisdn, language_code, gender, sum(total_score) as score from game_dashboard_log  a join users b on a.msisdn=b.username\n" +
                " where a.created_at >= :start_date and a.created_at <= :end_date \n" +
                " group by msisdn order by score desc limit 10) ls  \n" +
                " left join (SELECT msisdn, MAX(updated_at) AS latest_updated_at \n" +
                " FROM game_dashboard_log WHERE updated_at <= :end_date \n" +
                " GROUP BY msisdn) ls1 \n" +
                " on ls.msisdn = ls1.msisdn , users u where u.username=ls.msisdn order by score desc,latest_updated_at";
        try {
            List<GameScoreDaily> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("start_date", start_date)
                    .addValue("end_date", end_date), new RowMapper<GameScoreDaily>() {
                @Override
                public GameScoreDaily mapRow(ResultSet resultSet, int i) throws SQLException {
                    GameScoreDaily gameScoreDaily = new GameScoreDaily();
                    gameScoreDaily.setMsisdn(resultSet.getString("msisdn"));
                    gameScoreDaily.setName(resultSet.getString("name"));
                    gameScoreDaily.setScore(resultSet.getInt("score"));
                    gameScoreDaily.setGender(resultSet.getInt("gender"));
                    gameScoreDaily.setDate(resultSet.getDate("latest_updated_at"));
                    gameScoreDaily.setLanguage_code(resultSet.getString("language_code"));
                    return gameScoreDaily;
                }
            });
            if (list.size() > 0) {
                return list;
            }

        } catch (Exception e) {
            log.error("getTopPlayer|startDate|" + start_date + "|endDate|" + end_date + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public Map<Integer, GameRewardConfig> getGameRewardConfig() {
        String SQL = "SELECT * FROM game_reward_config;";
        try {
            Map<Integer, GameRewardConfig> map = new HashMap<>();
            superappJdbcTemplate.query(SQL, new MapSqlParameterSource(),
                    (rs, rowNum) -> {
                        GameRewardConfig gameRewardConfig = new GameRewardConfig();
                        gameRewardConfig.setRank(rs.getInt("rank"));
                        gameRewardConfig.setMessage_in(rs.getString("message_in"));
                        gameRewardConfig.setMessage_en(rs.getString("message_en"));
                        gameRewardConfig.setType(rs.getString("type"));
                        gameRewardConfig.setValue(rs.getInt("value"));
                        map.put(gameRewardConfig.getRank(), gameRewardConfig);
                        return null;
                    });
            return map;
        } catch (Exception e) {
            log.error("getGameReward|Exception|" + e.getMessage(), e);
        }
        return new HashMap<>();
    }

    public void savePaymentLog(GameScoreDaily gameScoreDaily, GameRewardConfig gameRewardConfig, boolean ret) {
        String SQL = "INSERT INTO game_reward_payment(id,msisdn,total_score,rank,reward_type,reward_value,status)" +
                " VALUES(:id,:msisdn,:total_score,:rank,:reward_type,:reward_value,:status)";
        try {
            String date = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", date + gameScoreDaily.getMsisdn())
                    .addValue("msisdn", gameScoreDaily.getMsisdn())
                    .addValue("total_score", gameScoreDaily.getScore())
                    .addValue("rank", gameRewardConfig.getRank())
                    .addValue("reward_type", gameRewardConfig.getType())
                    .addValue("reward_value", gameRewardConfig.getValue())
                    .addValue("status", ret));
        } catch (Exception e) {
            log.error("savePaymentLog|Msisdn|" + gameScoreDaily.getMsisdn() + "|Exception|" + e.getMessage(), e);
        }
    }

    public int updateDashBoardWeek(String username, int score) {
        String SQL = "UPDATE game_dashboard_week SET score = score + :score WHERE msisdn = :msisdn";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", username)
                    .addValue("score", score));
            return result;
        } catch (Exception e) {
            log.error("updateDashBoardWeek|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
        }
        return -1;
    }

    public UserRank getUserRank(String msisdn) {
        String SQL = "SELECT \n" +
                "    s1.msisdn, \n" +
                "    s1.score, \n" +
                "    (\n" +
                "        SELECT COUNT(*) + 1 \n" +
                "        FROM game_dashboard_week s2 \n" +
                "        WHERE s2.score > s1.score\n" +
                "    ) AS 'rank',\n" +
                "    s1.updated_at as latest_updated_at\n" +
                "FROM \n" +
                "    game_dashboard_week s1\n" +
                "WHERE \n" +
                "    s1.msisdn = :msisdn;";
        try {
            List<UserRank> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("msisdn", msisdn), new RowMapper<UserRank>() {
                @Nullable
                @Override
                public UserRank mapRow(ResultSet resultSet, int i) throws SQLException {
                    UserRank rank = new UserRank();
                    rank.setMsisdn(resultSet.getString("msisdn"));
                    rank.setScore(resultSet.getInt("score"));
                    rank.setRank(resultSet.getInt("rank"));
                    return rank;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getUserRank|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public void resetGameBoard() {
        String SQL = "UPDATE game_dashboard_week SET score = 0 WHERE score>0";
        try {
            int result = superappJdbcTemplate.update(SQL, new MapSqlParameterSource());
            log.info("resetGameBoard|Result|" + result);
        } catch (Exception e) {
            log.error("resetGameBoard|Exception|" + e.getMessage(), e);
        }
    }
}
