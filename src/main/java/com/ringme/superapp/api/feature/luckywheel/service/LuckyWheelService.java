package com.ringme.superapp.api.feature.luckywheel.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.PlusEncoderInterceptor;
import com.ringme.superapp.api.dao.mysql.entity.LuckySpinLog;
import com.ringme.superapp.api.dto.Response;
import com.ringme.superapp.api.dto.payment.MiniappPaymentDto;
import com.ringme.superapp.api.exception.LuckyWheelException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.feature.luckywheel.Constant;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.*;
import com.ringme.superapp.api.feature.luckywheel.dao.model.Package;
import com.ringme.superapp.api.feature.luckywheel.task.PushMessageTask;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.merchant.MerchantService;
import com.ringme.superapp.api.task.LuckyWheelScheduledTask;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.time.DateUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

@Service
public class LuckyWheelService {

    private static final Logger logger = LogManager.getLogger(LuckyWheelService.class);
    private static final String LOG_PREFIX = "[LUCKYWHEEL_SERV]";

    @Autowired
    MerchantService merchantService;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private RewardManager rewardManager;
    @Autowired
    private TurnsManager turnsManager;
    @Autowired
    private LuckyWheelDao luckyWheelDao;
    @Autowired
    private MessageService messageService;
    @Autowired
    private ConfigLoader configLoader;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ErrorUtils errorUtils;
    @Autowired
    private RestTemplate restTemplate;

    @PostConstruct
    public void init() {
    }

    public static final String TYPE_JACKPOT = "lott";
    public static final String TYPE_MONEY = "money_reward";
    public static final String TYPE_DATA = "data_reward";
    public static final String TYPE_PACKAGE = "package";
    public static final String TYPE_INVITE = "invite";
    public static final String TYPE_GAME = "game";
    public static final String TYPE_CHARGE = "charge";
    public static final String TYPE_SMS = "sms_reward";
    public static final String TYPE_LOTO = "lumi_loto";
    public static final String TYPE_TURN = "turn";
    @Autowired
    private AppConfig config;

    @Cacheable(cacheManager = "rc", cacheNames = "rc24h", key = "'LWI'")
    public String getImageLink() {
        String result = "";
        try {
            result = luckyWheelDao.getLink();
            if (StringUtils.isNotEmpty(result)) {
                logger.info("getImageLink|DATA|MySQL|" + result);
            }
            result = config.getCdnDomainUrl() + result;
        } catch (
                Exception e) {
            logger.error("getImageLink|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public int getLottPoint() {
        return rewardManager.getLottPoint();
    }

    public int getTurnRemain(String msisdn) {
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        return turnsManager.getTurnRemain(msisdn, info);
    }

    public String getRunningText() {
        return configLoader.getRunningText();
    }

    public WheelCell spin(String msisdn, String lang) throws RecordExistException {
        long startTime = System.currentTimeMillis();
        String logPrefix = LOG_PREFIX + "|SPIN" + "|msisdn=" + msisdn;
        logger.info(logPrefix);
        if (configLoader.getGameStartAt() == null || new Date().before(configLoader.getGameStartAt())
                || configLoader.getGameEndAt() == null || new Date().after(configLoader.getGameEndAt())) {
            throw new RecordExistException(errorUtils.getErrorDesc("lucky.spin.201", lang));
        }

        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        logger.info("Info|" + new Gson().toJsonTree(info));
        int turn = turnsManager.getTurnRemain(msisdn, info);
        logger.info("[DEBUG] getTurnRemain|Msisdn|" + msisdn + "|" + turn);
        if (turn > 0) {
            int ret = turnsManager.decrementTurn(msisdn, info);
            logger.info("[DEBUG] decrementTurn|" + ret);
            logger.info("Info|" + new Gson().toJsonTree(info));
            WheelCell spinResult = WheelCell.builder()
                    .id(1)
                    .rewardKey("good_luck")
                    .percent(74.1F)
                    .percent_special(0.0F)
                    .rewardName("Good Luck")
                    .rewardType("good_luck")
                    .rewardValue(1.0F)
                    .popupIcon("https://cdn-my.lumitel.bi/cdn-media-01/lucky_spin/reward_icon/lucky1.png")
                    .popupTitle("Good Luck")
                    .popupDesc("You didn't win better luck next time")
                    .popupDesc_fr("You didn't win better luck next time")
                    .popupDesc_rn("You didn't win better luck next time")
                    .popupCloseLabel("Agree")
                    .rewardPerDay(0)
                    .totalReward(0)
                    .priority(1)
                    .prizeId(14)
                    .prizeCode("0")
                    .note("0")
                    .odd(0.0)
                    .curReward(719083)
                    .build();
            logger.info("[DEBUG] reward|" + spinResult.getRewardName());
            rewardManager.incrementLottPoint();

            turn = turnsManager.getTurnRemain(msisdn, info);
            logger.info("[DEBUG] remainTurns|" + turn);
            if (Constant.TYPE_LUCKY.equals(spinResult.getRewardType())) {
                pushLogLuckyWheel(msisdn, spinResult.getId(), spinResult.getRewardKey(), turn, 1);
            } else {
                pushLogLuckyWheel(msisdn, spinResult.getId(), spinResult.getRewardKey(), turn, 0);
            }

            logger.info(logPrefix + "|END|msisdn=" + msisdn + "|turnRemain=" + (turn) + "|reward=" + spinResult.getRewardKey() + "|ExecuteTime=" + (System.currentTimeMillis() - startTime));
            return spinResult;
        } else {
            // invite
//            LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
            String desc = errorUtils.getErrorDesc("R", "202_LW", lang);
            LuckyWheelException ex = new LuckyWheelException(202, desc);
            ex.setBtnLable("Konvida");
            ex.setBtnAction("invite");
            throw ex;
        }
    }

    public WheelCell spinV2(String msisdn, String lang) throws RecordExistException {
        long startTime = System.currentTimeMillis();
        String logPrefix = LOG_PREFIX + "|SPIN" + "|msisdn=" + msisdn;
        logger.info(logPrefix);

        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        logger.info("Info|" + new Gson().toJsonTree(info));
        int turn = turnsManager.getTurnRemain(msisdn, info);
        logger.info("[DEBUG] getTurnRemain|Msisdn|" + msisdn + "|" + turn);
        if (turn > 0) {
            int ret = turnsManager.decrementTurn(msisdn, info);
            logger.info("[DEBUG] decrementTurn|" + ret);
            logger.info("Info|" + new Gson().toJsonTree(info));
            WheelCell spinResult = rewardManager.spinAndGetReward(msisdn, lang, info);
            logger.info("[DEBUG] reward|" + spinResult.getRewardName());
            rewardManager.incrementLottPoint();

            turn = turnsManager.getTurnRemain(msisdn, info);
            logger.info("[DEBUG] remainTurns|" + turn);
            if (Constant.TYPE_LUCKY.equals(spinResult.getRewardType())) {
                pushLogLuckyWheel(msisdn, spinResult.getId(), spinResult.getRewardKey(), turn, 1);
            } else {
                pushLogLuckyWheel(msisdn, spinResult.getId(), spinResult.getRewardKey(), turn, 0);
            }

            logger.info(logPrefix + "|END|msisdn=" + msisdn + "|turnRemain=" + (turn) + "|reward=" + spinResult.getRewardKey() + "|ExecuteTime=" + (System.currentTimeMillis() - startTime));
            return spinResult;
        } else {
            // invite
//            LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
            String desc = errorUtils.getErrorDesc("R", "202_LW", lang);
            LuckyWheelException ex = new LuckyWheelException(202, desc);
            ex.setBtnLable("Konvida");
            ex.setBtnAction("invite");
            throw ex;
        }
    }

    public void addTurnForNewUser(String msisdn) throws RecordExistException {
        // for crate info
        getTurnRemain(msisdn);
        // add 2 turn
        int turn = 3;
        Calendar cal = Calendar.getInstance();
//        if (cal.get(Calendar.DAY_OF_MONTH) == 10 && cal.get(Calendar.MONTH) == 7) {
//            turn += 5;
//        }
        turnsManager.incrementTurnPaid(msisdn, turn);
        // add log
        luckyWheelDao.insertNewUserLog(msisdn, 1, "Add " + turn + " turn for new user");
        //
        String msg = "You received %s turns free to play Lucky Wheel in My-Lumitel application.";
        msg = String.format(msg, turn);
        messageService.sentSMS(msisdn, msg);
        messageService.sendOA(msisdn, msg);
    }

    public void auditSharingMission(String msisdn) throws RecordExistException {
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(msisdn);
        if (info == null) {
            logger.error("Miss LuckyWheel info");
            return;
        }
        if (StringUtils.isNotEmpty(info.getUnprocessedMission())
                && info.getUnprocessedMissionDate() != null
                && "SHARE".equals(info.getUnprocessedMission())
                && DateUtils.isSameDay(info.getUnprocessedMissionDate(), new Date())) {
            luckyWheelDao.insertSharingLog(msisdn, 1, "Mission Completed");
            luckyWheelDao.approveSharingMission(msisdn);

            merchantService.payTopup(MerchantService.ACTION_TYPE_MONEY, msisdn, "0.2");

            String msg = "Ita simu ona saldo promosaun %s husi Game Lucky Spin iha aplikasaun Kakoak hafoin susesu konvida kolega, validade loron 1. Atu haree bolu *122#. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
            msg = String.format(msg, "$0.2");
            messageService.sentSMS(msisdn, msg);
            messageService.sendOA(msisdn, msg);
        } else {
            int turn = turnsManager.getTurnRemain(msisdn, info);
            if (info.getQuotaTask() > 0 && turn == 0) {
                int turnExtra = 2;
                luckyWheelDao.insertSharingLog(msisdn, 1, "Task Completed");
                luckyWheelDao.decrementQuotaTask(msisdn, 1);
                turnsManager.incrementTurnExtra(msisdn, turnExtra);

                String msg = "Ita hetan tempu dulas adisional %s hodi halimar Game Lucky Spin iha aplikasaun Kakoak hafoin susesu konvida kolega. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
                msg = String.format(msg, turnExtra);
                messageService.sentSMS(msisdn, msg);
                messageService.sendOA(msisdn, msg);
            } else {
                luckyWheelDao.insertSharingLog(msisdn, 0, "Not add turn: quota=" + info.getQuotaTask() + ", turn=" + turn);
            }
        }
    }

    public void auditInviteMission(Long lwInfoId) throws RecordExistException {
        LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(lwInfoId);
        String msisdn = info.getMsisdn();
        if (info == null) {
            logger.error("Miss LuckyWheel info");
            return;
        }
        if (StringUtils.isNotEmpty(info.getUnprocessedMission())
                && info.getUnprocessedMissionDate() != null
                && "INVITE".equals(info.getUnprocessedMission())
                && DateUtils.isSameDay(info.getUnprocessedMissionDate(), new Date())) {
            luckyWheelDao.insertAcceptInviteLog(msisdn, 1, "Mission Completed");
            luckyWheelDao.approveInvitationMission(msisdn);
        } else {
            int turn = turnsManager.getTurnRemain(msisdn, info);
            if (info.getQuotaTask() > 0 && turn == 0) {
                int turnExtra = 2;
                luckyWheelDao.insertAcceptInviteLog(msisdn, 1, "Task Completed");
                luckyWheelDao.decrementQuotaTask(msisdn, 1);
                turnsManager.incrementTurnExtra(msisdn, turnExtra);

                String msg = "Ita hetan tempu dulas adisional %s hodi halimar Game Lucky Spin iha aplikasaun Kakoak hafoin susesu konvida kolega. Info klaru: http://kakoak.tls.tl/luckywheel/ Obrigadu!.";
                msg = String.format(msg, turnExtra);
                messageService.sentSMS(msisdn, msg);
                messageService.sendOA(msisdn, msg);
            } else {
                luckyWheelDao.insertAcceptInviteLog(msisdn, 0, "Not add turn: quota=" + info.getQuotaTask() + ", turn=" + turn);
            }
        }

//        sendOA(inviter, "Invitation quest completed");
    }

    private void pushLogLuckyWheel(String msisdn, int rewardId, String rewardKey, int turnRemain, int status) {
        Map<String, Object> map = new HashMap<>();
        map.put("fromApp", "LUCKY_WHEEL_LOG");
        map.put("msisdn", msisdn);
        map.put("rewardId", rewardId);
        map.put("rewardKey", rewardKey);
        map.put("turnRemain", turnRemain);
        map.put("note", "");
        map.put("createdAt", new Date());
        map.put("status", status);
        rabbitTemplate.convertAndSend(config.getLuckyWheelLogQueue(), map);
        logger.info("pushToQueue|" + config.getLuckyWheelLogQueue() + "|msisdn=" + msisdn);
    }

    public void topupInviteMission(Long secInfo) {
        try {
            LuckyWheelInfo info = luckyWheelDao.getLuckyWheelInfo(secInfo);
            String msisdn = info.getMsisdn();
            String key = "lwInviteStatus:" + msisdn;
            logger.info("topupInviteMission|Key|" + key);
            String amount = "2";
            String value = (String) redisService.getRedisUICluster().opsForValue().get(key);
            logger.info("topupInviteMission|Data Redis|Key|" + key + "|Value|" + value);
            if (value.equals("true")) {
                int turn = turnsManager.incrementTurnExtra(msisdn, 2);
                if (turn < 2) {
                    logger.info("topupInviteMission|SecInfo|" + secInfo + "|Topup Fail");
                } else {
                    sendOALuckyWheel(msisdn, TYPE_INVITE, amount);
                    //
                    String u = msisdn.replace("+670", "");
                    u = u.substring(4);
                    u = StringUtils.leftPad(u, 9, "x");
                    String msgToBoard = u + " receice " + amount + " turn";
                    messageService.sendPlainTextToBoard(msgToBoard);
                }
                redisService.getRedisUICluster().opsForValue().set(key, "false");
            }
        } catch (Exception e) {
            logger.error("topupInviteMission|SecInfo|" + secInfo + "|Exception|" + e.getMessage(), e);
        }

    }

    public void sendOALuckyWheel(String msisdn, String type, String amount) {
        String msg = "";
        switch (type) {
            case TYPE_JACKPOT:
                msg = "Congratulations, you’re the unique person win one Fridge or Television from Lucky Spin Game in My-Lumitel App.";
                break;
            case TYPE_MONEY:
                msg = "Congratulation, you received promotion balance %sBIF from Lucky Spin Game in My-Lumitel app.";
                break;
            case TYPE_DATA:
                msg = "You received data balance %s MB from Lucky Spin Game in My-Lumitel app. ";
                break;
            case TYPE_LOTO:
                msg = "You received %s Lumi-Loto ticket from Lucky Spin Game in My-Lumitel app.";
                break;
            case TYPE_SMS:
                msg = "You received %s SMS free from Lucky Spin Game in My-Lumitel app.";
                break;
            case TYPE_TURN:
                msg = "You received %s turn extra from Lucky Spin Game in My-Lumitel app.";
                break;
            case TYPE_PACKAGE:
                msg = "You have %s turn to play Lucky Spin Game in My-Lumitel app to get prize. Thank you!";
                break;
//            case TYPE_GAME:
//                msg = "You receive 2 additional turn to play Lucky Spin after playing game in My-Lumitel. Details info: http://kakoak.tls.tl/luckywheel/";
//                break;
//            case TYPE_CHARGE:
//                int amount_topup = Integer.parseInt(amount);
//                if (amount_topup >= 2) {
//                    msg = "Ita simu tempu dulas Lucky Spin dala 2 hafoin halo karregamentu ba pulsa Telemor liu 2$. Info klaru: http://kakoak.tls.tl/luckywheel/";
//                } else {
//                    msg = "You received 1 turn to play LuckySpin game in My-Lumitel after recharge balance. Details info: http://kakoak.tls.tl/luckywheel/";
//                }
//                break;
            default:
                break;
        }
        msg = String.format(msg, amount);
        Callable<Boolean> r = new PushMessageTask(msisdn, msg, messageService);
        LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 15, TimeUnit.SECONDS);
    }

    private String getUserLanguage(String msisdn) {
        String result = "";
        String key = "lw:Language:" + msisdn;
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                result = luckyWheelDao.getUserLanguage(msisdn);
                if (StringUtils.isNotEmpty(result)) {
                    redisService.getRedisUICluster().opsForValue().set(key, result);
                }
                logger.info("getUserLanguage|Msisdn|" + msisdn + "|Lang|" + result);
            } else {
                result = redisResult;
                logger.info("getUserLanguage|Msisdn|" + msisdn + "|Key|" + key + "|Lang|" + result);
            }
        } catch (Exception e) {
            logger.error("getUserLanguage|Exception|Msisdn|" + msisdn + "|" + e.getMessage(), e);
            return "IN";
        }

        return result;
    }

    public Integer getTurnExtra(String msisdn) {
        try {
            LuckyWheelInfo luckyWheelInfo = luckyWheelDao.getLuckyWheelInfo(msisdn);
            if (luckyWheelInfo == null) {
                return 0;
            } else {
                if (luckyWheelInfo.getTurnExtra() < 1) {
                    return 0;
                }
            }
            return luckyWheelInfo.getTurnExtra();
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return 0;
    }

    public JsonObject claimReward(String msisdn, String rewardId, String lang) {
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            // check thoi gian quay thuong
            String reward_key = luckyWheelDao.getRewardLog(msisdn, rewardId);
            if (reward_key != null) {
                if (!notYetReceived(msisdn, rewardId)) {
                    luckyWheelDao.updateRewardLog(rewardId, 1);
                    jsonObject.addProperty("code", 203);
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "203_P", lang));
                    return jsonObject;
                }
                WheelCell wheelCell = rewardManager.getReward(reward_key);
                int update = luckyWheelDao.updateRewardLog(rewardId, 1);
                if (update == 1) {
                    JsonObject claim_result = rewardManager.claimReward(wheelCell, msisdn);
                    // call api nhan thuong
                    String success = claim_result.get("success").getAsString();
                    String error_code = claim_result.get("errorCode").getAsString();
                    if (success.equals("true")) {
                        String transId = claim_result.get("data").getAsJsonObject().get("transId").getAsString();
                        // goi api nhan thuong thanh cong
                        luckyWheelDao.updateRewardLogClaim(rewardId, 1, transId, error_code);
                        sendOALuckyWheelV2(msisdn, wheelCell.getRewardType(), String.valueOf(wheelCell.getRewardValue()), lang, wheelCell.getRewardKey());
                        logger.info("claimReward|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Success");
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("desc", errorUtils.getErrorDesc("success.claim.reward", lang));
                        String key = "rc24h::lw_his:" + configLoader.getCurrentCampaign() + ":" + msisdn + "*";
                        Set<String> strings = redisService.getRedisUICluster().keys(key);
                        logger.info("claimReward|Msisdn|" + msisdn + "|Keys|" + key + "|" + strings);
                        redisService.getRedisUICluster().delete(strings);
                    } else {
                        // goi api nhan thuong that bai
                        luckyWheelDao.updateRewardLogClaim(rewardId, 0, "", error_code);
                        luckyWheelDao.updateRewardLog(rewardId, 0);
                        jsonObject.addProperty("code", error_code);
                        jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", error_code + "_P", lang));
                    }
                } else {
                    logger.info("claimReward|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Update fail");
                    jsonObject.addProperty("code", 201);
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "201_P", lang));
                }

            } else {
                logger.info("claimReward|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Not found");
                jsonObject.addProperty("code", 202);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "202_P", lang));
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("claimReward|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|ExecuteTime|" + proc);
            return jsonObject;
        } catch (Exception e) {
            logger.error("claimReward|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
            return jsonObject;
        }
    }

    private boolean notYetReceived(String msisdn, String rewardId) {
        try {
            String key = "lw:receive:" + msisdn + ":" + rewardId;
            long i = redisService.getRedisUICluster().opsForValue().increment(key, 1l);
            if (i == 1) {
                redisService.getRedisUICluster().expire(key, 5, TimeUnit.SECONDS);
                return true;
            } else {
                logger.warn("notYetReceived|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Check click|" + i);
            }
        } catch (Exception e) {
            logger.error("notYetReceived|Msisdn|" + msisdn + "|RewardId|" + rewardId + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public void sendOALuckyWheelV2(String msisdn, String type, String amount, String lang, String key) {
        String msg = "";
        if (type.equals(TYPE_JACKPOT)) {
            msg = errorUtils.getErrorDesc("lucky.spin.lott." + key, lang);
        } else {
            msg = errorUtils.getErrorDesc("lucky.spin." + type, lang);
            msg = msg.replace("XXX", amount);
        }

        msg = String.format(msg, amount);
        Callable<Boolean> r = new PushMessageTask(msisdn, msg, messageService);
        LuckyWheelScheduledTask.getInstance().luckyWheelScheduleTask(r, 15, TimeUnit.SECONDS);
    }

    public List<LuckySpinLog> getHisSpin(String msisdn, int page, int size, String lang) {
        List<LuckySpinLog> list = new ArrayList<>();
        try {
            int check_reward = luckyWheelDao.getNumberReward(msisdn);
            if (check_reward >= 10) {
                list = luckyWheelDao.getHisSpinV2(msisdn, page, size, lang);
            } else if (check_reward > 0) {
                if (page > 0) {
                    return list;
                }
                list = luckyWheelDao.getHisSpin(msisdn, page, size, lang);
            } else {
                list = luckyWheelDao.getHisSpin(msisdn, 0, 5, lang);
            }
        } catch (Exception e) {
            logger.error("getHisSpin|Msisdn|" + msisdn + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public void handlePayment(String data) {
        try {
            String dataJson = RSAEncryptUtil.decryptAES(data, config.getRingmePartnerToken());
            logger.info("Data|" + data + "|DataJson|" + dataJson);
            ObjectMapper objectMapper = new ObjectMapper();
            PaymentLog paymentLog = objectMapper.readValue(dataJson, PaymentLog.class);
            logger.info("paymentLog|" + objectMapper.writeValueAsString(paymentLog));
            Package p = luckyWheelDao.getPackage(paymentLog.getPackage_code());
            logger.info("Package|" + new Gson().toJsonTree(p));
            if (p != null) {
                paymentLog.setSaUser(formatMsisdn(paymentLog.getSaUser()));

                if (!paymentLog.getType().equals("3")) {
                    // Trường hợp đăng ký gói hoặc tự động gia hạn
                    if (paymentLog.getStatus().equals("1")) {
                        Double amount = 0D;
                        try {
                            amount = Double.parseDouble(paymentLog.getAmount());
                        } catch (Exception e) {
                            logger.error("Error parse double amount. Amount: {} | msisdn: {}", paymentLog.getAmount(), paymentLog.getSaUser());
                        }
                        if (amount > 0) {
                            turnsManager.incrementTurnPaid(paymentLog.getSaUser(), p.getTurn());
                        }

                        // Nếu là gói tự động gia hạn và là hành động user đăng ký
                        if (p.getRenew() == 1 && paymentLog.getType().equals("1")) {
                            luckyWheelDao.saveLwUserPackage(paymentLog.getSaUser(), paymentLog.getPackage_code(), 1);
                        }
                    }

                    luckyWheelDao.savePaymentLog(paymentLog, p);
                } else {
                    // Trường hợp hủy gói
                    if (paymentLog.getStatus().equals("1")) {
                        luckyWheelDao.saveLwUserPackage(paymentLog.getSaUser(), paymentLog.getPackage_code(), 0);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("getPaymentLog|Data|" + data + "|Exception|" + e.getMessage(), e);
        }
    }

    public void handlePaymentV2(PaymentLog paymentLog) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            logger.info("paymentLog|" + objectMapper.writeValueAsString(paymentLog));
            Package p = luckyWheelDao.getPackage(paymentLog.getPackage_code());
            logger.info("Package|" + new Gson().toJsonTree(p));
            if (p != null) {
                paymentLog.setSaUser(formatMsisdn(paymentLog.getSaUser()));

                if (!paymentLog.getType().equals("3")) {
                    // Trường hợp đăng ký gói hoặc tự động gia hạn
                    if (paymentLog.getStatus().equals("1")) {
                        Double amount = 0D;
                        try {
                            amount = Double.parseDouble(paymentLog.getAmount());
                        } catch (Exception e) {
                            logger.error("Error parse double amount. Amount: {} | msisdn: {}", paymentLog.getAmount(), paymentLog.getSaUser());
                        }
                        if (amount > 0) {
                            turnsManager.incrementTurnPaid(paymentLog.getSaUser(), p.getTurn());
                        }

                        // Nếu là gói tự động gia hạn và là hành động user đăng ký
                        if (p.getRenew() == 1 && paymentLog.getType().equals("1")) {
                            luckyWheelDao.saveLwUserPackage(paymentLog.getSaUser(), paymentLog.getPackage_code(), 1);
                        }
                    }

                    luckyWheelDao.savePaymentLog(paymentLog, p);
                } else {
                    // Trường hợp hủy gói
                    if (paymentLog.getStatus().equals("1")) {
                        luckyWheelDao.saveLwUserPackage(paymentLog.getSaUser(), paymentLog.getPackage_code(), 0);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("getPaymentLog|Data|" + paymentLog + "|Exception|" + e.getMessage(), e);
        }
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("257")) {
            msisdn = "+" + msisdn;
        } else if (msisdn.length() == 8) {
            msisdn = "+257" + msisdn;
        }
        return msisdn;
    }

    public List<Package> getListPackage(int page, int size, String lang, String msisdn) {
        try {
            List<Package> list = luckyWheelDao.getListPackage(page, size, lang);
            List<String> listOwned = luckyWheelDao.getListPackageOwned(msisdn);
            for (Package p : list) {
                p.setIcon(config.getCdnDomainUrl() + p.getIcon());
                if (listOwned.contains(p.getCode())) {
                    p.setOwned(1);
                } else {
                    p.setOwned(0);
                }
            }
            return list;
        } catch (Exception e) {
            logger.error("getListPackage|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    public Response getUrlPayment(MiniappPaymentDto dto) {
        try {
            dto.setPartnerId(config.getRingmePartnerId());
            dto.setPartnerToken(config.getRingmePartnerToken());
            dto.setAppId(Integer.parseInt(config.getLuckySpinMiniAppIdWeb()));
            long timestamp = System.currentTimeMillis();
            dto.setTransaction(timestamp + UUID.randomUUID().toString());
            dto.setTs(timestamp);

            logger.info("MiniappPaymentDto|{}", dto);

            ResponseEntity<Response> response = callApiGetPaymentUrl(dto);

            return response.getBody();
        } catch (Exception e) {
            logger.error("ERROR|{}", e.getMessage(), e);
        }

        return new Response(500, "System error");
    }

    private ResponseEntity<Response> callApiGetPaymentUrl(MiniappPaymentDto dto) {
        RestTemplate restTemplate = new RestTemplateBuilder()
                .rootUri(config.getSuperappGetPaymentUrl())
                .interceptors(new PlusEncoderInterceptor()).build();

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        headers.set("Authorization", "Bearer " + dto.getSaToken());

        HttpEntity<?> entity = new HttpEntity<>(headers);

        String urlTemplate = UriComponentsBuilder.fromHttpUrl(config.getSuperappGetPaymentUrl())
                .queryParam("saUser", dto.getSaUser())
                .queryParam("partnerId", dto.getPartnerId())
                .queryParam("appId", dto.getAppId())
                .queryParam("transaction", dto.getTransaction())
                .queryParam("type", dto.getType())
                .queryParam("package", dto.getPackageCode())
                .queryParam("amount", dto.getAmount())
                .queryParam("ts", dto.getTs())
                .queryParam("action", dto.getAction())
                .queryParam("displayLayout", dto.getDisplayLayout())
                .queryParam("signature", dto.getSignature())
                .toUriString();

        return restTemplate.exchange(
                urlTemplate,
                HttpMethod.POST,
                entity,
                Response.class
        );
    }
}
