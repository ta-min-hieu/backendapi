package com.ringme.superapp.api.feature.luckywheel.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dto.request.SuperappLumicashPayReward;
import com.ringme.superapp.api.dto.response.LumicashPayReward;
import com.ringme.superapp.api.dto.response.Response;
import com.ringme.superapp.api.exception.GamePausedException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.feature.luckywheel.Constant;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.SecretCell;
import com.ringme.superapp.api.feature.luckywheel.dao.model.LuckyWheelInfo;
import com.ringme.superapp.api.feature.luckywheel.dao.model.WheelCell;
import com.ringme.superapp.api.feature.luckywheel.task.PushMessageTask;
import com.ringme.superapp.api.service.ApiService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.merchant.MerchantService;
import com.ringme.superapp.api.task.LuckyWheelScheduledTask;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.SecurityUtil;
import org.apache.commons.codec.binary.Hex;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

import static com.ringme.superapp.api.utils.ReengUtils.*;

@Service
public class RewardManager {
    public static final String LOTTPOINT_KEY = TurnsManager.LW_KEY + "LuckyWheel.lottpoint";
    public static final String REWARD_COUNT = TurnsManager.LW_KEY + "reward:%s:%s"; // reward:date:rewardId
    public static final String REWARD_COUNT_V2 = TurnsManager.LW_KEY + "reward:%s:%s:%s"; // reward:date::hour:rewardId
    private static final Logger logger = LogManager.getLogger(RewardManager.class);
    private static final String LOG_PREFIX = "[RewardManager]";
    @Autowired
    MerchantService merchantService;

    @Autowired
    private RedisService redisService;
    @Autowired
    private TurnsManager turnsManager;
    @Autowired
    private LuckyWheelDao luckyWheelDao;
    @Autowired
    private MessageService messageService;
    @Autowired
    private ConfigLoader conf;
    @Autowired
    private LuckyWheelService luckyWheelService;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private Configuration4Burundi configuration4Burundi;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private ApiService apiService;
    @Autowired
    private AppConfig appConfig;

    @PostConstruct
    public void init() {
    }

    public RestTemplate restTemplateWithTimeout() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(30_000);  // 30 giây cho kết nối
        factory.setReadTimeout(30_000);     // 30 giây cho phản hồi

        return new RestTemplate(factory);
    }

    public WheelCell spinAndGetReward(String msisdn, String lang, LuckyWheelInfo info) throws RecordExistException {
        long start = System.currentTimeMillis();
        if (conf.getGoodLuckyReward() == null) {
            throw new GamePausedException("GoodLuck Reward is not defined!");
        }
        if (conf.getGameStartAt() == null || new Date().before(conf.getGameStartAt())
                || conf.getGameEndAt() == null || new Date().after(conf.getGameEndAt())) {
//            throw new RecordExistException(errorUtils.getErrorDesc("lucky.spin.201", lang));
            return conf.getGoodLuckyReward();
        }
        if (info == null) {
            logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Info Null");
            return conf.getGoodLuckyReward();
        }
        Date date = new Date(start);
        int hour = date.getHours();
        int minute = date.getMinutes();
        if ((hour == 0 && minute <= 10) || (hour == 23 && minute >= 50)) {
            // reload config time
            return conf.getGoodLuckyReward();
        }
        String logPFix = LOG_PREFIX + "|msisdn=" + msisdn;
        int turn_level = isFreeTurn(info);
        WheelCell wcell = spinCalculate(msisdn, conf.getListReward(), conf.getGoodLuckyReward(), turn_level);
        if (wcell.getNote().equals("big_reward")) {
            if (isFreeTurn(info) == 1) {
                logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Reward|" + wcell.getRewardName() + "|Not allowed");
                return conf.getGoodLuckyReward();
            } else {
                if (getLottPoint() < conf.getBigRewardMission()) {
                    logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Reward|" + wcell.getRewardName() + "|Not yet open");
                    return conf.getGoodLuckyReward();
                }
            }
        }
        if (wcell.getNote().equals("lott")) {
            String logSub = LOG_PREFIX + "|LUCKY_WHEEL_LOTT_WIN|msisdn=" + msisdn;
            // check date lott
            if (new Date().before(conf.getLottFromDate()) || new Date().after(conf.getLottToDate())) {
                logger.info("{}|LUCKY_WHEEL_LOTT_WIN|FAIL|From={} => {}",
                        logSub, getFormatYyyyMMddHHmmss.get().format(conf.getLottFromDate()),
                        getFormatYyyyMMddHHmmss.get().format(conf.getLottToDate()));
                return conf.getGoodLuckyReward();
            }
            // check lott point
            if (getLottPoint() < conf.getLottRewardMission()) {
                logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Reward|" + wcell.getRewardName() + "|Not yet open");
                return conf.getGoodLuckyReward();
            }
            // check free turn
            if (isFreeTurn(info) < 3) {
                logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Reward|" + wcell.getRewardName() + "|Not allowed");
                return conf.getGoodLuckyReward();
            }
            // check revenue
            if (conf.getLottRewardRevenue() > luckyWheelDao.getTotalRevenue()) {
                logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Reward|" + wcell.getRewardName() + "|Not enough revenue");
                return wcell;
            }
            // check reward remain
            if (checkLottRemain(wcell)) {
                logger.info(logPFix + "|LOTT REWARD");
                return wcell;
            }
            wcell.setPopupDesc(errorUtils.getErrorDesc("lucky.spin.lott." + wcell.getRewardKey(), lang));
        }
        if (!checkRewardRemain(wcell, msisdn) && !Constant.TYPE_LUCKY.equals(wcell.getRewardType())) {
            logger.info(logPFix + "|Reward|" + wcell.getRewardName() + "|Run out");
            return conf.getGoodLuckyReward();
        }
        long proc = System.currentTimeMillis() - start;
        logger.info(logPFix + "|END|ExecuteTime|" + proc);
        logger.info("Lang|" + lang + "|Desc|" + wcell.getPopupDesc());
        logger.info("Lang|" + lang + "|Desc|" + wcell.getPopupDesc());
        return wcell;
    }

    private int isFreeTurn(LuckyWheelInfo info) {
        if (info.getTurnPaid() > 0) {
            return 3;
        } else if (info.getTurnExtra() > 0) {
            return 2;
        } else {
            return 1;
        }
    }

    private boolean checkLottRemain(WheelCell wheelCell) {
        int remain = luckyWheelDao.checkRewardRemain(wheelCell.getRewardKey());
        if (remain == 1) {
            return true;
        }
        return false;
    }

    private boolean isFreeTurn(String msisdn) {
        try {
            String lwTurnFreeKey = "lw:turnFree:" + msisdn + ReengUtils.yyyyMMdd1.get().format(new Date());
            if (Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(lwTurnFreeKey))) {
                return true;
            } else {
                return false;
            }
        } catch (Exception e) {
            logger.error("isFreeTurn|Msisdn|" + e.getMessage(), e);
        }
        return true;
    }

    public String makeShareLink(String msisdn) {
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        String link = "http://kakoak.tls.tl/lw/%s?t=" + ss.get().format(new Date());
        String secUrlS = String.valueOf(info.getId());
        link = String.format(link, secUrlS);
        return link;
    }

    private WheelCell spinCalculate(String msisdn, List<WheelCell> wheelCellList, WheelCell wcDefault, int turn_level) {
        String logPFix = LOG_PREFIX + "|CALCU|msisdn=" + msisdn;
        try {

            // calculate
            float random = nextInt();
            logger.info(logPFix + "|random=" + random);
            float percent = 0;
            if (turn_level == 3) {
                // for turn paid
                for (WheelCell cell : wheelCellList) {
                    percent += cell.getPercent_special();
                    if (random < percent) {
                        logger.info("{}|RewardKey={}, ID={}, Type={} ", logPFix, cell.getRewardKey(), cell.getId(), cell.getRewardType());
                        return cell;
                    }
                }
            } else {
                // for turn free and turn extra
                for (WheelCell cell : wheelCellList) {
                    percent += cell.getPercent();
                    if (random < percent) {
                        logger.info("{}|RewardKey={}, ID={}, Type={} ", logPFix, cell.getRewardKey(), cell.getId(), cell.getRewardType());
                        return cell;
                    }
                }
            }
            return wcDefault;
        } catch (Exception e) {
            logger.error(logPFix + "|ERROR " + e.getMessage(), e);
            return wcDefault;
        }
    }

    private boolean checkRewardRemain(WheelCell wheelspin, String msisdn) {
        int rewardId = wheelspin.getId();
        String date = yyyyMMdd1.get().format(new Date());
//        int hours = new Date().getHours();
        String hour = "ALL";
//        if (hours >= 0 && hours < 8) {
//            hour = "S";
//        } else if (hours >= 8 && hours < 16) {
//            hour = "C";
//        } else {
//            hour = "T";
//        }
        // lw5:reward:yyyyMMdd:ALL:1
        String key = String.format(REWARD_COUNT_V2, date, hour, rewardId);
        boolean has = Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(key));

        if (!has) {
            // set value = 0
            redisService.getRedisUICluster().opsForValue().set(key, 0);
            redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
        }
        long incr = redisService.getRedisUICluster().opsForValue().increment(key, 1l);
        logger.info("{}|INCR_REWARD_COUNT|{}|id={}|{}|count={}/{} ", LOG_PREFIX, msisdn, rewardId, wheelspin.getRewardKey(), incr, wheelspin.getRewardPerDay());
        return (wheelspin.getRewardPerDay() == -1 || incr <= wheelspin.getRewardPerDay()) &&
                luckyWheelDao.checkRewardRemain(wheelspin.getRewardKey()) > 0;
    }

    private SecretCell spinForSecret(String msisdn, List<SecretCell> secretCellList) {
        String logPFix = LOG_PREFIX + "|CALCU|msisdn=" + msisdn;
        try {
            float random = nextInt();
            logger.info(logPFix + "|random=" + random);

            float percent = 0;
            for (SecretCell cell : secretCellList) {
                percent += cell.getPercent();
                if (random < percent) {
                    logger.info("{}|SecretSpin={}, {}", logPFix, cell.getRewardKey(), cell.getRewardKey());
                    return cell;
                }
            }
            return null;
        } catch (Exception e) {
            logger.error(logPFix + "|ERROR " + e.getMessage(), e);
            return null;
        }
    }

    public int getLottPoint() {
//        // key lw5:LuckyWheel.lottpoint
//        Object val = redisService.getRedisUICluster().opsForValue().get(LOTTPOINT_KEY);
//        int lottPoint = Integer.parseInt(ObjectUtils.toString(val, "0"));
////        return (int) (lottPoint / 100.0f);
//        return lottPoint;

        int currentLottPoint = luckyWheelDao.getCurrentLottPoint();
        logger.info("{}|currentLottPoint={}", LOG_PREFIX, currentLottPoint);
        return currentLottPoint;
    }

    public void incrementLottPoint() {
//        redisService.getRedisUICluster().opsForValue().increment(LOTTPOINT_KEY, conf.getLottPointIncr());

        luckyWheelDao.incrementLottPoint();
    }

    public void setLottPoint(String msisdn, int point) {
        logger.info("{}|SET_LOTT|msisdn={}, {}", LOG_PREFIX, msisdn, point);
        redisService.getRedisUICluster().opsForValue().set(LOTTPOINT_KEY, String.valueOf(point));
    }

    private float nextInt() {
        Random random = new Random();
        int nguyen = random.nextInt(1000) % 100;
        int thapPhan = random.nextInt(10000);
        return (float) nguyen + (float) thapPhan / 10000;
    }

    private String fmt(float d) {
        if (d == (long) d)
            return String.format("%d", (long) d);
        else
            return String.format("%s", d);
    }

    private SecretCell secretBox(String msisdn) {
        SecretCell result = SecretCell.builder().build();

//        Random random = new Random();
//        int reward = random.nextInt(4);
        int reward = 2;
        switch (reward) {
            case 0: // 10 BM
                boolean ret = merchantService.payTopupData(1, msisdn, "10");
                if (!ret) {
                    return null;
                }
                result.setPopupIcon("8-secret_1.png");
                result.setRewardValue(10);
                result.setRewardName("10MB");
                result.setPopupCloseLabel("Agree");
                result.setRewardType(LuckyWheelService.TYPE_DATA);
                result.setPopupTitle("10MB");
                result.setPopupDesc("You won 10MB for Promotion balance");
                //


                logger.info("secretBox|Msisdn|" + msisdn + "|Reward|10MB");
                break;
            case 1: // 20MB
                boolean ret_1 = merchantService.payTopupData(1, msisdn, "20");
                if (!ret_1) {
                    return null;
                }
                result.setPopupIcon("8-secret_1.png");
                result.setRewardValue(20);
                result.setRewardName("20MB");
                result.setPopupCloseLabel("Agree");
                result.setRewardType(LuckyWheelService.TYPE_DATA);
                result.setPopupTitle("20MB");
                result.setPopupDesc("You won 20MB for Promotion balance");
                //

                logger.info("secretBox|Msisdn|" + msisdn + "|Reward|20MB");
                break;
            case 2: // $0.2
                boolean ret_2 = merchantService.payTopup(MerchantService.ACTION_TYPE_MONEY, msisdn, fmt(0.2f));
                if (!ret_2) {
                    return null;
                }
                result.setPopupIcon("8-secret_1.png");
                result.setRewardValue(0.2f);
                result.setRewardName("$0.2");
                result.setPopupCloseLabel("Agree");
                result.setRewardType(LuckyWheelService.TYPE_MONEY);
                result.setPopupTitle("$0.2");
                result.setPopupDesc("You won $0.2 for Promotion balance");
                //

                logger.info("secretBox|Msisdn|" + msisdn + "|Reward|$0.2");
                break;
            case 3: // $ 0.5
                boolean ret_3 = merchantService.payTopup(MerchantService.ACTION_TYPE_MONEY, msisdn, fmt(0.5f));
                if (!ret_3) {
                    return null;
                }
                result.setPopupIcon("8-secret_1.png");
                result.setRewardValue(0.5f);
                result.setRewardName("$0.5");
                result.setPopupCloseLabel("Agree");
                result.setRewardType(LuckyWheelService.TYPE_MONEY);
                result.setPopupTitle("$0.5");
                result.setPopupDesc("You won $0.5 for Promotion balance");
                //
                logger.info("secretBox|Msisdn|" + msisdn + "|Reward|$0.5");
                break;
            default:
                break;
        }
        return result;
    }

    private void senOAReward(String msisdn, float amount, String type) {
        if (type.equalsIgnoreCase("Money")) {
            String msg = "Ita simu ona saldo promosaun %s husi Game Lucky Spin iha aplikasaun Kakoak, validade loron 1. Atu haree bolu *122#. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
            msg = String.format(msg, "$" + fmt(amount));
            Callable<Boolean> r_3 = new PushMessageTask(msisdn, msg, messageService);
            LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r_3, 15, TimeUnit.SECONDS);
            //
//            String u_3 = formatPhonenumber(msisdn);
//            u_3 = u_3.substring(4);
//            u_3 = StringUtils.leftPad(u_3, 9, "x");
//            String msgToBoard_3 = u_3 + " receice $" + fmt(amount);
//            messageService.sendPlainTextToBoard(msgToBoard_3);
        } else if (type.equalsIgnoreCase("Data")) {
            String msg = "Ita simu ona dadus internet %s MB husi Game Lucky Spin iha aplikasaun Kakoak, validade loron 1. Atu haree bolu *122#. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
            msg = String.format(msg, fmt(amount));
            Callable<Boolean> r = new PushMessageTask(msisdn, msg, messageService);
            LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 15, TimeUnit.SECONDS);
            //
//            String u = formatPhonenumber(msisdn);
//            u = u.substring(4);
//            u = StringUtils.leftPad(u, 9, "x");
//            String msgToBoard = u + " receice " + fmt(amount) + " MB";
//            messageService.sendPlainTextToBoard(msgToBoard);
        }
    }

    private String getMsisdnLott() {
        try {
            String key = "lw5:MsisdnLott";
            String msisdn = (String) redisService.getRedisUICluster().opsForValue().get(key);
            return msisdn;
        } catch (Exception e) {
            logger.error("getMsisdnLott|Exception|" + e.getMessage(), e);
        }
        return "";
    }

    public Map<String, JsonObject> testSpin(int turn) {
        Map<String, JsonObject> result = new HashMap<>();
        Map<String, Integer> map = new HashMap<>();
        try {
            for (int i = 0; i < turn; i++) {
                WheelCell wcell = spinCalculateV2("msisdn", conf.getListReward(), conf.getGoodLuckyReward());
                if (map.containsKey(wcell.getRewardKey())) {
                    int count = map.get(wcell.getRewardKey()) + 1;
                    map.put(wcell.getRewardKey(), count);
                } else {
                    map.put(wcell.getRewardKey(), 1);
                }
            }
            for (String s : map.keySet()) {
                double rate = (double) 100 * map.get(s) / turn;
                String rate_ = String.format("%.4f", rate);
                JsonObject data = new JsonObject();
                data.addProperty("numberReward", map.get(s));
                data.addProperty("rate", rate_);
                result.put(s, data);
            }
        } catch (Exception e) {
            logger.error("testSpin|Turn|" + turn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    private WheelCell spinCalculateV2(String msisdn, List<WheelCell> wheelCellList, WheelCell wcDefault) {
        String logPFix = LOG_PREFIX + "|CALCU|msisdn=" + msisdn;
        try {

            // calculate
            float random = nextInt();
            float percent = 0;
            for (WheelCell cell : wheelCellList) {
                percent += cell.getPercent();
                if (random < percent) {
                    return cell;
                }
            }
            return wcDefault;
        } catch (Exception e) {
            logger.error(logPFix + "|ERROR " + e.getMessage(), e);
            return wcDefault;
        }
    }

    public WheelCell claim(WheelCell wcell, String msisdn) throws RecordExistException {
        String logPFix = "Claim|";
        if (Constant.TYPE_MONEY.equals(wcell.getRewardType())) {
            // Check limit
            boolean isStill = checkRewardRemain(wcell, msisdn);
            if (isStill) {
                // Call api
                float amount = wcell.getRewardValue();
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_MONEY, String.valueOf(amount));
            } else {
                logger.warn(logPFix + "|Over quota Money reward: " + wcell.getRewardKey());
                return conf.getGoodLuckyReward();
            }
        } else if (Constant.TYPE_DATA.equals(wcell.getRewardType())) {
            // Check limit
            boolean isStill = checkRewardRemain(wcell, msisdn);
            if (isStill) {
                // Call api
                float amount = wcell.getRewardValue();
                int amount_ = (int) amount;
                logger.info("spinAndGetReward|Msisdn|" + msisdn + "|Amount|" + amount_);
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_DATA, String.valueOf(amount_));
            } else {
                logger.warn(logPFix + "|Over quota Data reward: " + wcell.getRewardKey());
                return conf.getGoodLuckyReward();
            }
        } else if (Constant.TYPE_SMS.equals(wcell.getRewardType())) {
            boolean isStill = checkRewardRemain(wcell, msisdn);
            if (isStill) {
                float amount = wcell.getRewardValue();
                int amount_ = (int) amount;
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_SMS, String.valueOf(amount_));
            }
        } else if (Constant.TYPE_LOTO.equals(wcell.getRewardType())) {
            boolean isStill = checkRewardRemain(wcell, msisdn);
            if (isStill) {
                float amount = wcell.getRewardValue();
                int amount_ = (int) amount;
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_LOTO, String.valueOf(amount_));
            }
        } else if (Constant.TYPE_TURN.equals(wcell.getRewardType())) {
            boolean isStill = checkRewardRemain(wcell, msisdn);
            if (isStill) {
                float amount = wcell.getRewardValue();
                int amount_ = (int) amount;
                turnsManager.incrementTurnExtra(msisdn, amount_);
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_TURN, String.valueOf(amount_));
            }
        } else if (Constant.TYPE_LUCKY.equals(wcell.getRewardType())) {
            // Doing nothing
        } else if (Constant.TYPE_LOTT.equals(wcell.getRewardType())) {
            String logSub = LOG_PREFIX + "|LUCKY_WHEEL_LOTT_WIN|msisdn=" + msisdn;
            logger.info("{}|Start Process", logSub);
            if (new Date().before(conf.getLottFromDate()) || new Date().after(conf.getLottToDate())) {
                logger.info("{}|LUCKY_WHEEL_LOTT_WIN|FAIL|From={} => {}",
                        logSub, getFormatYyyyMMddHHmmss.get().format(conf.getLottFromDate()),
                        getFormatYyyyMMddHHmmss.get().format(conf.getLottToDate()));
                return conf.getGoodLuckyReward();
            }

            //
            String date = "freeze_date";
            String syncKey = "luckyWheelLott:sync:freeze_date";
            Long sync = redisService.getRedisUICluster().opsForValue().increment(syncKey, 1);
            if (sync == 1) {
                redisService.getRedisUICluster().expire(syncKey, 15, TimeUnit.DAYS);

                int point = getLottPoint();
                int cast = (int) wcell.getRewardValue();
//                logger.info("[DEBUG] point|" + point + "|cast|" + cast);
                if (point < cast) {
                    logger.info("{}|lottPoint={} < {} ", logSub, point, cast);
                    redisService.getRedisUICluster().delete(syncKey);
                    return conf.getGoodLuckyReward();
                }

                // check quota
                int rewardRemain = luckyWheelDao.checkRewardRemain(wcell.getRewardKey());
                if (rewardRemain <= 0) {
                    logger.info("{}|Over reward quota ", logSub);
                    return conf.getGoodLuckyReward();
                } else {
                    luckyWheelDao.currentRewardNumber(wcell.getRewardKey(), 1);
                }

                int remain = point - cast;
                setLottPoint(msisdn, remain);
                logger.info(logSub + "|cast=" + cast + "|remainPoint=" + remain);
                // SENDOA
                luckyWheelService.sendOALuckyWheel(msisdn, LuckyWheelService.TYPE_JACKPOT, "100");
            } else {
                logger.info(logSub + "|======xxxxxxxxx=Dang xy ly no hu");
                return conf.getGoodLuckyReward();
            }
        }
        return wcell;
    }

    public WheelCell getReward(String rewardKey) {
        List<WheelCell> list = conf.getListReward();
        for (WheelCell w : list) {
            if (rewardKey.equals(w.getRewardKey())) {
                return w;
            }
        }
        return null;
    }

    public String removeCountryCode(String input) {
        if (input != null && input.startsWith("+257")) {
            return input.substring(4); // Cắt bỏ "+257"
        }
        return input;
    }

    public JsonObject claimReward(WheelCell wheelCell, String msisdn) {
        try {
            if (wheelCell.getRewardKey().equals("turn")) {
                turnsManager.incrementTurnExtra(msisdn, (int) wheelCell.getRewardValue());
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("success", true);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("success.claim.reward", "en"));
                jsonObject.addProperty("errorCode", "OK");
                JsonObject data = new JsonObject();
                data.addProperty("transId", UUID.randomUUID().toString());
                jsonObject.add("data", data);
                return jsonObject;
            }
            if (wheelCell.getRewardType().equals("lumicash")) {
                JsonObject jsonObject = new JsonObject();
                long now = System.currentTimeMillis();
                SuperappLumicashPayReward requestBody = SuperappLumicashPayReward.builder()
                        .partnerId(Long.valueOf(appConfig.getRingmePartnerId()))
                        .appId(Long.valueOf(appConfig.getLuckySpinMiniAppIdWeb()))
                        .transactionId(UUID.randomUUID().toString() + "_" + now)
                        .desMobile(removeCountryCode(msisdn))
                        .transAmount((double) wheelCell.getRewardValue())
                        .content("LUCKYWHEEL " + wheelCell.getRewardName())
                        .description("LUCKYWHEEL " + wheelCell.getRewardName())
                        .timestamp(now)
                        .build();
                requestBody.setSignature(SecurityUtil.md5Encrypt(requestBody.getDesMobile() + requestBody.getPartnerId() + requestBody.getAppId() + requestBody.getTransactionId() + requestBody.getTransAmount() + requestBody.getTimestamp() + appConfig.getRingmePartnerToken()));

                ResponseEntity<Response<LumicashPayReward>> responseEntity = apiService.postJson(
                        appConfig.getSuperappEndpointPayRewardLumicash(),
                        null,
                        requestBody,
                        new TypeReference<Response<LumicashPayReward>>() {}
                );
                if (responseEntity.getStatusCode().is2xxSuccessful()) {
                    Response<LumicashPayReward> response = responseEntity.getBody();
                    if (response.getCode().equals("200")) {
                        jsonObject.addProperty("success", true);
                        jsonObject.addProperty("message", errorUtils.getErrorDesc("success.claim.reward", "en"));
                        jsonObject.addProperty("errorCode", "OK");
                        JsonObject data = new JsonObject();
                        data.addProperty("transId", UUID.randomUUID().toString());
                        jsonObject.add("data", data);
                        return jsonObject;
                    }
                }
                jsonObject.addProperty("success", false);
                jsonObject.addProperty("message", "LUMICASH_CHECK_ERROR");
                jsonObject.addProperty("errorCode", "LUMICASH_CHECK_ERROR");
                return jsonObject;
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getProm_api_key());
            restTemplate = restTemplateWithTimeout();
            JsonObject jsonObject = new JsonObject();
            String data_hash = msisdn + msisdn + configuration4Burundi.getProm_api_promotion_code() + wheelCell.getPrizeId() + wheelCell.getPrizeCode();
            String signature = hmac256Encrypt(data_hash, configuration4Burundi.getProm_api_secret_code());
            jsonObject.addProperty("signature", signature);
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("receiverIsdn", msisdn);
            jsonObject.addProperty("promotionProgrameCode", configuration4Burundi.getProm_api_promotion_code());
            jsonObject.addProperty("prizeId", wheelCell.getPrizeId());
            jsonObject.addProperty("prizeCode", wheelCell.getPrizeCode());
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("claimReward|Msisdn|" + msisdn + "|PrizeId|" + wheelCell.getPrizeId() + "|PrizeCode|" + wheelCell.getPrizeCode() + "|Request|" + entity.getBody());
            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getProm_Api_Redeem(), entity, String.class);
            logger.info("claimReward|Msisdn|" + msisdn + "|PrizeId|" + wheelCell.getPrizeId() + "|PrizeCode|" + wheelCell.getPrizeCode() + "|Response|" + response.getBody());
            return JsonParser.parseString(Objects.requireNonNull(response.getBody())).getAsJsonObject();
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_Pro", "en"));
            jsonObject.add("data", new JsonObject());
            logger.info("claimReward|Msisdn|" + msisdn + "|PrizeId|" + wheelCell.getPrizeId() + "|PrizeCode|" + wheelCell.getPrizeCode() + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_Pro", "en"));
            jsonObject.add("data", new JsonObject());
            logger.info("claimReward|Msisdn|" + msisdn + "|PrizeId|" + wheelCell.getPrizeId() + "|PrizeCode|" + wheelCell.getPrizeCode() + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            logger.error("claimReward|Msisdn|" + msisdn + "|Reward|" + wheelCell + "|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, "en"));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.add("data", new JsonObject());
            return jsonObject;
        }
    }

    public static String hmac256Encrypt(String data, String key)
            throws NoSuchAlgorithmException, InvalidKeyException {
        SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(), "HmacSHA256");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(secretKeySpec);
        byte[] rs = mac.doFinal(data.getBytes());
        return Hex.encodeHexString(rs);
    }

    public static void main(String[] args) {
        double rate = (double) 3 / 100;
        String rate_ = String.format("%.4f", rate);
        System.out.println("----------|" + rate_);
    }

    public void reloadRewardConfig() {
        try {
            conf.reloadConfig();
            long timediff = conf.getGameEndAt().getTime() - conf.getGameStartAt().getTime();
            long number_of_day = timediff / (1000 * 60 * 60 * 24);
            List<WheelCell> list = conf.getListReward();
            for (WheelCell w : list) {
                double default_reward_per_day = (double) w.getTotalReward() / number_of_day;
                double odd = w.getOdd();
                double new_reward_per_day = default_reward_per_day + odd;
                if (new_reward_per_day + w.getCurReward() >= w.getTotalReward() && w.getCurReward() <= w.getTotalReward()) {
                    new_reward_per_day = w.getTotalReward() - w.getCurReward();
                }
                double reward_per_day = Math.floor(new_reward_per_day);
                double new_odd = new_reward_per_day - reward_per_day;
                int reward_per_day_int = (int) Math.round(reward_per_day);
                // check current_reward_claimed
                String date = yyyyMMdd1.get().format(new Date());
                //        int hours = new Date().getHours();
                String hour = "ALL";
                String key = String.format(REWARD_COUNT_V2, date, hour, w.getId());
                boolean has = Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(key));
                if (has) {
                    int current_reward_claimed = (int) redisService.getRedisUICluster().opsForValue().get(key);
                    logger.info("reloadRewardConfig|Reward|" + w.getRewardName() + "|Reward Claimed|" + current_reward_claimed);
                    if (reward_per_day_int - current_reward_claimed < 0) {
                        new_odd = reward_per_day_int - current_reward_claimed;
                        reward_per_day_int = 0;
                    } else {
                        // tổng số giải trong ngày - số giải đã trúng trong ngày
                        reward_per_day_int = reward_per_day_int - current_reward_claimed;
                    }
                }
                w.setRewardPerDay(reward_per_day_int);
                w.setOdd(new_odd);
                luckyWheelDao.updateRewardLog(w);
            }
        } catch (Exception e) {
            logger.error("reloadRewardConfig|Exception|" + e.getMessage(), e);
        }
    }

    public void resolveOddReward() {
        try {
            List<WheelCell> list = conf.getListReward();
            for (WheelCell w : list) {
                String date = yyyyMMdd1.get().format(new Date());
                //        int hours = new Date().getHours();
                String hour = "ALL";
                String key = String.format(REWARD_COUNT_V2, date, hour, w.getId());
                boolean has = Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(key));
                int reward_per_day_int = w.getRewardPerDay();
                if (has) {
                    int current_reward_claimed = (int) redisService.getRedisUICluster().opsForValue().get(key);
                    if (reward_per_day_int - current_reward_claimed > 0) {
                        int new_odd = reward_per_day_int - current_reward_claimed;
                        w.setOdd(new_odd);
                    } else {
                        // quay het so giai trong ngay
                        logger.info("resolveOddReward|RewardId|" + w.getId() + "|RewardName|" + w.getRewardName() + "|Reward_Per_day|" + reward_per_day_int + "|Odd|" + w.getOdd() + "|Run out");
                    }
                } else {
                    w.setOdd(reward_per_day_int);
                }
                luckyWheelDao.updateOddReward(w);
                logger.info("resolveOddReward|RewardId|" + w.getId() + "|RewardName|" + w.getRewardName() + "|Reward_Per_day|" + reward_per_day_int + "|Odd|" + w.getOdd());
            }
        } catch (Exception e) {
            logger.error("resolveOddReward|Exception|" + e.getMessage(), e);
        }
    }
}
