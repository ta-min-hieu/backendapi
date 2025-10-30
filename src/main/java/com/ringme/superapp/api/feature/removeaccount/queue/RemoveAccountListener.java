package com.ringme.superapp.api.feature.removeaccount.queue;

import com.rabbitmq.client.Channel;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.BackupMessageCollection;
import com.ringme.superapp.api.dao.mongo.UserNotificationCollection;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.service.GameHtmlService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.service.RegisterPackageService;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

@Component
@Log4j2
public class RemoveAccountListener {
    @Autowired
    private UserNotificationCollection userNotificationCollection;
    @Autowired
    private UsersDao usersDao;
    @Autowired
    private BackupMessageCollection backupMessageCollection;
    @Autowired
    private GameHtmlService gameHtmlService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private RegisterPackageService registerPackageService;
    @Autowired
    private AppConfig appConfig;


    public void onMessage(Message message, Channel channel) throws Exception {
        String mess = new String(message.getBody(), StandardCharsets.UTF_8);
        log.info("deleteUserInfo|Message|" + mess);
        String[] strings = mess.split("\\|");
        String msisdn = strings[0];
        String id = strings[1];
        try {
            long start = System.currentTimeMillis();
            // delete in mysql.users
            int del_mysql = usersDao.deleteUser(msisdn);
            long del_mysql_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Mysql|" + del_mysql + "|ExecuteTime|" + (del_mysql_proc - start));
            // delete in mongo.users
            int del_mongo = userNotificationCollection.deleteUser(msisdn);
            long del_mongo_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Mongodb|" + del_mongo + "|ExecuteTime|" + (del_mongo_proc - del_mysql_proc));
            // delete history message
            backupMessageCollection.deleteFileBackupMessageV2(msisdn);
            long del_hismess_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|History Message|ExecuteTime|" + (del_hismess_proc - del_mongo_proc));
            // delete selfcare package
            registerPackageService.deletePackages(msisdn);
            long del_delpackages_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Selfcare Package|ExecuteTime|" + (del_delpackages_proc - del_hismess_proc));
            // delete channel and videos
            deleteVideos(msisdn);
            long del_videos_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Videos|ExecuteTime|" + (del_videos_proc - del_delpackages_proc));
            // delete notification
            int total_noti = userNotificationCollection.deleteUserNotifications(msisdn);
            long del_noti_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Total Noti|" + total_noti + "|ExecuteTime|" + (del_noti_proc - del_videos_proc));
            // delete game log
            gameHtmlService.deleteGameLog(msisdn);
            long del_game_proc = System.currentTimeMillis();
            log.info("deleteUserInfo|Msisdn|" + msisdn + "|Game|ExecuteTime|" + (del_game_proc - del_noti_proc));
        } catch (Exception e) {
            log.error("RemoveAccountListener|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
    }

    private void deleteVideos(String msisdn) {
        String url = appConfig.getDelete_videos_url();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.add("Accept-language", "1");
            MultiValueMap<String, Object> map = new LinkedMultiValueMap<String, Object>();
            map.add("msisdn", msisdn);
            map.add("timestamp", "");
            map.add("security", "91f1ffc7cbdc3b973dbdf455d6ceac0c");
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<MultiValueMap<String, Object>>(map, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            String response_string = response.getBody();
            log.info("deleteVideos|Msisdn|" + msisdn + "|Response|" + response_string);
        } catch (Exception e) {
            log.error("deleteVideos|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
    }
}
