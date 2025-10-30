package com.ringme.superapp.api.dao.mysql;

import com.ringme.superapp.api.dao.mysql.entity.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

@Repository
public class GameDao {
    private static final Logger log = LogManager.getLogger(GameDao.class);

    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    /**
     * lấy danh sách game
     *
     * @return
     */
    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-all'")
    public List<Game_Html5> getListGameApp() {
        List<Game_Html5> list = new ArrayList<>();
        String sql = "SELECT * FROM game_html5 Where visible=1 limit 10";
        list = superappJdbcTemplate.query(sql, new RowMapper<Game_Html5>() {
            @Override
            public Game_Html5 mapRow(ResultSet rs, int i) throws SQLException {
                Game_Html5 gameHtml5 = new Game_Html5();
                gameHtml5.setId(rs.getInt("id"));
                gameHtml5.setName(rs.getString("name"));
                gameHtml5.setLink(rs.getString("link"));
                gameHtml5.setDescription(rs.getString("description"));
                gameHtml5.setUploaded_date(rs.getString("uploaded_date"));
                gameHtml5.setCreated_date(rs.getString("created_date"));
                gameHtml5.setRecommend(rs.getInt("recommend"));
                gameHtml5.setBanner(rs.getString("banner"));
                gameHtml5.setIcon(rs.getString("icon"));
                gameHtml5.setVisible(rs.getInt("visible"));
                gameHtml5.setOrder(rs.getString("order"));
                gameHtml5.setFont(rs.getString("font"));
                return gameHtml5;
            }
        });
        //log.info("GameDAO|getListGameApp|connect");
        return list;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-all-v2:' + #page + ':' + #size")
    public List<Game_Html5> getListGameAppV2(Integer page, Integer size) {
        long start = System.currentTimeMillis();
        try {
            String sql = "SELECT * FROM game_html5 Where visible = 1 limit :offset, :limit";
            Map<String, Object> params = new HashMap<>();
            params.put("offset", page * size);
            params.put("limit", size);
            List<Game_Html5> list = superappJdbcTemplate.query(sql, params, (rs, rowNum) -> {
                Game_Html5 gameHtml5 = new Game_Html5();
                gameHtml5.setId(rs.getInt("id"));
                gameHtml5.setName(rs.getString("name"));
                gameHtml5.setLink(rs.getString("link"));
                gameHtml5.setDescription(rs.getString("description"));
                gameHtml5.setUploaded_date(rs.getString("uploaded_date"));
                gameHtml5.setCreated_date(rs.getString("created_date"));
                gameHtml5.setRecommend(rs.getInt("recommend"));
                gameHtml5.setBanner(rs.getString("banner"));
                gameHtml5.setIcon(rs.getString("icon"));
                gameHtml5.setVisible(rs.getInt("visible"));
                gameHtml5.setOrder(rs.getString("order"));
                gameHtml5.setFont(rs.getString("font"));
                return gameHtml5;
            });
            log.info("page: {} | size: {} | items: {} | Exe: {}", page, size, list.size(), System.currentTimeMillis() - start);
            return list;
        } catch (Exception e) {
            log.error("Exe: {} | Error: {}", System.currentTimeMillis() - start, e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    /**
     * Lay danh Sach Category
     */
    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-all-category'")
    public List<Game_Category> getListCategory( ) {
        List<Game_Category> list = new ArrayList<>();

        String sql = "Select * from game_category;";
        try {
            list = superappJdbcTemplate.query(sql, new RowMapper<Game_Category>() {
                @Override
                public Game_Category mapRow(ResultSet rs, int i) throws SQLException {
                    Game_Category category = new Game_Category();
                    category.setId(rs.getInt("id"));
                    category.setName(rs.getString("name"));
                    category.setUploaded_date(rs.getString("uploaded_date"));
                    category.setCreated_date(rs.getString("created_date"));
                    category.setOrder(rs.getString("order"));
                    category.setIcon(rs.getString("icon"));
                    category.setStatus(rs.getInt("status"));
                    return category;
                }
            });
        } catch (Exception e) {
            log.error("getListCategory|Exception|" + e.getMessage(), e);
            return null;
        }
        //log.info("getListCategory|Success|" + list.size());
        return list;
    }

    /**
     * Lấy danh sách game, category
     */
    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-category'")
    public List<Game_By_Category> getListGameCategory() {
        log.info("Get game category from db");
        List<Game_By_Category> list = new ArrayList<>();
        String sql = "Select a.id AS game_id, a.name AS game_name, a.link, a.description, a.created_date AS game_created_date, \n" +
                "                a.uploaded_date AS game_uploaded_date, a.recommend, a.banner AS game_banner, a.icon AS game_icon, a.visible, a.order AS game_order, a.font,\n" +
                "                b.id AS cg_id, b.name AS cg_name, b.created_date AS cg_created_date, b.uploaded_date AS cg_uploaded_date,\n" +
                "                b.order AS cg_order, b.icon AS cg_icon, b.status, c.id AS gc_id\n" +
                "                from game_html5 a , game_category b, game_by_category c\n" +
                "                Where a.visible=1 And a.id = c.game_id AND b.id = c.category_id Order by b.id ;";
        try {
            list = superappJdbcTemplate.query(sql, new MapSqlParameterSource(), new RowMapper<Game_By_Category>() {
                @Override
                public Game_By_Category mapRow(ResultSet rs, int i) throws SQLException {
                    Game_By_Category game_category = new Game_By_Category();
                    Game_Html5 gameHtml5 = new Game_Html5();
                    Game_Category category = new Game_Category();
                    gameHtml5.setId(rs.getInt("game_id"));
                    gameHtml5.setName(rs.getString("game_name"));
                    gameHtml5.setLink(rs.getString("link"));
                    gameHtml5.setDescription(rs.getString("description"));
                    gameHtml5.setUploaded_date(rs.getString("game_uploaded_date"));
                    gameHtml5.setCreated_date(rs.getString("game_created_date"));
                    gameHtml5.setRecommend(rs.getInt("recommend"));
                    gameHtml5.setBanner(rs.getString("game_banner"));
                    gameHtml5.setIcon(rs.getString("game_icon"));
                    gameHtml5.setVisible(rs.getInt("visible"));
                    gameHtml5.setOrder(rs.getString("game_order"));
                    gameHtml5.setFont(rs.getString("font"));

                    category.setId(rs.getInt("cg_id"));
                    category.setName(rs.getString("cg_name"));
                    category.setUploaded_date(rs.getString("cg_uploaded_date"));
                    category.setCreated_date(rs.getString("cg_created_date"));
                    category.setOrder(rs.getString("cg_order"));
                    category.setIcon(rs.getString("cg_icon"));
                    category.setStatus(rs.getInt("status"));

                    game_category.setId(rs.getInt("gc_id"));
                    game_category.setCategory(category);
                    game_category.setGameHtml5(gameHtml5);
                    return game_category;
                }
            });
        } catch (Exception e) {
            log.error("getListGame|Exception|" + e.getMessage(), e);
        }
        //log.info("GameDAO|getListGame|Success|Count=" + list.size());
        return list;
    }

    /**
     * lưu lịch sử chơi game
     *
     * @param gameLog
     * @return
     */
    public int saveGameLog(GameLog gameLog) {
        String sql = "INSERT INTO game_log(id ,game_id, user_id,score,date) VALUE(:id, :gameId, :username, :score,:time);";
        try {
            MapSqlParameterSource params = new MapSqlParameterSource();
            String id = String.valueOf(gameLog.getGameId()) + String.valueOf(System.currentTimeMillis());
            params.addValue("id", id);
            params.addValue("username", gameLog.getUserId());
            params.addValue("gameId", gameLog.getGameId());
            params.addValue("score", gameLog.getScore());
            params.addValue("time", gameLog.getTime());
            int i = superappJdbcTemplate.update(sql, params);
            if (i == 1) {
                //log.info("SaveGameLog|Success|" + new Gson().toJson(gameLog));
                return i;
            } else {
                //log.info("SaveGameLog|Fail|" + new Gson().toJson(gameLog));
                return i;
            }
        } catch (Exception e) {
            log.error("SaveGameLog|Fail|Exception|" + e.getMessage(), e);
            return -1;
        }
    }

    /**
     * lưu điểm cao
     *
     * @param game_highscore
     * @return
     */
    public int saveGameHighScore(Game_Highscore game_highscore) {
        String sql = "INSERT INTO game_highscore(id ,game_id, user_id, highscore) VALUE(:id,:gameId, :username, :highscore);";
        try {
            MapSqlParameterSource params = new MapSqlParameterSource();

            params.addValue("id", game_highscore.getId());
            params.addValue("gameId", game_highscore.getGameId());
            params.addValue("username", game_highscore.getUsername());
            params.addValue("highscore", game_highscore.getHighscore());
            int i = superappJdbcTemplate.update(sql, params);
            if (i != 0) {
                //  log.info("GameDAO|saveGameScore|SUCCESS|" + game_highscore.getUsername() + "|" + game_highscore.getGameId() + "|" + game_highscore.getHighscore());
                return i;
            } else {
                // log.info("GameDAO|saveGameScore|FAIL|" + game_highscore.getUsername() + "|" + game_highscore.getGameId() + "|" + game_highscore.getHighscore());
                return i;
            }
        } catch (Exception e) {
            log.error("GameDAO|saveGameScore|Exception|" + e.getMessage(), e);
            return -1;
        }
    }

    /**
     * update điểm cao
     *
     * @param game_highscore
     * @return
     */
    public int updateGameHighScore(Game_Highscore game_highscore) {
        String sql = "UPDATE game_highscore SET highscore=:highscore WHERE id=:id;";
        try {
            MapSqlParameterSource params = new MapSqlParameterSource();
            params.addValue("highscore", game_highscore.getHighscore());
            params.addValue("id", game_highscore.getId());
            int i = superappJdbcTemplate.update(sql, params);
            if (i == 1) {
                //  log.info("GameDAO|updateGameHighScore|SUCCESS|" + game_highscore.getUsername() + "|" + game_highscore.getGameId() + "|" + game_highscore.getHighscore());
                return i;
            } else {
                //  log.info("GameDAO|updateGameHighScore|FAIL|" + game_highscore.getUsername() + "|" + game_highscore.getGameId() + "|" + game_highscore.getHighscore());
                return i;
            }
        } catch (Exception e) {
            log.error("GameDAO|UpdateGameHighScore|FAIL|Exception|" + e.getMessage(), e);
            return -1;
        }
    }

    /**
     * lấy điểm cao
     *
     * @param username
     * @param gameId
     * @return
     */
    public Game_Highscore getGameHighScore(String username, int gameId) {
        String sql = "SELECT * FROM game_highscore WHERE user_id=:username AND game_id=:gameId;";
        try {
            MapSqlParameterSource params = new MapSqlParameterSource();
            params.addValue("username", username);
            params.addValue("gameId", gameId);
            Game_Highscore game_highscore = superappJdbcTemplate.query(sql, params, new ResultSetExtractor<Game_Highscore>() {
                @Override
                public Game_Highscore extractData(ResultSet resultSet) throws SQLException, DataAccessException {
                    if (resultSet.next()) {
                        Game_Highscore game_highscore1 = new Game_Highscore();
                        game_highscore1.setId(resultSet.getString("id"));
                        game_highscore1.setGameId(resultSet.getInt("game_id"));
                        game_highscore1.setUsername(resultSet.getString("user_id"));
                        game_highscore1.setHighscore(resultSet.getInt("highscore"));
                        return game_highscore1;
                    }
                    return null;
                }
            });
            return game_highscore;
        } catch (Exception e) {
            log.error("GameDAO|GetGameHighScore|FAIL|" + username + "|" + gameId + "|Exception|" + e.getMessage(), e);
            return new Game_Highscore();
        }
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-' + #category + '-' + #offset + '-' + #limit")
    public List<Game_Html5> getListGameByCategory(int offset, int limit, String category) {
        log.info("Get game from db with catgory: {}, offset: {}, limit: {}", category, offset, limit);
        List<Game_Html5> list = new ArrayList<>();
        String sql = "Select a.id, a.name, a.link, a.created_date, a.uploaded_date,\n" +
                "a.description, a.banner, a.icon, a.recommend, a.visible, a.order, a.font\n" +
                "from game_html5 a, game_category b, game_by_category c\n" +
                "where a.visible=1 And a.id=c.game_id And b.id=c.category_id And b.name= :category limit :offset,:limit;";
        list = superappJdbcTemplate.query(sql, new MapSqlParameterSource().
                addValue("category", category).
                addValue("offset", offset * limit).
                addValue("limit", limit), new RowMapper<Game_Html5>() {
            @Override
            public Game_Html5 mapRow(ResultSet rs, int i) throws SQLException {
                Game_Html5 gameHtml5 = new Game_Html5();
                gameHtml5.setId(rs.getInt("id"));
                gameHtml5.setName(rs.getString("name"));
                gameHtml5.setLink(rs.getString("link"));
                gameHtml5.setDescription(rs.getString("description"));
                gameHtml5.setUploaded_date(rs.getString("uploaded_date"));
                gameHtml5.setCreated_date(rs.getString("created_date"));
                gameHtml5.setRecommend(rs.getInt("recommend"));
                gameHtml5.setBanner(rs.getString("banner"));
                gameHtml5.setIcon(rs.getString("icon"));
                gameHtml5.setVisible(rs.getInt("visible"));
                gameHtml5.setOrder(rs.getString("order"));
                gameHtml5.setFont(rs.getString("font"));
                return gameHtml5;
            }
        });
        //log.info("GameDAO|getListGameByCategory|Success");
        return list;
    }

    public void saveGameGetScore(Game_GetScore game_getScore) {
        String Sql = "Insert Into game_getscore(id, game_id, user_id, score, date) Values(:id, :game_id, :user_id, :score, :date);";
        String id = String.valueOf(game_getScore.getGame_id()) + System.currentTimeMillis();
        String date = new SimpleDateFormat("yyyy-MM-dd").format(Calendar.getInstance().getTime());

        int i = superappJdbcTemplate.update(Sql, new MapSqlParameterSource().
                addValue("id", id).
                addValue("game_id", game_getScore.getGame_id()).
                addValue("user_id", game_getScore.getUser_id()).
                addValue("score", game_getScore.getScore()).
                addValue("date", date));
        //log.info("GameDAO|saveGameGetScore|" + id + "|" + game_getScore.getGame_id() + "|" + game_getScore.getUser_id() + "|" + game_getScore.getScore() + "|" + date);
    }

    public List<Integer> getGameId() {
        String Sql = "select id from game_html5 where visible = 1;";
        try {
            List<Integer> list = superappJdbcTemplate.queryForList(Sql, new MapSqlParameterSource(), Integer.class);
            return list;
        } catch (Exception e) {
            log.error("getGameId|Exception|" + e.getMessage(), e);
            return null;
        }

    }

    public void saveGameStat(String date) {
        log.info("saveGameStat|Connect");
        String Sql = "Insert into game_stat(id, game_id, date, getScore, submit, user_number) \n" +
                "Values(:id, :game_id, :date, :getScore, :submit, :user_number);";
        try {
            String datePrevious = previousDateString(date);
            List<Integer> list = this.getGameId();
            if (list != null) {
                for (Integer s : list) {
                    log.info("saveGameStat|Info|" + s);
                    String id = String.valueOf(s) + System.currentTimeMillis();
                    long start = System.currentTimeMillis();
                    int getScore = getCountGetScore(String.valueOf(s), datePrevious);
                    long check = System.currentTimeMillis();
                    log.info("getScore|" + s + "|" + datePrevious + "|" + getScore + "|" + (check - start));
                    int submit = getCountSubmit(String.valueOf(s), datePrevious);
                    long check1 = System.currentTimeMillis();
                    log.info("submit|" + s + "|" + datePrevious + "|" + submit + "|" + (check1 - check));
                    int user_number = getCountPlayer(String.valueOf(s), datePrevious);
                    long check2 = System.currentTimeMillis();
                    log.info("user_number|" + s + "|" + datePrevious + "|" + user_number + "|" + (check2 - check1));
                    int i = superappJdbcTemplate.update(Sql, new MapSqlParameterSource()
                            .addValue("id", id)
                            .addValue("game_id", s)
                            .addValue("date", datePrevious)
                            .addValue("getScore", getScore)
                            .addValue("submit", submit)
                            .addValue("user_number", user_number));
                    if (i == 1) {
                        log.info("saveGameStat|" + s + "|" + datePrevious + "|" + getScore + "|" + submit + "|" + user_number + "|Success");
                    } else {
                        log.info("saveGameStat|" + s + "|" + datePrevious + "|" + getScore + "|" + submit + "|" + user_number + "|Fail");
                    }
                }
            } else {
                log.info("saveGameStat|No game available");
            }
        } catch (Exception e) {
            log.error("saveGameStat|Exception|" + e.getMessage(), e);
        }

    }

    public String previousDateString(String dateString)
            throws ParseException {
        // Create a date formatter using your format string
        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

        // Parse the given date string into a Date object.
        // Note: This can throw a ParseException.
        Date myDate = dateFormat.parse(dateString);

        // Use the Calendar class to subtract one day
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(myDate);
        calendar.add(Calendar.DAY_OF_YEAR, -1);

        // Use the date formatter to produce a formatted date string
        Date previousDate = calendar.getTime();
        String result = dateFormat.format(previousDate);

        return result;
    }

    public List<Game_Html5> searchGame(String game, int offset, int limit) {
        String Sql = "select * from game_html5 where name like :game limit :offset, :limit;";
        List<Game_Html5> list = new ArrayList<>();
        String key = "%" + game + "%";
        list = superappJdbcTemplate.query(Sql, new MapSqlParameterSource().
                addValue("game", key).
                addValue("offset", offset).
                addValue("limit", limit), new RowMapper<Game_Html5>() {
            @Override
            public Game_Html5 mapRow(ResultSet rs, int i) throws SQLException {
                Game_Html5 gameHtml5 = new Game_Html5();
                gameHtml5.setId(rs.getInt("id"));
                gameHtml5.setName(rs.getString("name"));
                gameHtml5.setLink(rs.getString("link"));
                gameHtml5.setDescription(rs.getString("description"));
                gameHtml5.setUploaded_date(rs.getString("uploaded_date"));
                gameHtml5.setCreated_date(rs.getString("created_date"));
                gameHtml5.setRecommend(rs.getInt("recommend"));
                gameHtml5.setBanner(rs.getString("banner"));
                gameHtml5.setIcon(rs.getString("icon"));
                gameHtml5.setVisible(rs.getInt("visible"));
                gameHtml5.setOrder(rs.getString("order"));
                gameHtml5.setFont(rs.getString("font"));
                return gameHtml5;
            }
        });
        // log.info("GameDAO|getListGameApp|connect");
        return list;
    }

    @Cacheable(cacheManager = "rc", cacheNames = "rc60m", key = "'game-id:' + #gameId")
    public Game_Html5 getGame(int gameId) {
        log.info("Get game with id = {} from db", gameId);
        String Sql = "SELECT * FROM game_html5 WHERE id=:id;";
        try {
            MapSqlParameterSource params = new MapSqlParameterSource();
            params.addValue("id", gameId);
            Game_Html5 game = superappJdbcTemplate.query(Sql, params, new ResultSetExtractor<Game_Html5>() {
                @Override
                public Game_Html5 extractData(ResultSet rs) throws SQLException, DataAccessException {
                    if (rs.next()) {
                        Game_Html5 gameHtml5 = new Game_Html5();
                        gameHtml5.setId(rs.getInt("id"));
                        gameHtml5.setName(rs.getString("name"));
                        gameHtml5.setLink(rs.getString("link"));
                        gameHtml5.setDescription(rs.getString("description"));
                        gameHtml5.setUploaded_date(rs.getString("uploaded_date"));
                        gameHtml5.setCreated_date(rs.getString("created_date"));
                        gameHtml5.setRecommend(rs.getInt("recommend"));
                        gameHtml5.setBanner(rs.getString("banner"));
                        gameHtml5.setIcon(rs.getString("icon"));
                        gameHtml5.setVisible(rs.getInt("visible"));
                        gameHtml5.setOrder(rs.getString("order"));
                        gameHtml5.setFont(rs.getString("font"));
                        return gameHtml5;
                    }
                    return null;
                }
            });
            return game;
        } catch (Exception e) {
            log.error("GameDAO|getGameHighScore|FAIL|" + "|" + gameId + "|Exception|" + e.getMessage(), e);
            return null;
        }
    }

    public int getUserGame(String msisdn, String startDate, String endDate) {
        String SQL = "Select count(distinct(game_id)) as count from game_log where user_id=:user_id " +
                "and date between :startDate and :endDate ";
        try {
            MapSqlParameterSource parameterSource = new MapSqlParameterSource();
            parameterSource.addValue("user_id", msisdn).
                    addValue("startDate", startDate).
                    addValue("endDate", endDate);
            int num = superappJdbcTemplate.queryForObject(SQL, parameterSource, Integer.class);
            log.info("getCount=" + num);
            return num;
        } catch (Exception e) {
            log.error("getUserGame|Exception|" + e.getMessage(), e);
            return 0;
        }
    }

    public int deleteGameLog(String msisdn) {
        try {
            String SQL = "DELETE FROM game_log WHERE user_id = :user_id";
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("user_id", msisdn));
        } catch (Exception e) {
            log.error("deleteGameLog|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int deleteHighscore(String msisdn) {
        try {
            String SQL = "DELETE FROM game_highscore WHERE user_id = :user_id";
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("user_id", msisdn));
        } catch (Exception e) {
            log.error("deleteHighscore|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int deleteDashboard(String msisdn) {
        try {
            String SQL = "DELETE FROM game_dashboard_log WHERE msisdn = :user_id";
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("user_id", msisdn));
        } catch (Exception e) {
            log.error("deleteDashboard|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getCountGetScore(String game_id, String date) {
        String SQL = "Select count(*) as count from game_getscore \n" +
                " where game_id=:game_id and date=:date";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("game_id", game_id)
                    .addValue("date", date), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getCountGetScore|Game|" + game_id + "|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getCountSubmit(String game_id, String date) {
        String SQL = "select count(*) as count from game_log\n" +
                " where game_id=:game_id and date(date)=:date";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("game_id", game_id)
                    .addValue("date", date), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getCountSubmit|Game|" + game_id + "|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int getCountPlayer(String game_id, String date) {
        String SQL = "select count(distinct(user_id)) as count from game_log\n" +
                " where game_id=:game_id and date(date)=:date";
        try {
            List<Integer> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("game_id", game_id)
                    .addValue("date", date), new RowMapper<Integer>() {
                @Override
                public Integer mapRow(ResultSet resultSet, int i) throws SQLException {
                    int count = resultSet.getInt("count");
                    return count;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getCountPlayer|Game|" + game_id + "|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public void saveGameStat() {
        String date = new SimpleDateFormat("yyyy-MM-dd").format(Calendar.getInstance().getTime());
        saveGameStat(date);
    }
}
