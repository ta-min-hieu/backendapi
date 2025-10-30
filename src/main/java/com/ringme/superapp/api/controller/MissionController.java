package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.feature.luckywheel.service.MissionDetailService;
import com.ringme.superapp.api.feature.luckywheel.service.MissionLogService;
import com.ringme.superapp.api.feature.luckywheel.service.TurnsManager;
import com.ringme.superapp.api.service.AuthenticationService;

import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.constraints.NotNull;
import java.net.URLDecoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;

@RequestMapping("/mission")
@RestController
public class MissionController {
    private static final Logger logger = LogManager.getLogger(MissionController.class);

    @Autowired
    MissionDetailService missionDetailService;

    @Autowired
    private AuthenticationService authService;

    @Autowired
    MissionLogService missionLogService;
    @Autowired
    private TurnsManager turnsManager;
    @Autowired
    private RedisService redisService;

    public static final String LW_KEY = "lw5:"; // key

    private static final String REDIS_MISSION_KEY = LW_KEY + "missionReceiveGift:"; // key

    @GetMapping("/detail")
    @ResponseBody
    public ResponseEntity<?> getDetailMission(@RequestParam("timestamp") long timestamp,
                                              @RequestParam("security") @NotNull String security,
                                              HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = new JsonObject();
        try {
            if (StringUtils.isNotEmpty(security)) {
//                authService.checkAuthorizationV2("getDetailMission", request, timestamp, security, msisdn);

                long start = System.currentTimeMillis();
                //Kiểm tra detail msisdn đã tồn tại chưa và của ngày nào
                missionDetailService.checkMissionDetail(msisdn);

                //ghi log thực hiện nhiệm vụ login app
                missionLogService.loginApp(msisdn, "EVENT_OPEN_APP");

                //Ghi log nhận được vào bảng detail
                missionDetailService.writeLogToDetail(msisdn);

                //Lấy Detail mission
                jsonObject = missionDetailService.getListsMissionDetailInfo(msisdn);
                long proc = System.currentTimeMillis() - start;
                logger.info("getDetailMission |Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            } else {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("message", "error");
                jsonObject.add("data", null);
                return ResponseEntity.ok(jsonObject);
            }
        } catch (Exception e) {
            logger.error("getDetailMission |Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/receive-gift")
    @ResponseBody
    public ResponseEntity<?> getReceiveGift(@RequestParam(value = "missionId", required = true) Long missionId,
                                            @RequestParam("timestamp") long timestamp,
                                            @RequestParam("clientType") String clientType,
                                            @RequestParam("Platform") String Platform,
                                            @RequestParam("revision") String revision,
                                            @RequestParam("security") @NotNull String security,
                                            HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            logger.info("getReceiveGift| Msisdn: " + msisdn + "; mission_id: " + missionId.toString());
            if (StringUtils.isNotEmpty(security)) {
//                authService.checkAuthorizationV2("getReceiveGift", request, timestamp, security, msisdn);

                long start = System.currentTimeMillis();

                // Lấy ngày hiện tại
                LocalDate currentDate = LocalDate.now();
                // Định dạng ngày theo chuẩn "yyyy-MM-dd"
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                String formattedDate = currentDate.format(formatter);

                // check nhiệm vụ nhận chưa
                String lwInfoKey = makeMissionKey(msisdn, missionId.toString());
                boolean pined = Boolean.TRUE.equals(redisService.getRedisUICluster().hasKey(lwInfoKey));
                if (pined) {
                    // đã nhận turn free
                    jsonObject.addProperty("code", 202);
                    jsonObject.addProperty("message", "Already claimed");
                    jsonObject.add("data", null);
                    return ResponseEntity.ok(jsonObject);
                }

                //Tạo key
                redisService.getRedisUICluster().opsForValue().set(lwInfoKey, "1");

                jsonObject = missionDetailService.getReceiveGiftInfo(msisdn, missionId, formattedDate);
                long proc = System.currentTimeMillis() - start;
                logger.info("Success getReceiveGift| Msisdn: " + msisdn + "; mission_id: " + missionId.toString() + " |ExecuteTime|" + proc);
            } else {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("message", "error");
                jsonObject.add("data", null);
                return ResponseEntity.ok(jsonObject);
            }
        } catch (Exception e) {
            logger.error("Err getReceiveGift|Msisdn : " + msisdn + "; mission_id: " + missionId.toString() + " |Exception|" + e.getMessage(), e);
        }
        logger.info("jsonObject: {};", jsonObject);
        return ResponseEntity.ok(jsonObject);
    }

    public String makeMissionKey(String msisdn, String missionId) {
        // lw5:missionReceiveGift:msisdn:missionId:20240824
        return REDIS_MISSION_KEY + msisdn + missionId + ReengUtils.yyyyMMdd1.get().format(new Date());
    }

//    @GetMapping("/receive-gift-data")
//    @ResponseBody
//    public ResponseEntity<?> getReceiveGift(@RequestParam(value = "id", required = true) Long id,
//                                            @RequestParam(value = "missionId", required = true) Long missionId,
//                                            HttpServletRequest request) {
//        JsonObject jsonObject = new JsonObject();
//        String msisdn = authService.getUserNameFromHttpRequest(request);
//        try {
//            long start = System.currentTimeMillis();
//            // Lấy ngày hiện tại
//            LocalDate currentDate = LocalDate.now();
//            // Định dạng ngày theo chuẩn "yyyy-MM-dd"
//            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
//            String formattedDate = currentDate.format(formatter);
//            jsonObject = missionDetailService.getReceiveGiftInfoV2 (id, URLDecoder.decode(msisdn), missionId, formattedDate);
//            long proc = System.currentTimeMillis() - start;
//            logger.info("Success getReceiveGift| Msisdn: " + msisdn + "; mission_id: " + missionId.toString() + " |ExecuteTime|" + proc);
//        } catch (Exception e) {
//            logger.error("Err getReceiveGift|Msisdn : " + msisdn + "; mission_id: " + missionId.toString() + " |Exception|" + e.getMessage(), e);
//        }
//        logger.info("jsonObject: {};", jsonObject);
//        return ResponseEntity.ok(jsonObject);
//    }
}
