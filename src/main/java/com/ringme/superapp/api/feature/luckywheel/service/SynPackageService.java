package com.ringme.superapp.api.feature.luckywheel.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.feature.luckywheel.dao.SynPackageDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.VasPackage;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SynPackageService {
    private static final String LOG_PREFIX = "[SynPackageService]";
    private static final Logger logger = LogManager.getLogger(SynPackageService.class);
    @Autowired
    AppConfig appConfig;
    @Autowired
    private SynPackageDao synPackageDao;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void sumLuckyWheelReport(String reportDate) {
        synPackageDao.sumLuckyWheelReport(reportDate);
    }

    public JsonObject synPackage() {
        JsonObject json = new JsonObject();
        String prefix = LOG_PREFIX;
        logger.info(prefix);
        // syn topup
        Date dateLatest = synPackageDao.getDatetimeLatest("TOPUP");
        json.addProperty("dateLatest_TOPUP", ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        logger.info("{} Get TOPUP formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        // Get
        List<VasPackage> list = synPackageDao.getTopupTransaction(dateLatest);
        logger.info("{} Geted list TOPUP size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = vas.getAmount() == 1 ? 1 : 2;
                vas.setTurn(turn);
            }
            // Insert
            synPackageDao.insertVasPackage("TOPUP", list);
            logger.info("{} Get TOPUP insert success", LOG_PREFIX);
            // Add turn
            list = addTurnForTopup(list);
            logger.info("{} Get TOPUP add turn success", LOG_PREFIX);
            json.addProperty("SIZE_TOPUP", list.size());
        }
        dateLatest = synPackageDao.getDatetimeLatest("PACKAGE");
        json.addProperty("dateLatest_PACKAGE", ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        logger.info("{} Get PACKAGE formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        // Get
        list = synPackageDao.getPackageTransaction(dateLatest);
        logger.info("{} Geted list PACKAGE size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = 1;
                if ("GO|DI|KING".contains(vas.getCommand().toUpperCase(Locale.ROOT))) {
                    turn = 2;
                }
                vas.setTurn(turn);
            }
            // Insert
            synPackageDao.insertVasPackage("PACKAGE", list);
            logger.info("{} Get PACKAGE insert success", LOG_PREFIX);
            // Add turn
            list = addTurnForPackage(list);
            logger.info("{} Get PACKAGE add turn success", LOG_PREFIX);
            json.addProperty("SIZE_PACKAGE", list.size());
        }
        return json;
    }

    private List<VasPackage> addTurnForTopup(List<VasPackage> list) {
        ObjectMapper objectMapper = new ObjectMapper();
        List<VasPackage> output = new ArrayList<>();
        for (VasPackage vas : list) {
            try {
                Map<String, Object> msg = new HashMap<>();
                msg.put("msisdn", vas.getMsisdn());
                msg.put("turn", vas.getTurn());
                msg.put("note", "Topup amount=" + vas.getAmount());
                msg.put("src", "TOPUP");
                msg.put("amount", vas.getAmount());

                String message = objectMapper.writeValueAsString(msg);
                rabbitTemplate.send(appConfig.getLwAddTurnQueue(), new Message(message.getBytes(), new MessageProperties()));
                output.add(vas);
            } catch (Exception ex) {
                logger.error("ex", ex);
            }
        }
        return output;
    }

    private List<VasPackage> addTurnForPackage(List<VasPackage> list) {
        ObjectMapper objectMapper = new ObjectMapper();
        List<VasPackage> output = new ArrayList<>();
        for (VasPackage vas : list) {
            try {
                Map<String, Object> msg = new HashMap<>();
                msg.put("msisdn", vas.getMsisdn());
                msg.put("turn", vas.getTurn());
                msg.put("note", "Topup amount=" + vas.getCommand());
                msg.put("src", "BY_PACKAGE");
                msg.put("vasPackage", vas.getCommand());

                String message = objectMapper.writeValueAsString(msg);
                rabbitTemplate.send(appConfig.getLwAddTurnQueue(), new Message(message.getBytes(), new MessageProperties()));
                output.add(vas);
            } catch (Exception ex) {
                logger.error("ex", ex);
            }
        }
        return output;
    }

    public JsonObject getUser() {
        JsonObject json = new JsonObject();
        Date dateLatest = synPackageDao.getDatetimeLatest("TOPUP");
        json.addProperty("dateLatest_TOPUP", ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        logger.info("{} Get TOPUP formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));

        // get
        List<VasPackage> list = synPackageDao.getTopupTransaction(dateLatest);
        logger.info("{} Geted list TOPUP size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = vas.getAmount() == 1 ? 1 : 2;
                vas.setTurn(turn);
            }
        }
        for (int i = 0; i < 30; i++) {
            logger.info("{}|TOPUP DATA|{}", LOG_PREFIX, new Gson().toJson(list.get(i)));
        }
        //json.add("List DATA Topup", new Gson().toJsonTree(list));
        dateLatest = synPackageDao.getDatetimeLatest("PACKAGE");
        json.addProperty("dateLatest_PACKAGE", ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        logger.info("{} Get PACKAGE formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(dateLatest));
        // Get
        list = synPackageDao.getPackageTransaction(dateLatest);
        logger.info("{} Geted list PACKAGE size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = 1;
                vas.setTurn(turn);
            }
        }

        for (int i = 0; i < 30; i++) {
            logger.info("{}|PACKAGE DATA|{}", LOG_PREFIX, new Gson().toJson(list.get(i)));
        }
        //json.add("List DATA But Package", new Gson().toJsonTree(list));
        return json;
    }

    public JsonObject synPackageV2(Date fromDate, Date toDate) {
        JsonObject json = new JsonObject();
        String prefix = LOG_PREFIX;
        logger.info(prefix);
        // syn topup
        json.addProperty("dateLatest_TOPUP", ReengUtils.getFormatYyyyMMddHHmmss.get().format(fromDate));
        logger.info("{} Get TOPUP formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(fromDate));
        // Get
        List<VasPackage> list = synPackageDao.getTopupTransactionV2(fromDate, toDate);
        logger.info("{} Geted list TOPUP size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = vas.getAmount() == 1 ? 1 : 2;
                vas.setTurn(turn);
            }
            // Insert
//            synPackageDao.insertVasPackage("TOPUP", list);
            logger.info("{} Get TOPUP insert success", LOG_PREFIX);
            // Add turn
            list = addTurnForTopup(list);
            logger.info("{} Get TOPUP add turn success", LOG_PREFIX);
            json.addProperty("SIZE_TOPUP", list.size());
        }
        json.addProperty("dateLatest_PACKAGE", ReengUtils.getFormatYyyyMMddHHmmss.get().format(fromDate));
        logger.info("{} Get PACKAGE formTime: {}", LOG_PREFIX, ReengUtils.getFormatYyyyMMddHHmmss.get().format(fromDate));
        // Get
        list = synPackageDao.getPackageTransactionV2(fromDate, toDate);
        logger.info("{} Geted list PACKAGE size: {}", LOG_PREFIX, list.size());
        if (CollectionUtils.isNotEmpty(list)) {
            for (VasPackage vas : list) {
                int turn = 1;
                if ("GO|DI|KING".contains(vas.getCommand().toUpperCase(Locale.ROOT))) {
                    turn = 2;
                }
                vas.setTurn(turn);
            }
            // Insert
//            synPackageDao.insertVasPackage("PACKAGE", list);
            logger.info("{} Get PACKAGE insert success", LOG_PREFIX);
            // Add turn
            list = addTurnForPackage(list);
            logger.info("{} Get PACKAGE add turn success", LOG_PREFIX);
            json.addProperty("SIZE_PACKAGE", list.size());
        }
        return json;
    }
}
