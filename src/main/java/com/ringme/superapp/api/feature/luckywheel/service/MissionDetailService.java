package com.ringme.superapp.api.feature.luckywheel.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.feature.luckywheel.dao.LuckyWheelDao;
import com.ringme.superapp.api.feature.luckywheel.dao.MissionDetailDao;
import com.ringme.superapp.api.feature.luckywheel.dao.UserMissionDao;
import com.ringme.superapp.api.feature.luckywheel.dao.model.*;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.web.common.CacheMapKeyName;
import org.apache.kafka.common.protocol.types.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
public class MissionDetailService {
    private static final Logger logger = LogManager.getLogger(MissionDetailService.class);

    @Autowired
    MissionDetailDao dao;

    @Autowired
    MissionService missionService;

    @Autowired
    LuckyWheelDao luckyWheelDao;

    @Autowired
    UserMissionDao userMissionDao;

    @Autowired
    AppConfig appConfig;

    @Autowired
    private TurnsManager turnsManager;

    @Autowired
    MissionLogService missionLogService;

    @Autowired
    private RedisService redisService;

    public JsonObject getListsMissionDetailInfo(String msisdn) {
        JsonObject jsonObject = new JsonObject();
        try {
            // Lấy ngày hiện tại
            LocalDate currentDate = LocalDate.now();
            // Định dạng ngày theo chuẩn "yyyy-MM-dd"
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            String formattedDate = currentDate.format(formatter);

            List<MissionDetail> detailList = dao.getListsMissionDetailInfo(msisdn, formattedDate);
            JsonObject data = new JsonObject();
            JsonArray missionsArray = new JsonArray();

            if (!detailList.isEmpty()) {
                for (MissionDetail missionDetail : detailList) {
                    JsonObject missionObj = new JsonObject();
                    String nameCode = "";
                    String name = "";
                    String description = "";
                    String status = CacheMapKeyName.STATUS_NOT_COMPLETED_TEXT;
                    String button = CacheMapKeyName.BUTTON_NOT_COMPLETED_TEXT;
                    String deeplink = "";
                    int sumSpins = missionDetail.getSumSpins();

                    Mission mission = missionService.getMissionInfo(missionDetail.getMissionId());
                    if (mission != null) {
                        nameCode = mission.getNameCode();
                        name = mission.getName();
                        description = mission.getDescription();
                    }

                    if (missionDetail.getStatus() == CacheMapKeyName.STATUS_COMPLETED) {
                        status = CacheMapKeyName.STATUS_COMPLETED_TEXT;
                        button = CacheMapKeyName.BUTTON_COMPLETED_TEXT;
                    } else if (missionDetail.getStatus() == CacheMapKeyName.STATUS_RECEIVED) {
                        status = CacheMapKeyName.STATUS_RECEIVED_TEXT;
                        button = CacheMapKeyName.BUTTON_RECEIVED_TEXT;
                    }

                    if (mission.getDeeplink() != null) {
                        deeplink = mission.getDeeplink();
                    }

                    // Logic kiểm tra typeMission = 3
                    boolean isDuplicate = false;
                    if (mission.getTypeMission() == 3) {
                        for (int i = 0; i < missionsArray.size(); i++) {
                            JsonObject existingMission = missionsArray.get(i).getAsJsonObject();
                            if (existingMission.get("mission_name_code").getAsString().equals(nameCode)) {
                                // Cộng dồn sum_spins nếu trùng
                                String currentSpins = existingMission.get("mission_value").getAsString();
                                String sumSpinString = currentSpins.split(" ")[0];
                                int sumSpin = Integer.parseInt(sumSpinString);
                                existingMission.addProperty("mission_value", sumSpin + sumSpins + " " + mission.getTypeValueReceived());
                                isDuplicate = true;
                                break;
                            }
                        }
                    }

                    if (!isDuplicate) { // Thêm mới nếu không trùng hoặc typeMission != 3
                        missionObj.addProperty("msisdn", missionDetail.getMsisdn());
                        missionObj.addProperty("mission_id", missionDetail.getMissionId());
                        missionObj.addProperty("mission_name_code", nameCode);
                        missionObj.addProperty("mission_name", name);
                        missionObj.addProperty("mission_description", description);

                        if(mission.getTypeMission() == 3) {
                            missionObj.addProperty("mission_status", CacheMapKeyName.STATUS_RECEIVED_TEXT);
                            missionObj.addProperty("mission_button", CacheMapKeyName.BUTTON_RECEIVED_TEXT);
                            missionObj.addProperty("mission_value", sumSpins + " " + mission.getTypeValueReceived());
                        } else {
                            missionObj.addProperty("mission_status", status);
                            missionObj.addProperty("mission_button", button);
                            missionObj.addProperty("mission_value", mission.getValueReceived() + " " + mission.getTypeValueReceived());
                        }

                        missionObj.addProperty("mission_icon", appConfig.getCdnDomainUrl() + mission.getIcon());
                        missionObj.addProperty("deeplink", deeplink);
                        missionsArray.add(missionObj); // Add each mission to the array
                    }

                }
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("message", "success");
            jsonObject.add("data", missionsArray);
        } catch (Exception e) {
            logger.info("Exception: ", e);

            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "error");
            jsonObject.add("data", null);
        }
        return jsonObject;
    }

    public JsonObject getReceiveGiftInfo(String msisdn, Long missionId, String date) {
        JsonObject jsonObject = new JsonObject();
        try {
            if (notYetReceived(msisdn, String.valueOf(missionId))) {
                MissionDetail missionDetail = dao.getMissionDetailInfo(msisdn, missionId, date);
                if (missionDetail.getStatus() == CacheMapKeyName.STATUS_COMPLETED) {
                    Integer check = dao.updateMissionDetailInfo(msisdn, missionId, CacheMapKeyName.STATUS_RECEIVED);

                    if (check == -1) {
                        logger.info("Error 106: ");
                        jsonObject.addProperty("code", 404);
                        jsonObject.addProperty("message", "error");
                    } else {
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "success");

                        // Thực hiện phần xử lý còn lại bất đồng bộ
                        CompletableFuture.runAsync(() -> {
                            try {
                                LuckyWheelInfo luckyWheelInfo1 = luckyWheelDao.getLuckyWheelInfoMsisdn(msisdn);

                                if (luckyWheelInfo1 == null) {
                                    // Tạo mới LuckyWheelInfo
                                    LuckyWheelInfo wheelInfo = new LuckyWheelInfo();
                                    wheelInfo.setTurnFree(0);
                                    wheelInfo.setTurnExtra(0);
                                    wheelInfo.setTurnPaid(0);
                                    wheelInfo.setQuotaTask(0);
                                    luckyWheelDao.insertLuckyWheelInfo(msisdn, wheelInfo);
                                }

                                Mission mission = missionService.getMissionInfo(missionId);
                                UserMission userMission = userMissionDao.getUserMissionInfo(msisdn);

                                // Cập nhật lượt quay của người dùng
                                userMissionDao.updateTurnFreeUserMissionInfo(msisdn, userMission.getValue() + mission.getValueReceived());

                                // Thêm vào lượt quay miễn phí
                                if (missionId == 1) {
                                    // nếu nhiệm vụ login -> chỉ cộng turn free
                                    turnsManager.incrementTurnFree(msisdn, mission.getValueReceived());
                                } else {
                                    turnsManager.incrementTurnExtra(msisdn, mission.getValueReceived());
                                }

                            } catch (Exception e) {
                                logger.error("Error in async process: ", e);
                            }
                        });
                    }
                } else {
                    jsonObject.addProperty("code", 404);
                    jsonObject.addProperty("message", "error");
                }
            } else {
                jsonObject.addProperty("code", 404);
                jsonObject.addProperty("message", "error");
            }
        } catch (Exception e) {
            logger.info("Error 141: ", e);
            logger.info("Exception: ", e);

            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "error");
        }
        return jsonObject;
    }

    public void checkMissionDetail(String msisdn) {
        try {
            //Lấy danh sách tất cả các loại nhiệm vụ
            List<Mission> list = missionService.getListMission();

            //Lấy danh sách mission detail
            // Lấy ngày hiện tại
            LocalDate currentDate = LocalDate.now();
            // Lấy ngày trước ngày hiện tại
            LocalDate previousDate = currentDate.minusDays(1);
            // Định dạng ngày theo chuẩn "yyyy-MM-dd"
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            String formattedCurrentDate = currentDate.format(formatter);
            String formattedPreviousDate = previousDate.format(formatter);

            List<MissionDetail> detailList = dao.getListsMissionDetailInfo(msisdn, formattedCurrentDate);
            List<MissionDetail> detailListPrevious = dao.listsMissionDetailInfo(msisdn);

            if (detailListPrevious.isEmpty() && detailList.isEmpty()) {
                for (Mission mission : list) {
                    int check = createMissionDetail(mission, msisdn, mission.getNameCode());
                    if (check == -1) {
                        logger.warn("Error create Mission detail!");
                    }
                }
            } else {
                List<String> listNameCodeMissionDetail = new ArrayList<>();
                for (MissionDetail detail : detailList) {
                    Mission mission = missionService.getMissionInfo(detail.getMissionId());
                    listNameCodeMissionDetail.add(mission.getNameCode());
                }

                for (Mission mission : list) {
                    if (mission.getTypeMission().equals(CacheMapKeyName.DAILY_QUEST_TYPE)
                            || mission.getTypeMission().equals(CacheMapKeyName.MANY_TIME_TYPE)) {
                        String missionCode = mission.getNameCode();
                        if (listNameCodeMissionDetail.contains(missionCode)) {
                            // Tìm kiếm MissionDetail theo missionCode
                            for (MissionDetail detail : detailList) {
                                Mission mission2 = missionService.getMissionInfo(detail.getMissionId());
                                if (mission2.getNameCode().equals(missionCode)) {
                                    // Kiểm tra xem nhiệm vụ có đúng ngày không
                                    logger.info("detail.getDate(): {}; new Date: {};", detail.getDate(), new Date());
                                    if (!isSameDay(detail.getDate(), new Date())) {
                                        int check = createMissionDetail(mission, msisdn, missionCode);
                                        if (check == -1) {
                                            logger.warn("Error create Mission detail!");
                                        }

                                    }
                                }
                            }
                        } else {
                            // Nếu chưa tồn tại, tạo mới mission detail
                            int check = createMissionDetail(mission, msisdn, missionCode);
                            if (check == -1) {
                                logger.warn("Error create Mission detail!");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
    }

    // Kiểm tra nếu hai ngày là cùng một ngày
    private boolean isSameDay(Date date1, Date date2) {
        Calendar cal1 = Calendar.getInstance();
        Calendar cal2 = Calendar.getInstance();

        // Đặt thời gian của cả hai lịch về 00:00:00
        cal1.setTime(date1);
        cal2.setTime(date2);

        cal1.set(Calendar.HOUR_OF_DAY, 0);
        cal1.set(Calendar.MINUTE, 0);
        cal1.set(Calendar.SECOND, 0);
        cal1.set(Calendar.MILLISECOND, 0);

        cal2.set(Calendar.HOUR_OF_DAY, 0);
        cal2.set(Calendar.MINUTE, 0);
        cal2.set(Calendar.SECOND, 0);
        cal2.set(Calendar.MILLISECOND, 0);

        logger.info("return: {};", cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH));

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH);
    }

    public int createMissionDetail(Mission mission, String msisdn, String missionCode) {
        try {
            MissionDetail newDetail = new MissionDetail();
            newDetail.setMsisdn(msisdn);
            newDetail.setMissionId(mission.getId());
            newDetail.setTimeOfExecution(mission.getTimeToAchieve());
            newDetail.setTimeAchieved(0);
            newDetail.setStatus(CacheMapKeyName.STATUS_NOT_COMPLETED); // Trạng thái ban đầu
            newDetail.setDate(new Date());
            return dao.insertMissionDetail(newDetail);
        } catch (Exception e) {
            logger.info("Exception: ", e);
        }
        return -1;
    }

    public void loginApp(String msisdn) {
        // Khi vào màn detail nhiệm vụ hằng ngày coi như thực hiện nhiệm vụ login app thành công

        // Lấy ngày hiện tại
        LocalDate currentDate = LocalDate.now();
        // Định dạng ngày theo chuẩn "yyyy-MM-dd"
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String formattedCurrentDate = currentDate.format(formatter);

        List<MissionDetail> detailList = dao.getListsMissionDetailInfo(msisdn, formattedCurrentDate);
        MissionDetail missionDetail = getMissionByCode(detailList, "EVENT_OPEN_APP");

        if (missionDetail != null) {
            //Cập nhật nhiệm vụ đăng nhập hằng ngày thành công
            int check = dao.updateMissionDetailInfoV2(msisdn, missionDetail.getMissionId(), CacheMapKeyName.STATUS_COMPLETED, formattedCurrentDate);
            if (check == -1) {
                logger.warn("Error update mission detail msisdn by user {} date {} !", msisdn, formattedCurrentDate);
            } else {
                logger.info("Success update mission detail msisdn by user {} date {} !", msisdn, formattedCurrentDate);
            }
        } else {
            logger.warn("Can't search mission detail EVENT_OPEN_APP by user msisdn: {}", msisdn);
        }
    }

    public MissionDetail getMissionByCode(List<MissionDetail> detailList, String missionCode) {
        // Sử dụng Stream để tìm mission có missionCode = "ABC"
        Optional<MissionDetail> result = detailList.stream()
                .filter(missionDetail -> missionCode.equals(nameCodeMission(missionDetail.getMissionId())))
                .findFirst();

        // Kiểm tra nếu tìm thấy mission, nếu không trả về null hoặc giá trị mặc định
        return result.orElse(null);
    }

    public String nameCodeMission(Long id) {
        Mission mission = missionService.getMissionInfo(id);
        return mission.getNameCode();
    }


    public void writeLogToDetail(String msisdn) {
        try {
            // Lấy ngày hiện tại
            LocalDate currentDate = LocalDate.now();
            // Định dạng ngày theo chuẩn "yyyy-MM-dd"
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            String formattedDate = currentDate.format(formatter);

            List<MissionLog> list = missionLogService.getListLogInfo(msisdn, formattedDate);
            List<MissionDetail> list1 = dao.getListsMissionDetailInfo(msisdn, formattedDate);

            List<Long> listId = new ArrayList<>();
            for (MissionLog log : list) {
                listId.add(log.getMissionId());
            }

            for (MissionDetail missionDetail : list1) {
                if (listId.contains(missionDetail.getMissionId()) && missionDetail.getStatus() == CacheMapKeyName.STATUS_NOT_COMPLETED) {
                    int check = dao.updateMissionDetailInfoV2(msisdn, missionDetail.getMissionId(), CacheMapKeyName.STATUS_COMPLETED, formattedDate);
                    if (check == -1) {
                        logger.warn("Update mission detail ERR: user: {}; event mission id: {};", msisdn, missionDetail.getMissionId());
                    }
                    logger.info("Update mission detail COMPLETED: user: {}; event mission id: {};", msisdn, missionDetail.getMissionId());
                }
            }
        } catch (Exception e) {

        }
    }

    private boolean notYetReceived(String msisdn, String missionId) {
        try {
            String key = "lw:receive-mission:" + msisdn + ":" + missionId;
            long i = redisService.getRedisUICluster().opsForValue().increment(key, 1l);
            if (i == 1) {
                redisService.getRedisUICluster().expire(key, 5, TimeUnit.SECONDS);
                return true;
            } else {
                logger.warn("notYetReceived|Msisdn|" + msisdn + "|MissionId|" + missionId + "|Check click|" + i);
            }
        } catch (Exception e) {
            logger.error("notYetReceived|Msisdn|" + msisdn + "|MissionId|" + missionId + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public JsonObject getReceiveGiftInfoV2 (Long id, String msisdn, Long missionId, String date) {
        JsonObject jsonObject = new JsonObject();
        try {
            //Kiểm tra Log này đã được tạo chưa
            List<MissionLog> missionLog = missionLogService.getListLogInfoV2 (id, msisdn, missionId, date);

            if (!missionLog.isEmpty()) {
                // Thực hiện phần xử lý còn lại bất đồng bộ
                CompletableFuture.runAsync(() -> {
                    try {
                        LuckyWheelInfo luckyWheelInfo1 = luckyWheelDao.getLuckyWheelInfoMsisdn(msisdn);

                        if (luckyWheelInfo1 == null) {
                            // Tạo mới LuckyWheelInfo
                            LuckyWheelInfo wheelInfo = new LuckyWheelInfo();
                            wheelInfo.setTurnFree(0);
                            wheelInfo.setTurnExtra(0);
                            wheelInfo.setTurnPaid(0);
                            wheelInfo.setQuotaTask(0);
                            luckyWheelDao.insertLuckyWheelInfo(msisdn, wheelInfo);
                        }

                        Mission mission = missionService.getMissionInfo(missionId);
                        UserMission userMission = userMissionDao.getUserMissionInfo(msisdn);

                        // Cập nhật lượt quay của người dùng
                        userMissionDao.updateTurnFreeUserMissionInfo(msisdn, userMission.getValue() + mission.getValueReceived());

                        // Thêm vào lượt quay miễn phí
                        if (missionId == 1) {
                            // nếu nhiệm vụ login -> chỉ cộng turn free
                            turnsManager.incrementTurnFree(msisdn, mission.getValueReceived());
                        } else {
                            turnsManager.incrementTurnExtra(msisdn, mission.getValueReceived());
                        }

                        //Lấy Lấy Mission
                        Mission mission1 = missionService.getMissionInfo(missionId);

                        //Cộng dồn vào mission detail
                        dao.countSpinsInfoV2 (msisdn, missionId, date, mission1.getValueReceived());

                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", "success");
                    } catch (Exception e) {
                        logger.error("Error in async process: ", e);
                    }
                });
            }
        } catch (Exception e) {
            logger.info("Error 141: ", e);
            logger.info("Exception: ", e);

            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "error");
        }
        return jsonObject;
    }
}
