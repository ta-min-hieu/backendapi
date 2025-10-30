package com.ringme.superapp.api.feature.gameprize.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.GameRewardConfig;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UserRank;
import com.ringme.superapp.api.feature.gameprize.dao.GamePrizeDao;
import com.ringme.superapp.api.feature.gameprize.dao.entity.GameReward;
import com.ringme.superapp.api.feature.gameprize.dao.entity.GameScoreDaily;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.merchant.MerchantService;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@Log4j2
public class GamePrizeService {
    @Autowired
    private GamePrizeDao dao;
    @Autowired
    private RedisService redisService;
    @Autowired
    private UserInfoCollection userInfoCollection;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private UsersDao userDao;
    @Autowired
    MerchantService merchantService;
    @Autowired
    private MessageService messageService;

    public boolean getEnableStatus() {
        boolean is_enable = true;
        try {
            String key = "GamePrizeEnableStatus";
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            log.info("redisResult|" + redisResult);
            if (StringUtils.isEmpty(redisResult)) {
                is_enable = dao.getEnableStatus();
                redisService.getRedisUICluster().opsForValue().set(key, String.valueOf(is_enable));
                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                log.info("getEnableStatus|GamePrizeEnableStatus|To Redis|" + is_enable);
            } else {
                is_enable = Boolean.parseBoolean(redisResult);
            }
        } catch (Exception e) {
            log.error("getEnableStatus|Exception|" + e.getMessage(), e);
        }
        return is_enable;
    }

    //    public void addDailyScore(String username, int score) {
//        try {
//            log.info("addDailyScore|Save|Username|" + username + "|Score|" + score);
//            String date_String = new SimpleDateFormat("yyyyMMdd").format(new Date());
//            String key = "GamePrize:" + date_String + ":" + username;
//            long redisResult = redisService.getRedisUICluster().opsForValue().increment(key, 1L);
//            if (redisResult == 1) {
//                dao.createNewRow(date_String, username, score);
//                redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
//                log.info("addDailyScore|Create|Username|" + username + "|Score|" + score);
//            } else {
//                dao.updateRow(date_String, username, score);
//                log.info("addDailyScore|Update|Username|" + username + "|Score|" + score);
//            }
//        } catch (Exception e) {
//            log.error("addDailyScore|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
//        }
//    }
    public void addDailyScore(String username, int score) {
        try {
            log.info("addDailyScore|Save|Username|" + username + "|Score|" + score);
            int redisResult = dao.updateDashBoardWeek(username, score);
            if (redisResult != 1) {
                dao.createNewRow(username, score);
                log.info("addDailyScore|Create|Username|" + username + "|Score|" + score);
            } else {
                log.info("addDailyScore|Update|Username|" + username + "|Score|" + score);
            }
            // clear cache
            String key = "GamePrize:Rank:" + username;
            redisService.getRedisUICluster().delete(key);
            JsonObject gameBoard = getData();
            JsonObject myrank = getMyRanking(username);
            int myScore = myrank.get("data").getAsJsonObject().get("score_week").getAsInt();
            JsonArray top_week = gameBoard.get("week").getAsJsonArray();
            for (int i = 0; i < top_week.size(); i++) {
                JsonObject object = top_week.get(i).getAsJsonObject();
                String msisdn = object.get("msisdn").getAsString();
                int score_ = object.get("score").getAsInt();
                if (username.equals(msisdn) || myScore > score_) {
                    redisService.getRedisUICluster().delete("GamePrizeData");
                    break;
                }
            }
        } catch (Exception e) {
            log.error("addDailyScore|Msisdn|" + username + "|Score|" + score + "|Exception|" + e.getMessage(), e);
        }
    }

    public JsonObject getData() {
        JsonObject jsonObject = new JsonObject();
        String key = "GamePrizeData";
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                jsonObject = getDataDashboard(0, 10);
                if (jsonObject.get("code").getAsString().equals("200")) {
                    redisService.getRedisUICluster().opsForValue().set(key, jsonObject.toString());
                    redisService.getRedisUICluster().expire(key, 6, TimeUnit.HOURS);
                    log.info("getData|To Redis|Key|" + key + "|Data|" + jsonObject);
                } else {
                    log.info("getData|Error|No Data");
                }
            } else {
                jsonObject = new Gson().fromJson(redisResult, JsonObject.class);
                log.info("getData|From Redis|Key|" + key + "|Data|" + jsonObject);
            }
        } catch (Exception e) {
            log.error("getData|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    public JsonObject getDataDashboard(int page, int size) {
        JsonObject jsonObject = new JsonObject();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");

            Date date_week = new Date();
            if (date_week.getDay() == 0) {
                date_week.setDate(date_week.getDate() - 7);
            } else {
                date_week.setDate(date_week.getDate() - date_week.getDay() + 1);
            }
            String date_week_string = sdf.format(date_week) + " 00:00:00";
            log.info("date_week_string|" + date_week_string);
            List<GameScoreDaily> top_week = dao.getTopPlayer(date_week_string, page, size);
            GameReward gameReward = dao.getGameReward();
            if (gameReward != null) {
                jsonObject.addProperty("prize_icon", gameReward.getUrl());
            } else {
                jsonObject.addProperty("prize_icon", "");
            }
            for (GameScoreDaily s : top_week) {
                UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(s.getMsisdn());
                User user = userDao.getActiveUser(s.getMsisdn());
                log.info("DATA AVATAR|" + new Gson().toJson(avatar));
                log.info("DATA GENDER|" + new Gson().toJson(user));
                String avatar_url = "";
                if (avatar != null) {
                    avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath();
                }
                Integer gender = null;
                if (user != null) {
                    if (user.getGender() != null) {
                        gender = user.getGender();
                    }
                }
                s.setAvatar(avatar_url);
                s.setGender(gender);
            }
            jsonObject.add("week", new Gson().toJsonTree(top_week));
        } catch (Exception e) {
            log.error("getDataDashboard|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Exception");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    public JsonObject getMyRanking(String msisdn) {
        JsonObject jsonObject = new JsonObject();
        try {
            String key = "GamePrize:Rank:" + msisdn;
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                jsonObject = getMyRankingByMsisdnV2(msisdn);
                if (jsonObject.get("code").getAsString().equals("200")) {
                    redisService.getRedisUICluster().opsForValue().set(key, jsonObject.toString());
                    redisService.getRedisUICluster().expire(key, 30, TimeUnit.MINUTES);
                    log.info("getMyRanking|Msisdn|" + msisdn + "|To Redis|" + jsonObject);
                } else {
                    log.info("getMyRanking|Msisdn|" + msisdn + "|No Data");
                }
            } else {
                jsonObject = new Gson().fromJson(redisResult, JsonObject.class);
                log.info("getMyRanking|Msisdn|" + msisdn + "|From Redis|" + jsonObject);
            }

        } catch (Exception e) {
            log.error("getMyRanking|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Exception");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    private JsonObject getMyRankingByMsisdnV2(String msisdn) {
        JsonObject jsonObject = new JsonObject();
        try {
            UserRank userRank = dao.getUserRank(msisdn);
            int score_week = 0;
            int rank_week = 0;
            if (userRank != null) {
                score_week = userRank.getScore();
                rank_week = userRank.getRank();
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            JsonObject data = new JsonObject();
            data.addProperty("score_week", score_week);
            data.addProperty("rank_week", rank_week);
            jsonObject.add("data", data);
        } catch (Exception e) {
            log.error("getMyRankingByMsisdnV2|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject;
    }

    private JsonObject getMyRankingByMsisdn(String msisdn) {
        JsonObject jsonObject = new JsonObject();
        try {
            String updated_at = dao.getUpdateTime(msisdn);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            int rank_week = 0;
            Date date_week = new Date();
            if (date_week.getDay() == 0) {
                date_week.setDate(date_week.getDate() - 7);
            } else {
                date_week.setDate(date_week.getDate() - date_week.getDay() + 1);
            }
            String date_week_string = sdf.format(date_week) + " 00:00:00";
            log.info("date_week_string|" + date_week_string);
            int score_week = dao.getMyScore(msisdn, date_week_string);
            if (!StringUtils.isEmpty(updated_at)) {
                if (score_week > 0) {
                    rank_week = dao.getMyRank(score_week, date_week_string, updated_at);
                }
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            JsonObject data = new JsonObject();
            data.addProperty("score_week", score_week);
            data.addProperty("rank_week", rank_week);
            jsonObject.add("data", data);
        } catch (Exception e) {
            log.error("getMyRankingByMsisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    public void reCountScore(String startDate, String endDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            Date start_date = sdf.parse(startDate);
            Date end_date = sdf.parse(endDate);
            Calendar start = Calendar.getInstance();
            start.setTime(start_date);
            Calendar end = Calendar.getInstance();
            end.setTime(end_date);
            for (Date date = start.getTime(); start.before(end); start.add(Calendar.DATE, 1), date = start.getTime()) {
                CountScore(date);
            }
        } catch (Exception e) {
            log.error("reCountScore|From|" + startDate + "|To|" + endDate + "|Exception|" + e.getMessage(), e);
        }
    }

    private void CountScore(Date date) {
        try {
            log.info("CountScore|Date|" + date + "|START");
            long start = System.currentTimeMillis();
            List<GameScoreDaily> list = dao.getListCountScore(date);
            for (GameScoreDaily gameScoreDaily : list) {
                dao.saveGameScore(gameScoreDaily);
            }
            long proc = System.currentTimeMillis() - start;
            log.info("CountScore|Date|" + date + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("CountScore|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
    }

    public int removeLog(String date) {
        return dao.removeLog(date);
    }

    public String getDataByDate(String startDate, String endDate) {
        JsonObject jsonObject = new JsonObject();
        log.info("getData|startDate|" + startDate + "|endDate|" + endDate + "|START|");
        String key = "getDataByDate:" + startDate + ":" + endDate;
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                jsonObject = getDataDashboard(startDate, endDate);
                if (jsonObject.get("code").getAsString().equals("200")) {
                    redisService.getRedisUICluster().opsForValue().set(key, jsonObject.toString());
                    redisService.getRedisUICluster().expire(key, 10, TimeUnit.MINUTES);
                    log.info("getData|To Redis|Key|" + key + "|Data|" + jsonObject);
                } else {
                    log.info("getData|Error|No Data");
                }
            } else {
                jsonObject = new Gson().fromJson(redisResult, JsonObject.class);
                log.info("getData|From Redis|Key|" + key + "|Data|" + jsonObject);
            }
        } catch (Exception e) {
            log.error("getData|startDate|" + startDate + "|endDate|" + endDate + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject.toString();
    }

    private JsonObject getDataDashboard(String startDate, String endDate) {
        JsonObject jsonObject = new JsonObject();
        try {
            if (!checkDate(startDate) || !checkDate(endDate)) {
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("message", "Input date type error");
                jsonObject.add("data", null);
                return jsonObject;
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            List<GameScoreDaily> top_week = dao.getTopPlayer(startDate + " 00:00:00", endDate + " 23:59:59");
            GameReward gameReward = dao.getGameReward();
            if (gameReward != null) {
                jsonObject.addProperty("prize_icon", gameReward.getUrl());
            } else {
                jsonObject.addProperty("prize_icon", "");
            }
            for (GameScoreDaily s : top_week) {
                UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(s.getMsisdn());
                log.info("DATA|" + new Gson().toJson(avatar));
                String avatar_url = "";
                if (avatar != null) {
                    avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath();
                }
                s.setAvatar(avatar_url);
            }
            jsonObject.add("week", new Gson().toJsonTree(top_week));
        } catch (Exception e) {
            log.error("getDataDashboard|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("message", "Exception");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    private boolean checkDate(String endDate) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd").parse(endDate);
            if (endDate.length() > 10 || endDate.length() < 8) {
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("checkDate|Date|" + endDate + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public String payForTopGamer(String startDate, String endDate) {
        JsonObject jsonObject = new JsonObject();
        try {
            List<GameScoreDaily> top_week = dao.getTopPlayer(startDate + " 00:00:00", endDate + " 23:59:59");
            Map<Integer, GameRewardConfig> map = dao.getGameRewardConfig();
            JsonArray jsonArray = new JsonArray();
            for (int i = 0; i < top_week.size(); i++) {
                JsonObject object = new JsonObject();
                String msg = "";
                int rank = i + 1;
                GameScoreDaily gameScoreDaily = top_week.get(i);
                GameRewardConfig gameRewardConfig = map.get(rank);
                int value = gameRewardConfig.getValue();
                log.info("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|Top|" + rank + "|Type|" + gameRewardConfig.getType() + "|Value|" + value);
                if (gameRewardConfig.getType().equalsIgnoreCase("DATA")) {
                    boolean ret = merchantService.payTopupData(1, gameScoreDaily.getMsisdn(), String.valueOf(value));
                    if (!ret) {
                        log.error("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|DATA|" + value + "|Fail");
                        for (int j = 1; j <= 3; j++) {
                            log.info("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|DATA|" + value + "|Try|" + i);
                            ret = merchantService.payTopupData(1, gameScoreDaily.getMsisdn(), String.valueOf(value));
                            if (ret) {
                                break;
                            }
                        }
                    }
                    dao.savePaymentLog(gameScoreDaily, gameRewardConfig, ret);
                } else if (gameRewardConfig.getType().equalsIgnoreCase("MONEY")) {
                    boolean ret = merchantService.payTopup(MerchantService.ACTION_TYPE_MONEY, gameScoreDaily.getMsisdn(), String.valueOf(value));
                    if (!ret) {
                        log.error("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|MONEY|" + value + "|Fail");
                        for (int j = 1; j <= 3; j++) {
                            log.info("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|MONEY|" + value + "|Try|" + i);
                            ret = merchantService.payTopupData(1, gameScoreDaily.getMsisdn(), String.valueOf(value));
                            if (ret) {
                                break;
                            }
                        }
                    }
                    dao.savePaymentLog(gameScoreDaily, gameRewardConfig, ret);
                }
                // send sms oa
                if (gameScoreDaily.getLanguage_code().equalsIgnoreCase("IN")) {
                    msg = gameRewardConfig.getMessage_in();
                } else {
                    msg = gameRewardConfig.getMessage_en();
                }
                messageService.sendOAGame(gameScoreDaily.getMsisdn(), msg);
                log.info("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "SendOA");
                log.info("payForTopGamer|Msisdn|" + gameScoreDaily.getMsisdn() + "|Save Log");
                //
                object.add("user_info", new Gson().toJsonTree(gameScoreDaily));
                object.addProperty("rank", rank);
                object.addProperty("reward_type", gameRewardConfig.getType());
                object.addProperty("reward_value", gameRewardConfig.getValue());
                jsonArray.add(object);
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.add("data", jsonArray);
        } catch (Exception e) {
            log.error("payForTopGamer|Start|" + startDate + "|End|" + endDate + "|Exception|" + e.getMessage(), e);
        }
        return jsonObject.toString();
    }

    public void sendOA(String msisdn, String content) {
        messageService.sendOAGame(msisdn, content);
    }

    public boolean rePay(String msisdn, String content, String type, String value) {
        try {
            if (type.equalsIgnoreCase("DATA")) {
                return merchantService.payTopupData(1, msisdn, value);
            } else if (type.equalsIgnoreCase("MONEY")) {
                return merchantService.payTopup(MerchantService.ACTION_TYPE_MONEY, msisdn, value);
            }
        } catch (Exception e) {
            log.error("rePay|Msisdn|" + msisdn + "|Type|" + type + "|Value|" + value + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }
}
