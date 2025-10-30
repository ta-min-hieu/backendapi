package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.dao.mongo.InvitationSmsCollection;
import com.ringme.superapp.api.dao.mongo.entity.Invitationsms;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.feature.luckywheel.MessageService;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * @author nhungnt19
 */
@RequestMapping("")
@Controller
public class InviteController {

    private static final Logger logger = LogManager.getLogger(InviteController.class);
    private final String PREFIX = "[INVITE_SMS]";
    @Autowired
    private UsersDao userDao;

    @Autowired
    private InvitationSmsCollection invitationDao;

    @Autowired
    private AuthenticationService authService;
    @Autowired
    private MessageService messageService;
    @Autowired
    private ErrorUtils errorUtils;


    @RequestMapping(value = "/invitation/getInvitation/v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> getInvitationV2(
                                             @RequestParam("startDate") String startDate,
                                             @RequestParam("endDate") String endDate,
                                             @RequestParam("size") int size,
                                             @RequestParam("page") int page,
                                             HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            logger.info("getInvitationV2|Msisdn|" + msisdn + "|StartDate|" + startDate + "|EndDate|" + endDate + "|Page|" + page + "|Size|" + size + "|START");
            List<Invitationsms> list = invitationDao.getListInvitationV2(msisdn, size, page, startDate, endDate);
            if (list.size() > 0) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "success");
                JsonElement element = new Gson().toJsonTree(list);
                jsonObject.add("data", element);
            } else {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "empty");
                jsonObject.add("data", null);
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getInvitationV2|Msisdn|" + msisdn + "|StartDate|" + startDate + "|EndDate|" + endDate + "|Page|" + page + "|Size|" + size + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getInvitationV2|Exception|" + e.getMessage(), e);
        }
//        result = jsonObject.toString();
        return ResponseEntity.ok(jsonObject);
    }




    @RequestMapping(value = "/invitation/sendInviteSms/v2", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> inviteUserV2(
                                          @RequestParam("receivers") String receivers,
                                          @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                          HttpServletRequest request){
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String prefix_ = PREFIX + "|V2|msisdn=" + msisdn;
        logger.info(prefix_ + "|receivers=" + receivers);
        try {

            msisdn = formatMsisdn(msisdn);
            if (msisdn == null) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("code", 205);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "205_INV", lang));
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "205_INV", lang));
                return ResponseEntity.ok(jsonObject);
            }
            long start = System.currentTimeMillis();
            if (!ReengUtils.isPhoneNumberNational(msisdn) || StringUtils.isEmpty(receivers)) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "201_IN", lang));
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "201_IN", lang));
                return ResponseEntity.ok(jsonObject);
            }
//        authService.checkAuthorizationV2(prefix_, httpServletRequest, timestamp, security, msisdn, receivers, clientType, revision);
            JsonObject result = new JsonObject();
            JsonArray r = new Gson().fromJson(receivers, JsonArray.class);
            List<String> strList = new ArrayList();
            if (r.size() > 0) {
                r.forEach(E -> {
                    strList.add(formatMsisdn(E.getAsJsonPrimitive().getAsString()));
                });
                result = sendInviteSmsV1(msisdn, strList, lang);
            } else {
                return ResponseEntity.ok(ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj());
            }

            logger.info(prefix_ + "|ExecuteTime: " + (System.currentTimeMillis() - start));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.info(prefix_ + "|receivers=" + receivers + "|Exception|" + e.getMessage(), e);
            return ResponseEntity.ok(ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj());
        }
    }


    @RequestMapping(value = "/invitation/sendInviteSms/v3", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public ResponseEntity<?> inviteUserV3(
                                          @RequestParam("receivers") String receivers, //
                                          //
                                          @RequestParam("clientType") String clientType, //
                                          @RequestParam("revision") String revision, //
                                          @RequestParam("timestamp") long timestamp, //
                                          @RequestParam(required = false, value = "security") String security, //
                                          @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                          HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        String prefix_ = PREFIX + "|V3|msisdn=" + msisdn;
        JsonObject result = new JsonObject();
        try {
            logger.info(prefix_ + "|receivers=" + receivers);


            long start = System.currentTimeMillis();
            if (StringUtils.isEmpty(receivers)) { //!ReengUtils.isPhoneNumberNational(msisdn) ||
                return ResponseEntity.ok(ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj());
            }
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2(prefix_, request, timestamp, security, msisdn, receivers, clientType, revision);
            }
            JsonArray r = new Gson().fromJson(receivers, JsonArray.class);
            List strList = new ArrayList();
            if (r.size() > 0) {
                r.forEach(E -> {
                    strList.add(E.getAsJsonPrimitive().getAsString());
                });
                result = sendInviteSmsV1(msisdn, strList, lang);
            } else {
                return ResponseEntity.ok(ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj());
            }

            logger.info(prefix_ + "|ExecuteTime: " + (System.currentTimeMillis() - start));

        } catch (Exception e) {
            logger.error("[INVITE SMS V1] inviteUser Error ", e);
            return ResponseEntity.ok(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
        return ResponseEntity.ok(result);
    }



    private JsonObject sendInviteSmsV1(String msisdn, List<String> lsValid, String lang) {
        String result = "";
        JsonObject jsonObject = new JsonObject();
        try {
            logger.info("sendInviteSmsV1|Msisdn|" + msisdn + "|List|" + lsValid);
            // get list msisdn invited
            if (lsValid.size() > 0) {
                if (msisdn.equals(lsValid.get(0))) {
                    // không mời chính mình
                    jsonObject.addProperty("code", 201);
                    jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "201_INV", lang));
                    jsonObject.addProperty("from", msisdn);
                    jsonObject.add("receivers", new JsonArray());
                    jsonObject.add("installed", new JsonArray());
                    jsonObject.add("invited", new JsonArray());
                    return jsonObject;
                }
                // check null invitee
                if (lsValid.get(0) == null) {
                    // không mời chính mình
                    jsonObject.addProperty("code", 206);
                    jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "206_INV", lang));
                    jsonObject.addProperty("from", msisdn);
                    jsonObject.add("receivers", new JsonArray());
                    jsonObject.add("installed", new JsonArray());
                    jsonObject.add("invited", new JsonArray());
                    return jsonObject;
                }
            }
            List<Invitationsms> listInvited = invitationDao.getListInvited(msisdn, lsValid);
            HashMap<String, Invitationsms> mapInvited = convertToMap(listInvited);
            List<String> invited = new ArrayList<>();
            for (Invitationsms s : listInvited) {
                invited.add(s.getTo());
            }
            logger.info("sendInviteSmsV1|Msisdn|" + msisdn + "|Invited|" + invited);
            // get list msisdn not invited
            lsValid = filterValidReceivers(mapInvited, lsValid);
//             get list msisdn active or registered
            List<String> lsUser = userDao.getListActiveMsisdn(lsValid);
            if (lsUser.size() > 0) {
                // đã cài app rồi
                jsonObject.addProperty("code", 202);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "202_INV", lang));
                jsonObject.addProperty("from", msisdn);
                jsonObject.add("receivers", new Gson().toJsonTree(lsValid));
                jsonObject.add("installed", new Gson().toJsonTree(lsUser));
                jsonObject.add("invited", new Gson().toJsonTree(invited));
                return jsonObject;
            }
            if (listInvited.size() > 0) {
                // đã mời số này rồi
                jsonObject.addProperty("code", 204);
                jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "204_INV", lang));
                jsonObject.addProperty("from", msisdn);
                jsonObject.add("receivers", new Gson().toJsonTree(lsValid));
                jsonObject.add("installed", new Gson().toJsonTree(lsUser));
                jsonObject.add("invited", new Gson().toJsonTree(invited));
                return jsonObject;
            }
            lsValid.removeAll(lsUser);
            if (lsValid.size() > 0) {
                for (String s : lsValid) {
                    int is_save = invitationDao.saveInvite(msisdn, s);
                    logger.info("sendInviteSmsV1|Msisdn|" + msisdn + "|Receiver|" + s + "|Is save|" + is_save);
                    if (is_save == 1) {
                        String sms_content = errorUtils.getErrorDesc("sms.invite", "rn");
                        sms_content = sms_content.replace("_MSISDN_", msisdn);
                        logger.info("sendInviteSmsV1|Msisdn|" + msisdn + "|Receiver|" + s + "|Content|" + sms_content);
                        messageService.sentSMS(s, sms_content);
                        // mời thành công
                        jsonObject.addProperty("code", 200);
                        jsonObject.addProperty("message", errorUtils.getErrorDesc("200_INV", lang));
                        jsonObject.addProperty("from", msisdn);
                        jsonObject.add("receivers", new Gson().toJsonTree(lsValid));
                        jsonObject.add("installed", new Gson().toJsonTree(lsUser));
                        jsonObject.add("invited", new Gson().toJsonTree(invited));
                    } else if (is_save == 3) {
                        // mời bởi ng khác
                        jsonObject.addProperty("code", 203);
                        jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "203_INV", lang));
                        jsonObject.addProperty("from", msisdn);
                        jsonObject.add("receivers", new Gson().toJsonTree(lsValid));
                        jsonObject.add("installed", new Gson().toJsonTree(lsUser));
                        jsonObject.add("invited", new Gson().toJsonTree(invited));
                    }
                }

            }
        } catch (Exception e) {
            logger.error("sendInviteSmsV1|Msisdn|" + msisdn + "|List|" + lsValid + "|Exception|" + e.getMessage(), e);
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 999);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
            jsonObject.addProperty("from", msisdn);
            jsonObject.add("receivers", new JsonArray());
            jsonObject.add("installed", new JsonArray());
            jsonObject.add("invited", new JsonArray());
        }
//        result = jsonObject.toString();
        return jsonObject;
    }

    private List<String> filterValidReceivers(HashMap mapInvited, List<String> lsReceicers) {
        List<String> list = new ArrayList<String>();

        for (String msidnTo : lsReceicers) {
            if (!mapInvited.containsKey(msidnTo)) {
                list.add(msidnTo);
            }
        }
        return list;
    }



    private HashMap<String, Invitationsms> convertToMap(List<Invitationsms> listInvited) {
        HashMap<String, Invitationsms> map = new HashMap<String, Invitationsms>();

        for (Invitationsms invitation : listInvited) {
            map.put(invitation.getTo(), invitation);
        }
        return map;
    }

    @GetMapping("/invitation/getGift")
    @ResponseBody
    public ResponseEntity<?> getInvitationGift(
                                               @RequestParam("inviter") String inviter,
                                               @RequestParam(value = "language", required = false, defaultValue = "rn") String lang,
                                               HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);

        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            logger.info("getInvitationGift|Msisdn|" + msisdn + "|Inviter|" + inviter + "|START|");
            msisdn = formatMsisdn(msisdn);
            if (msisdn == null) {
                jsonObject.addProperty("code", 205);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "205_INV", lang));
                return ResponseEntity.ok(jsonObject);
            }
            inviter = formatMsisdn(inviter);
            if (inviter == null) {
                jsonObject.addProperty("code", 206);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "206_INV", lang));
                return ResponseEntity.ok(jsonObject);
            }
            if (msisdn.equals(inviter)) {
                jsonObject.addProperty("code", 201);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "201_INV", lang));
                return ResponseEntity.ok(jsonObject);
            }
            long user_created_time = userDao.getCreatedTime(msisdn);
            if (user_created_time < 0) {
                jsonObject.addProperty("code", 205);
                jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", "205_INV", lang));
                return ResponseEntity.ok(jsonObject);
            } else {
                if (start - user_created_time > 86400000) { // 24h
                    jsonObject.addProperty("code", 207);
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                    return ResponseEntity.ok(jsonObject);
                }
            }
            int result = invitationDao.saveInviteGift(msisdn, inviter);
            switch (result) {
                case 0:
                    jsonObject.addProperty("code", 201);
                    // save fail
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                    break;
                case 1:
                    // send oa
                    jsonObject.addProperty("code", 200);
                    // success
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("200_Invite", lang));
                    break;
                case 2:
                    jsonObject.addProperty("code", 202);
                    // duplicate
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("202_Invite", lang));
                    break;
                case 3:
                    jsonObject.addProperty("code", 203);
                    // other invited
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("203_Invite", lang));
                    break;
                default:
                    jsonObject.addProperty("code", 204);
                    // internal error
                    jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
                    break;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getInvitationGift|Msisdn|" + msisdn + "|Inviter|" + inviter + "|" + result + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getInvitationGift|Msisdn|" + msisdn + "|Inviter|" + inviter + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "exception");
        }
        return ResponseEntity.ok(jsonObject);
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("257")) {
            msisdn = "+" + msisdn;
        } else if (msisdn.length() == 8) {
            msisdn = "+257" + msisdn;
        }
        String regex = "^\\+257\\d{8}$";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(msisdn);
        if (matcher.matches()) {
            return msisdn;
        } else {
            return null;
        }
    }

}
