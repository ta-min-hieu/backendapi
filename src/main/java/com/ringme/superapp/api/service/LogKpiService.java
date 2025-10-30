package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.LogDao;
import com.ringme.superapp.api.dao.mysql.VasRegDao;
import com.ringme.superapp.api.dao.mysql.entity.VasRegEntity;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;

@Service
@Log4j2
public class LogKpiService {
    @Autowired
    private LogDao logDao;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private VasRegDao vasRegDao;
    public static final String LOG_GEN_OTP = "GETOTP";
    public static final String LOG_TOPUP = "TOPUP";
    public static final String LOG_REGISTERMI_TIME = "REGISTER_PACKAGE";
    public static final int LOG_STATUS_FAIL = 0;
    public static final int LOG_STATUS_SUCCESS = 1;

    public void pushLogKpi(String kpiName, long transactionTime, int status, int executeTime, String note) {
        try {
            Date date = new Date(transactionTime);
            String date_string = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
            String msg = kpiName + "|" + date_string + "|" + status + "|" + executeTime + "|" + note;
//            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.convertAndSend(appConfig.getLogKpiQueue(), msg);
        } catch (Exception e) {
            log.error("pushLogKpi|" + kpiName + "|" + transactionTime + "|" + status + "|" + executeTime + "|" + note + "|Exception|" + e.getMessage(), e);
        }
    }

    public void pushLogKpi(String kpiName, long start_time, long end_time, int status, int executeTime, String note, String transaction_id) {
        try {
            Date date_start = new Date(start_time);
            String date_string = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date_start);
            Date date_end = new Date(end_time);
            String date_string1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date_end);
            String msg = kpiName + "|" + date_string + "|" + status + "|" + executeTime + "|" + note + "|" + date_string1 + "|" + transaction_id;
            log.info(msg);
            rabbitTemplate.convertAndSend(appConfig.getLogKpiQueue(), msg);
        } catch (Exception e) {
            log.error("pushLogKpi|" + kpiName + "|" + start_time + "|" + end_time + "|" + status + "|" + executeTime + "|" + note + "|" + transaction_id + "|Exception|" + e.getMessage(), e);
        }
    }

    @RabbitListener(queues = "${log.kpi.queue}")
    public void LogKpiListener(String msg) {
//        try {
//            String[] strings = msg.split("\\|");
//            if (strings.length == 5) {
//                saveLogKpi(strings[0], strings[1], Integer.parseInt(strings[2]), Integer.parseInt(strings[3]), strings[4]);
//            } else if (strings.length == 7) {
//                saveLogKpi(strings[0], strings[1], Integer.parseInt(strings[2]), Integer.parseInt(strings[3]), strings[4], strings[5], strings[6]);
//            } else {
//                saveLogKpi(strings[0], strings[1], Integer.parseInt(strings[2]), Integer.parseInt(strings[3]), strings[4], strings[5], "");
//            }
//        } catch (Exception e) {
//            log.error("LogKpiListener|Msg|" + msg + "|Exception|" + e.getMessage(), e);
//        }
    }

    private void saveLogKpi(String kpiName, String start_time, int status, int executeTime, String note, String end_time, String transaction_id) {
        logDao.saveLogKpi(kpiName, start_time, status, executeTime, note, end_time, transaction_id);
    }

    public void saveLogKpi(String kpiName, String transactionTime, int status, int executeTime, String note) {
        logDao.saveLogKpi(kpiName, transactionTime, status, executeTime, note);
    }

    public static void main(String[] args) {
        String kpiName = LOG_REGISTERMI_TIME;
        String date_string = "2024-12-03 11:26:12";
        int status = 1;
        int executeTime = 12;
        String note = "Telco";
        String date_string1 = "2024-12-03 12:27:22";
        String transaction_id = "1";
        String msg = kpiName + "|" + date_string + "|" + status + "|" + executeTime + "|" + note + "|" + date_string1 + "|" + transaction_id;
        System.out.println(msg);
        String[] strings = msg.split("\\|");
        System.out.println("---|" + strings.length);
        if (note.length() > 255) {
            note = note.substring(0, 255);
        }
        System.out.println("-----|" + note);
    }

    public void pushLogRegVasTelco(String transactionId, String status, String errorCode) {
        String msg = transactionId + "|" + status + "|" + errorCode;
        rabbitTemplate.convertAndSend(appConfig.getLogRegVasTelco(), msg);
    }

    @RabbitListener(queues = "${log.kpi.reg.vas.telco}")
    public void LogRegVasTelco(String msg) {
        try {
            String[] strings = msg.split("\\|");
            logDao.updateLogRegVas(strings[0], strings[1], strings[2]);
            if (strings[1].equals("true") && strings[2].equals("OK")) {
                VasRegEntity vasReg = vasRegDao.getVasRegEntity(strings[0]);
                if (vasReg != null) {
                    vasReg.setTransactionId(strings[0]);
                    vasReg.setStatus(strings[1]);
                    vasReg.setError_code(strings[2]);
                    pushLogRegVasMission(vasReg);
                }
            }
        } catch (Exception e) {
            log.error("LogRegVasTelco|Msg|" + msg + "|Exception|" + e.getMessage(), e);
        }
    }

    public void pushLogRegVas(VasRegEntity vasReg) {
        try {
            String msg = new Gson().toJson(vasReg);
            log.info("Msg push|" + msg);
            rabbitTemplate.convertAndSend(appConfig.getLogRegisterPackageExchange(), "", msg);
        } catch (Exception e) {
            log.error("pushLogRegVas|Data|" + new Gson().toJsonTree(vasReg) + "|Exception|" + e.getMessage(), e);
        }
    }

    @RabbitListener(queues = "${log.register.package.queue}")
    public void LogRegisterPackage(String msg) {
        try {
            VasRegEntity vasReg = new Gson().fromJson(msg, VasRegEntity.class);
            vasRegDao.saveLogVasReg(vasReg);
        } catch (Exception e) {
            log.error("LogRegVasTelco|Msg|" + msg + "|Exception|" + e.getMessage(), e);
        }
    }

    public void pushLogRegVasMission(VasRegEntity vasReg) {
        try {
            String msg = new Gson().toJson(vasReg);
            log.info("Msg push|" + msg);
            rabbitTemplate.convertAndSend(appConfig.getLogRegisterPackageMission(), msg);
        } catch (Exception e) {
            log.error("pushLogRegVas|Data|" + new Gson().toJsonTree(vasReg) + "|Exception|" + e.getMessage(), e);
        }
    }

    public void clearLogDaily() {
        logDao.clearLogDaily();
    }
}
