package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.VoteCollection;
import com.ringme.superapp.api.dao.mongo.entity.Vote_User;
import com.ringme.superapp.api.dao.mysql.VoteDao;
import com.ringme.superapp.api.dao.mysql.entity.VoteContent;
import com.ringme.superapp.api.dao.mysql.entity.VoteEvent;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@Log4j2
public class VoteService {
    @Autowired
    private VoteDao voteDao;
    @Autowired
    private RedisService redisService;
    @Autowired
    private VoteCollection voteCollection;
    @Autowired
    private AppConfig appConfig;

    public List<VoteEvent> getListEventHome() {
        List<VoteEvent> list = new ArrayList<>();
        try {
            String key = "list:Vote:Home";
            String result = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(result)) {
                list = voteDao.getListEventHome();
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(list));
                    redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                    log.info("getListEventHome|To Redis|Data|" + list.size());
                }
            } else {
                list = new Gson().fromJson(result, new TypeToken<List<VoteEvent>>() {
                }.getType());
                log.info("getListEventHome|From Redis|Data|" + list.size());

            }
            for (VoteEvent v : list) {
                v.setAvatar(appConfig.getCdnDomainUrl() + v.getAvatar());
            }
        } catch (Exception e) {
            log.error("getListEventHome|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public VoteEvent getEventDetail(int id) {
        VoteEvent event = new VoteEvent();
        try {
            String key = "eventDetail:" + id;
            String result = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(result)) {
                event = voteDao.getEventDetail(id);
                if (event != null) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(event));
                    redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                    log.info("getEventDetail|To Redis|Data|" + new Gson().toJson(event));
                }
            } else {
                event = new Gson().fromJson(result, new TypeToken<VoteEvent>() {
                }.getType());
                log.info("getEventDetail|From Redis|Data|" + new Gson().toJson(event));
            }
            event.setAvatar(appConfig.getCdnDomainUrl() + event.getAvatar());
        } catch (Exception e) {
            log.error("getEventDetail|Id|" + id + "|Exception|" + e.getMessage(), e);
        }
        return event;
    }

    public List<VoteContent> getListVoteContent(String msisdn, int eventId, String ip) {
        List<VoteContent> list = new ArrayList<>();
        try {
            String key = "list:Vote:Content:" + eventId;
            String result = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(result)) {
                list = voteDao.getListContent(eventId);
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(list));
                    redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                    log.info("getListVoteContent|Msisdn|" + msisdn + "|Event|" + eventId + "|To Redis|" + list.size());
                }
            } else {
                list = new Gson().fromJson(result, new TypeToken<List<VoteContent>>() {
                }.getType());
                log.info("getListVoteContent|Msisdn|" + msisdn + "|Event|" + eventId + "|From Redis|" + list.size());
            }
            // fill vote status
            List<Vote_User> voteUsers = voteCollection.getListVoteUser(msisdn, eventId);
            Set<Integer> set = new HashSet<>();
            for (Vote_User v : voteUsers) {
                set.add(v.getContent_id());
            }
            for (VoteContent v : list) {
                key = "vote:" + eventId + ":" + v.getId();
                String totalString = (String) redisService.getRedisUICluster().opsForHash().get(key, "total");
                long update_at = System.currentTimeMillis();
                String updated_at = (String) redisService.getRedisUICluster().opsForHash().get(key, "updated_at");
                if (StringUtils.isNotEmpty(totalString)) {
                    v.setTotal(Integer.parseInt(totalString));
                }
                if (StringUtils.isNotEmpty(updated_at)) {
                    v.setUpdated_at(update_at);
                }
                // set domain
                if (v.getType().equalsIgnoreCase("IMAGE")) {
                    v.setAvatar(appConfig.getCdnDomainUrl() + v.getMedia_path());
                    v.setMedia_path(appConfig.getCdnDomainUrl() + v.getMedia_path());
                } else {
                    v.setAvatar(appConfig.getCdnDomainUrl() + v.getAvatar());
                    v.setMedia_path(resolveMediaDomain(v.getMedia_path(), msisdn, ip));
                }
                if (set.contains(v.getId())) {
                    v.setIs_voted(1);
                } else {
                    v.setIs_voted(0);
                }
            }
            Collections.sort(list);
        } catch (
                Exception e) {
            log.error("getListVoteContent|Msisdn|" + msisdn + "|Event|" + eventId + "|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public List<VoteEvent> getListEvent(int status, int page, int size) {
        List<VoteEvent> list = new ArrayList<>();
        try {
            String key = "list:Vote:" + status + ":" + page + ":" + size;
            String result = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(result)) {
                list = voteDao.getListEvent(status, page, size);
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(list));
                    redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                    log.info("getListEventHome|To Redis|Data|" + list.size());
                }
            } else {
                list = new Gson().fromJson(result, new TypeToken<List<VoteEvent>>() {
                }.getType());
                log.info("getListEventHome|From Redis|Data|" + list.size());
            }
            for (VoteEvent v : list) {
                v.setAvatar(appConfig.getCdnDomainUrl() + v.getAvatar());
            }
        } catch (Exception e) {
            log.error("getListEvent|Status|" + status + "|Page|" + page + "|Size|" + size + "|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public String resolveMediaDomain(String media_path, String msisdn, String ipAddress) {
        String domain = appConfig.getDomain_routing();
        String enpoint = "";

        //TODO: đưa ra config
        String accountService = "kakoakvideo";
        String pass = "kakoakvideo01";

//        String enpointCheck = videoItem.getVideoMedia().endsWith(".m3u8")
        String originPath = media_path;
        String[] strings = media_path.split("\\/");
        long timestamp = System.currentTimeMillis();
        if (originPath.trim().endsWith(".m3u8")) {
            enpoint = "hls";
        } else if (originPath.trim().endsWith(".mp4")) {
            enpoint = "mp4";
        } else {
            timestamp = (System.currentTimeMillis() + 900000) / 1000;
            String md5Str = 999 + "music" + "music01" + ipAddress + timestamp + media_path;
            String token = getMd5(md5Str);
            String mp3Path = domain + "/static" + "/music/" + 999 + "/" + msisdn + "/" + token + "/" + timestamp + media_path;
            return mp3Path;
        }
        msisdn = msisdn.replaceAll("[^a-zA-Z0-9_-]", "");
        String videoPath = "";
        String stringEncode = strings[4] + accountService + pass + "" + timestamp + originPath;
        String token = getMd5(stringEncode);

        videoPath = domain + "/" + enpoint + "/"
                + accountService + "/" + strings[4] + "/"
                + msisdn + "/" + token
                + "/" + timestamp + originPath;
//        }

        return videoPath;
    }

    public static String getMd5(String input) {
        try {

            // Static getInstance method is called with hashing MD5
            MessageDigest md = MessageDigest.getInstance("MD5");

            // digest() method is called to calculate message digest
            // of an input digest() return array of byte
            byte[] messageDigest = md.digest(input.getBytes());

            // Convert byte array into signum representation
            BigInteger no = new BigInteger(1, messageDigest);

            // Convert message digest into hex value
            String hashtext = no.toString(16);
            while (hashtext.length() < 32) {
                hashtext = "0" + hashtext;
            }
            return hashtext;
        }

        // For specifying wrong message digest algorithms
        catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String[] args) {
        String media_path = "/vcs_medias2/video/20240610/56946151/playlist.m3u8";
        String[] strings = media_path.split("\\/");
        System.out.println("ID|" + strings[3]);
    }

    public String delCache(String key) {
        redisService.getRedisUICluster().delete(key);
        return "OK";
    }
}
