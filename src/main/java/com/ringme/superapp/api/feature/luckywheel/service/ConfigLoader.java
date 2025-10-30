package com.ringme.superapp.api.feature.luckywheel.service;

import com.ringme.superapp.api.dao.mysql.entity.LwCampaign;
import com.ringme.superapp.api.feature.luckywheel.Constant;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.SecretCell;
import com.ringme.superapp.api.feature.luckywheel.dao.model.FailoverCell;
import com.ringme.superapp.api.feature.luckywheel.dao.model.WheelCell;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.net.InetAddress;
import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static com.ringme.superapp.api.utils.ReengUtils.getFormatYyyyMMddHHmmss;

@Service
public class ConfigLoader {
    private static final Logger logger = LogManager.getLogger(ConfigLoader.class);
    private static final String LOG_PREFIX = "[ConfigLoader]";

    private String server;
    private Date gameStartAt;
    private Date gameEndAt;
    private Long currentCampaign;

    private Date lottFromDate;
    private Date lottToDate;

    private String runningText;
    private int lottPointIncr;
    private int lottRewardMission;
    private int bigRewardMission;
    private int lottRewardRevenue;

    public int getLottRewardRevenue() {
        return lottRewardRevenue;
    }

    public int getLottRewardMission() {
        return lottRewardMission;
    }

    public int getBigRewardMission() {
        return bigRewardMission;
    }

    public int getFreeTurnDaily() {
        return freeTurnDaily;
    }

    public Long getCurrentCampaign() {
        return currentCampaign;
    }

    private int freeTurnDaily;
    private List<WheelCell> listReward;
    private List<SecretCell> listSecret;
    private List<FailoverCell> listFailover;
    private WheelCell goodLuckyReward = null;
    private String circle;
    private String background;
    private String rule;

    public String getRule() {
        return rule;
    }

    @Autowired
    private LuckyWheelDao luckyWheelDao;

    @PostConstruct
    public void init() throws ParseException {
        loadConfig();
    }

    public void reloadConfig() throws ParseException {
        loadConfig();
    }

    private void loadConfig() throws ParseException {
        server = getHostName();

        Map<String, Object> mapConfig = luckyWheelDao.getConfig();

        LwCampaign lwCampaign = luckyWheelDao.getCurrentCampaign()
                .orElseThrow(() -> new NoSuchElementException("Campaign is required"));
        currentCampaign = lwCampaign.getId();

//        Date gameStartAt_ = getDateConfig(mapConfig, "game_start_at");
//        Date gameEndAt_ = getDateConfig(mapConfig, "game_end_at");
        Date gameStartAt_ = lwCampaign.getStartDate();
        Date gameEndAt_ = lwCampaign.getEndDate();

//        Date lottFromDate_ = getDateConfig(mapConfig, "lott_from_date");
//        Date lottToDate_ = getDateConfig(mapConfig, "lott_to_date");
        Date lottFromDate_ = lwCampaign.getLottFromDate();
        Date lottToDate_ = lwCampaign.getLottToDate();

        String runningText_ = getStringConfig(mapConfig, "running_text");
//        int lottPointIncr_ = getIntConfig(mapConfig, "lott_point_incr");
        int lottPointIncr_ = lwCampaign.getLottPointIncr();
//        int lottRewardMission_ = getIntConfig(mapConfig, "lott_reward_mission");
//        int bigRewardMission_ = getIntConfig(mapConfig, "big_reward_mission");
//        int lott_reward_revenue = getIntConfig(mapConfig, "lott_reward_revenue");
        int lottRewardMission_ = lwCampaign.getLottRewardMission();
        int bigRewardMission_ = lwCampaign.getBigRewardMission();
        int lott_reward_revenue = lwCampaign.getLottRewardRevenue();
//        int freeTurnDaily_ = getIntConfig(mapConfig, "free_turn_daily");
        int freeTurnDaily_ = lwCampaign.getFreeTurnDaily();
        String circle_ = getStringConfig(mapConfig, "circle");
        String background_ = getStringConfig(mapConfig, "background");
        String rule_ = getStringConfig(mapConfig, "rule");

        List<WheelCell> listReward_ = luckyWheelDao.getRewardPercent(currentCampaign);
        List<SecretCell> listSecret_ = luckyWheelDao.getSecretPercent();
        List<FailoverCell> listFailover_ = luckyWheelDao.getFailoverPercent();
        WheelCell goodLuckyReward_ = null;
        for (WheelCell cell : listReward_) {
            if (Constant.TYPE_LUCKY.equals(cell.getRewardType())) {
                goodLuckyReward_ = cell;
            }
        }

        // get all config success
        gameStartAt = gameStartAt_;
        gameEndAt = gameEndAt_;
        lottFromDate = lottFromDate_;
        lottToDate = lottToDate_;
        runningText = runningText_;
        lottPointIncr = lottPointIncr_;
        lottRewardMission = lottRewardMission_;
        bigRewardMission = bigRewardMission_;
        lottRewardRevenue = lott_reward_revenue;
        freeTurnDaily = freeTurnDaily_;
        circle = circle_;
        background = background_;
        rule = rule_;
        //
        listReward = listReward_;
        listSecret = listSecret_;
        listFailover = listFailover_;
        goodLuckyReward = goodLuckyReward_;

        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|Campaign|{}", currentCampaign);
        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|SERVER|{}", server);
        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|GAME_START|START={} => {}",
                getFormatYyyyMMddHHmmss.get().format(gameStartAt), getFormatYyyyMMddHHmmss.get().format(gameEndAt));
        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|LOTT_DATE|From={} => {}",
                getFormatYyyyMMddHHmmss.get().format(lottFromDate), getFormatYyyyMMddHHmmss.get().format(lottToDate));
        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|RUNNING_TEXT|{} ", runningText);
        logger.info("|LUCKY_WHEEL_LOAD_CONFIG|LOTT_POINT_INCR|{} ", lottPointIncr);
        for (WheelCell cell : listReward) {
            String s = String.format("|LUCKY_WHEEL_LOAD_CONFIG|REWARD|%1$20s|%2$6s| %3$s", cell.getRewardKey(), cell.getPercent(), cell.getRewardPerDay());
            logger.info(s);
        }
    }

    private Date getDateConfig(Map<String, Object> mapConfig, String configKey) throws ParseException {
        try {
            String start = (String) mapConfig.get(configKey);
            return ReengUtils.getFormatYyyyMMddHHmmss.get().parse(start);
        } catch (Exception e) {
            logger.error("LUCKY_WHEEL_LOAD_CONFIG|ERROR|load configKey=" + configKey);
            throw e;
        }
    }

    private String getStringConfig(Map<String, Object> mapConfig, String configKey) {
        try {
            if (mapConfig.get(configKey) == null) {
                throw new NullPointerException("Config value is null with ConfigKey=" + configKey);
            }
            return String.valueOf(mapConfig.get(configKey));
        } catch (Exception e) {
            logger.error("LUCKY_WHEEL_LOAD_CONFIG|ERROR|load configKey=" + configKey);
            throw e;
        }
    }

    private int getIntConfig(Map<String, Object> mapConfig, String configKey) {
        try {
            if (mapConfig.get(configKey) == null) {
                throw new NullPointerException("Config value is null with ConfigKey=" + configKey);
            }
            return Integer.valueOf(String.valueOf(mapConfig.get(configKey)));
        } catch (Exception e) {
            logger.error("LUCKY_WHEEL_LOAD_CONFIG|ERROR|load configKey=" + configKey);
            throw e;
        }
    }

    public String getServer() {
        return server;
    }

    public Date getGameStartAt() {
        return gameStartAt;
    }

    public Date getGameEndAt() {
        return gameEndAt;
    }

    public Date getLottFromDate() {
        return lottFromDate;
    }

    public Date getLottToDate() {
        return lottToDate;
    }

    public String getRunningText() {
        return runningText;
    }

    public int getLottPointIncr() {
        return lottPointIncr;
    }

    public List<FailoverCell> getListFailover() {
        return listFailover;
    }

    public List<SecretCell> getListSecret() {
        return listSecret;
    }

    public List<WheelCell> getListReward() {
        return listReward;
    }

    public WheelCell getGoodLuckyReward() {
        return goodLuckyReward;
    }


    private String getHostName() {
        InetAddress ip;
        String hostname;
        try {
            ip = InetAddress.getLocalHost();
            return String.valueOf(ip);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        return "unknown";
    }

    public String getCircle() {
        return circle;
    }

    public String getBackground() {
        return background;
    }
}
