package com.ringme.superapp.api.feature.luckywheel.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.MissionDetailDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.AddTurnForGame;
import com.ringme.superapp.api.feature.luckywheel.dao.model.LuckyWheelInfo;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Mission;
import com.ringme.superapp.api.feature.luckywheel.dao.model.MissionDetail;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.ResourceService;
import com.ringme.superapp.api.utils.ReengConstant;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.web.common.CacheMapKeyName;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.time.DateUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class TurnsManager {
    public static final String LW_KEY = "lw5:"; // key
    private static final Logger logger = LogManager.getLogger(TurnsManager.class);
    private static final String REDIS_MISSION_KEY = LW_KEY + "mission:"; // key
    private static final String REDIS_LWINFO_KEY = LW_KEY + "LuckyWTurn:"; // key
    private static final String TURN_HKEY = "turn"; // field
    private static final int TURN_FREE = 3;

    @Autowired
    private RedisService redisService;

    @Autowired
    private LuckyWheelDao luckyWheelDao;

    @Autowired
    private ResourceService resourceService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private LuckyWheelService luckyWheelService;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private ConfigLoader configLoader;
    @Autowired
    private MissionDetailDao missionDetailDao;
    @Autowired
    private MissionDetailService missionDetailService;

    public void resetCache(String msisdn) {
        try {
            String lwInfoKey = REDIS_MISSION_KEY + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
            redisService.getRedisUICluster().delete(lwInfoKey);
            lwInfoKey = makeTurnKey(msisdn);
            boolean isDelete = redisService.getRedisUICluster().delete(lwInfoKey);
            logger.info("isDelete: {} | key: {}", isDelete, lwInfoKey);
        } catch (Exception e) {
            logger.error("resetCache|Msisdn|" + msisdn + "|" + e.getMessage());
        }
    }

    public int getTurnRemain(String msisdn, LuckyWheelInfo info) {
        int turn = 0;
        try {
            String lwInfoKey = makeTurnKey(msisdn);
            boolean pined = Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(lwInfoKey));
            logger.info("getTurnRemain|Msisdn|" + msisdn + "|Key|" + lwInfoKey + "|Pined|" + pined);
            if (!pined) {
                // chua quay
                String date = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
                MissionDetail missionDetail = missionDetailDao.getMissionDetailInfo(msisdn, 1L, date);
                if (missionDetail == null) {
                    // chưa có nhiệm vụ -> tạo mới nhiệm vụ
                    Mission mission = new Mission();
                    mission.setId(1L);
                    mission.setTimeToAchieve(0);
                    missionDetailService.createMissionDetail(mission, msisdn, "missionCode");
                    missionDetail = missionDetailDao.getMissionDetailInfo(msisdn, 1L, date);
                    missionDetail.setStatus(0);
                    logger.info("getTurnRemain|Msisdn|" + msisdn + "|Create Mission|" + new Gson().toJsonTree(mission) + "|Mission Detail|" + new Gson().toJsonTree(missionDetail));
                }
                if (missionDetail.getStatus() == 0) {
                    if (info == null) {
                        info = new LuckyWheelInfo();
                        info.setTurnFree(configLoader.getFreeTurnDaily());
                        info.setTurnExtra(0);
                        info.setDayOfTurn(new Date());
                        info.setTurnPaid(0);
                        info.setQuotaTask(1);
                        info.setMsisdn(msisdn);
                        luckyWheelDao.insertLuckyWheelInfo(msisdn, info);
                        logger.info("getTurnRemain|Msisdn|" + msisdn + "|New player");
                    } else if (!DateUtils.isSameDay(info.getDayOfTurn(), new Date())) {
                        // Reset so luot lan dau tien trong ngay moi
                        info.setTurnFree(configLoader.getFreeTurnDaily());
                        info.setDayOfTurn(new Date());
                        info.setUnprocessedMission(null);
                        info.setUnprocessedMissionDate(null);
                        info.setQuotaTask(1);
                        luckyWheelDao.updateLuckyWheelInfo(msisdn, info);
                        logger.info("getTurnRemain|Msisdn|" + msisdn + "|Old player");
                    }
                    // update hoàn thành nhiệm vụ login
                    missionDetailDao.updateMissionDetailInfoV2(msisdn, 1L, CacheMapKeyName.STATUS_RECEIVED);
                } else
                    logger.info("getTurnRemain|Msisdn|" + msisdn + "|Received free turn");
                turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
                loadTurnToRedis(info, lwInfoKey, turn);
                loadTurnFreeToRedis(info, info.getTurnFree());
            } else {
                String t_ = redisService.getRedisUICluster().opsForValue().get(lwInfoKey).toString();
                if (StringUtils.isNotEmpty(t_)) {
                    turn = Integer.parseInt(t_);
                } else {
                    turn = 0;
                }
                logger.info("getTurnRemain|Msisdn|" + msisdn + "|FromRedis|" + turn);
            }
        } catch (Exception e) {
            logger.error("getTurnRemain|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return turn;
    }

    private void loadTurnFreeToRedis(LuckyWheelInfo info, int turn) {
        String lwTurnFreeKey = "lw:turnFree:" + info.getMsisdn() + ReengUtils.yyyyMMdd1.get().format(new Date());
        redisService.getRedisUICluster().opsForValue().set(lwTurnFreeKey, turn);
    }

    public void clearCacheMission(String msisdn) {
        String lwInfoKey = REDIS_MISSION_KEY + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
        redisService.getRedisUICluster().delete(lwInfoKey);
    }

    public String getMission(String msisdn) {
        String lwInfoKey = REDIS_MISSION_KEY + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
        String mission = (String) redisService.getRedisUICluster().opsForValue().get(lwInfoKey);
        if (StringUtils.isEmpty(mission)) {
            mission = "-";
            LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
            if (info != null && info.getUnprocessedMissionDate() != null
                    && DateUtils.isSameDay(info.getUnprocessedMissionDate(), new Date())) {
                mission = info.getUnprocessedMission();
            }
            redisService.getRedisUICluster().opsForValue().set(lwInfoKey, mission);
            redisService.getRedisUICluster().expire(lwInfoKey, 2, TimeUnit.SECONDS);
        }
        return mission;
    }

    public int decrementTurnV2(String msisdn) {
        try {
            String lwInfoKey = makeTurnKey(msisdn);
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(lwInfoKey);
            if (StringUtils.isNotEmpty(redisResult)) {
                int turn = Integer.parseInt(redisResult);
                if (turn > 0) {
                    turn = turn - 1;
                    redisService.getRedisUICluster().opsForValue().set(lwInfoKey, turn);
                } else {
                    logger.error("decrementTurnV2|Msisdn|" + msisdn + "|Turn remain on redis < 0: " + turn);
                    redisService.getRedisUICluster().opsForValue().set(lwInfoKey, "0");
                    throw new RecordExistException(resourceService.getMessage(ReengConstant.LUCKYWHEEL_SPIN_EXCEEDED));
                }
            } else {
                logger.error("decrementTurnV2|Msisdn|" + msisdn + "|Turn remain on redis NULL");
                redisService.getRedisUICluster().opsForHash().put(lwInfoKey, TURN_HKEY, "0");
                throw new RecordExistException(resourceService.getMessage(ReengConstant.LUCKYWHEEL_SPIN_EXCEEDED));
            }
            LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
            if (info == null) {
                throw new RecordExistException("Invalid Request");
            }
            if (info.getTurnFree() > 0) {
                info.setTurnFree(info.getTurnFree() - 1);
            } else if (info.getTurnExtra() > 0) {
                info.setTurnExtra(info.getTurnExtra() - 1);
            } else if (info.getTurnPaid() > 0) {
                info.setTurnPaid(info.getTurnPaid() - 1);
            } else {
                logger.error("decrementTurnV2|Msisdn|" + msisdn + "|Turn remain on DB < 0: " + new Gson().toJson(info));
                redisService.getRedisUICluster().opsForValue().set(lwInfoKey, "0");
                throw new RecordExistException(resourceService.getMessage(ReengConstant.LUCKYWHEEL_SPIN_EXCEEDED));
            }

            luckyWheelDao.updateTurnInfo(msisdn, info.getTurnFree(), info.getTurnExtra(), info.getTurnPaid());

            int turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
            loadTurnToRedis(info, lwInfoKey, turn);
            return turn;
        } catch (Exception e) {
            logger.error("decrementTurnV2|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int decrementTurn(String msisdn, LuckyWheelInfo info) throws RecordExistException {
        String lwInfoKey = makeTurnKey(msisdn);
        Long remain = redisService.getRedisUICluster().opsForValue().increment(lwInfoKey, -1);
        if (remain < 0) { // asynchronous
            logger.error("Turn remain on redis < 0: " + remain);
            redisService.getRedisUICluster().opsForValue().set(lwInfoKey, "0");
            throw new RecordExistException(resourceService.getMessage(ReengConstant.LUCKYWHEEL_SPIN_EXCEEDED));
        }
        String lwTurnFreeKey = "lw:turnFree:" + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
        if (Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(lwTurnFreeKey))) {
            long turnFreeRemain = redisService.getRedisUICluster().opsForValue().increment(lwTurnFreeKey, -1);
            if (turnFreeRemain < 0) {
                logger.info("decrementTurn|Msisdn|" + msisdn + "|Run out turn free");
                redisService.getRedisUICluster().delete(lwTurnFreeKey);
            }
        }
        if (info == null) {
            throw new RecordExistException("Invalid Request");
        }
        // decrease turn paid -> turn free -> turn extra
        if (info.getTurnPaid() > 0) {
            info.setTurnPaid(info.getTurnPaid() - 1);
        } else if (info.getTurnExtra() > 0) {
            info.setTurnExtra(info.getTurnExtra() - 1);
        } else if (info.getTurnFree() > 0) {
            info.setTurnFree(info.getTurnFree() - 1);
        } else {
            logger.error("Turn remain on DB < 0: " + new Gson().toJson(info));
            redisService.getRedisUICluster().opsForValue().set(lwInfoKey, "0");
            throw new RecordExistException(resourceService.getMessage(ReengConstant.LUCKYWHEEL_SPIN_EXCEEDED));
        }

        luckyWheelDao.updateTurnInfo(msisdn, info.getTurnFree(), info.getTurnExtra(), info.getTurnPaid());

        int turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
        loadTurnToRedis(info, lwInfoKey, turn);
        return turn;
    }

    public int incrementTurnExtra(String msisdn, int turns) throws RecordExistException {
        luckyWheelDao.incrementTurnExtra(msisdn, turns);
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        if (info == null) {
            throw new RecordExistException("Invalid Request");
        }
        String lwInfoKey = makeTurnKey(msisdn);

        int turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
        loadTurnToRedis(info, lwInfoKey, turn);
        return turn;
    }

    public int incrementTurnFree(String msisdn, int turns) throws RecordExistException {
        luckyWheelDao.incrementTurnFree(msisdn, turns);
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        if (info == null) {
            throw new RecordExistException("Invalid Request");
        }
        String lwInfoKey = makeTurnKey(msisdn);

        int turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
        loadTurnToRedis(info, lwInfoKey, turn);
        return turn;
    }

    public int incrementTurnPaid(String msisdn, int turns) throws RecordExistException {
        luckyWheelDao.incrementTurnPaid(msisdn, turns);
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        if (info == null) {
            throw new RecordExistException("Invalid Request");
        }
        String lwInfoKey = makeTurnKey(msisdn);

        int turn = info.getTurnFree() + info.getTurnExtra() + info.getTurnPaid();
        loadTurnToRedis(info, lwInfoKey, turn);
        return turn;
    }

    private void loadTurnToRedis(LuckyWheelInfo info, String lwInfoKey, int turn) {
        try {
            redisService.getRedisUICluster().opsForValue().set(lwInfoKey, turn);
            redisService.getRedisUICluster().expire(lwInfoKey, 1, TimeUnit.DAYS);
            logger.info("loadTurnToRedis|Msisdn|" + info.getMsisdn() + "|Turn|" + turn);
        } catch (Exception e) {
            logger.error("loadTurnToRedis|Msisdn|" + info.getMsisdn() + "|Turn|" + turn + "|Exception|" + e.getMessage(), e);
        }
    }

    public String makeTurnKey(String msisdn) {
        // lw5:LuckyWTurn:msisdn:20240824
        return REDIS_LWINFO_KEY + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
    }

    public void addTurnForPlayGame(String msisdn, int gameId) {
        try {
            if (configLoader.getGameStartAt() == null || new Date().before(configLoader.getGameStartAt())
                    || configLoader.getGameEndAt() == null || new Date().after(configLoader.getGameEndAt())) {
                logger.info("addTurnForPlayGame|Msisdn|" + msisdn + "|Not in event");
                return;
            }
            String userGameIdKey = "lw5:userGameId:" + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
            String userGameId = (String) redisService.getRedisUICluster().opsForValue().get(userGameIdKey);
            logger.info("addTurnForPlayGame|Msisdn|" + msisdn + "|Data Redis|UserGameId|" + userGameId);

            if (StringUtils.isEmpty(userGameId)) {
                redisService.getRedisUICluster().opsForValue().set(userGameIdKey, String.valueOf(gameId));
                logger.info("addTurnForPlayGame|First|msisdn|" + msisdn + "|usergameId|" + gameId);
            } else {
                String[] ids = userGameId.split("\\,");
                logger.info("addTurnForPlayGame|msisdn|" + msisdn + "|ids|" + new Gson().toJson(ids) + "|gameId|" + gameId);
                if (ids.length == 1) {
                    if (gameId != Integer.parseInt(ids[0].replaceAll("null", ""))) {
                        if (appConfig.getCHECK_ADD_TURN.contains(msisdn)) {
                            // add turn
                            incrementTurnExtra(msisdn, 2);
                            // send OA
                            luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_GAME, "2");
                            //save Log
                            AddTurnForGame addTurnForGame = new AddTurnForGame();
                            addTurnForGame.setTurn(2);
                            userGameId = userGameId + "," + gameId;
                            addTurnForGame.setGame_id(userGameId);
                            addTurnForGame.setMsisdn(msisdn);
                            saveAddTurnForGameLog(addTurnForGame);
                        }
                        redisService.getRedisUICluster().opsForValue().set(userGameIdKey, userGameId, 1, TimeUnit.DAYS);
                        logger.info("addTurnForPlayGame|Add 2 Turn|Msisdn|" + msisdn);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("addTurnForPlayGame|Exception|msisdn|" + msisdn + "|gameid|" + gameId + "|" + e.getMessage(), e);
        }
    }

    private int saveAddTurnForGameLog(AddTurnForGame addTurnForGame) {
        int result = -1;
        try {
            result = luckyWheelDao.insertAddTurnLog(addTurnForGame);
            logger.info("saveAddTurnForGameLog|Msisdn|" + addTurnForGame.getMsisdn() + "|game_id|" + addTurnForGame.getGame_id() + "|Turn|" + addTurnForGame.getTurn());
        } catch (Exception e) {
            logger.error("gaveAddTurnForGameLog|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public void reloadTurnPaid() {
        try {
            String prefix = "lw5:LuckyWTurn:*";
            Set<String> strings = redisService.getRedisUICluster().keys(prefix);
            if (strings != null) {
                redisService.getRedisUICluster().delete(strings);
                logger.info("reloadTurnPaid|Clear Cache|" + strings.size());
            }
            luckyWheelDao.reloadTurnPaid();
        } catch (Exception e) {
            logger.error("reloadTurnPaid|Exception|" + e.getMessage(), e);
        }
    }
}
