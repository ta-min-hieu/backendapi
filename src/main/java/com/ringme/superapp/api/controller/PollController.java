package com.ringme.superapp.api.controller;

import com.google.common.xml.XmlEscapers;
import com.google.gson.*;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.MucRoomCollection;
import com.ringme.superapp.api.dao.mongo.PollCollection;
import com.ringme.superapp.api.dao.mongo.entity.Poll;
import com.ringme.superapp.api.dao.mongo.entity.PollOption;
import com.ringme.superapp.api.dao.mongo.entity.PollVoter;
import com.ringme.superapp.api.exception.ExpiredException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.exception.RecordNotFoundException;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.*;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.*;

/**
 * Chuc nang bau chon theo nhom cho Superapp
 */
@Controller
@RequestMapping("/poll")
public class PollController {
    private static final Logger logger = LogManager.getLogger(PollController.class);

    private static final String LOGPFIX = "[POLL_CONTROLLER]|";
    @Autowired
    private RSAService rsaService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private PollCollection pollCollection;

    @Autowired
    private MucRoomCollection roomCollection;

    @Autowired
    private RabbitMqUtils rabbitMqUtils;

    @Autowired
    private AppConfig config;

    @Autowired
    private AuthenticationService authService;

    private Gson g;

    public PollController() {
        g = new GsonBuilder().setDateFormat(ReengConstant.DATE_ISO_FORMAT).create();
    }

    @RequestMapping(value = "/v1/create", method = {RequestMethod.POST,
            RequestMethod.PUT}, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> createNewPollV1(HttpServletRequest request,
                                                           @RequestParam("title") String title,
                                                           @RequestParam(value = "description", required = false, defaultValue = "") String description,
                                                           @RequestParam(value = "expireTime", required = false, defaultValue = "") String expireTime,
                                                           @RequestParam(value = "choice", defaultValue = "1", required = false) int choice,
                                                           @RequestParam(value = "groupId") String groupId, //
                                                           @RequestParam(value = "options") String optionJson, //
                                                           @RequestParam(value = "timestamp") long timestamp, //
                                                           @RequestParam(required = false, value = "security") String security) {
        JsonObject json = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|create|START|msisdn=" + msisdn + "|title:" + title + "|description:" + description
                + "|expireTime:" + expireTime + "|choice:" + choice + "|groupId:" + groupId + "options:" + optionJson
                + "|timestamp:" + timestamp + "|security:" + security);
        long start = System.currentTimeMillis();
        try {
            JsonObject rs = checkAuthen(timestamp, security, msisdn, title, description, expireTime, choice, groupId,
                    optionJson);
            if (rs != null)
                return ResponseEntity.ok(rs);

            if (choice < 1)
                choice = 1;

            Date dateExpire = (StringUtils.isNotBlank(expireTime)) ? ReengUtils.toDateISO(expireTime) : null;

            List<String> options = toListOptions(optionJson);

            Poll poll = pollCollection.createNewPoll(msisdn, title, description, dateExpire, choice, groupId, options);

            // Gui tin sang chat server
            pushMessageQueueChat(poll.getGroupId(), msisdn, "create_poll", g.toJson(poll));

            JsonElement je = new JsonParser().parse(g.toJson(poll));
            json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Them moi mau bau chon thanh cong!");

        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|create|ERROR|msisdn=" + msisdn + "|e=" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|create|END|msisdn=" + msisdn + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/create/v2", method = {RequestMethod.POST,
            RequestMethod.PUT}, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> createNewPollV2(
                                                @RequestParam("groupId") String groupId, //
                                                @RequestParam("title") String title, //
                                                @RequestParam("anonymous") int anonymous, //
                                                @RequestParam("enableAddVote") int enableAddVote, //
                                                @RequestParam("expireAt") String expireAt, //
                                                @RequestParam("choice") int choice, //
                                                @RequestParam("options") String optionJson, //
                                                //
                                                @RequestParam("clientType") String clientType, //
                                                @RequestParam("revision") String revision, //
                                                @RequestParam("timestamp") long timestamp, //
                                                @RequestParam(required = false, value = "security") String security, //
                                                HttpServletRequest request) {

        JsonObject json = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|CREATE_V2|START|msisdn=" + msisdn + "|title:" + title + "|expireAt:" + expireAt
                + "|choice:" + choice + "|groupId:" + groupId + "options:" + optionJson + "|timestamp:" + timestamp
                + "|security:" + security);
        long start = System.currentTimeMillis();
        try {
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2(LOGPFIX, request, timestamp, security, msisdn, groupId, title, anonymous,
                        enableAddVote, expireAt, choice, optionJson, clientType, revision);
            }
            if (choice < 1)
                choice = 1;

            List<String> options = toListOptions(optionJson);

            List<PollOption> opts = pollCollection.createNewListOptions(options);

            Poll poll = new Poll();
            poll.setTitle(title);
            poll.setAnonymous(anonymous);
            poll.setEnableAddVote(enableAddVote);
            if (StringUtils.isNotEmpty(expireAt)) {
                long exp = Long.valueOf(expireAt);
                poll.setExpireAt(exp);
                if (exp <= System.currentTimeMillis()) {
                    json = ReengCode.SUCCESSFUL.getOtpJsonObj();
                    json.addProperty("code", 418);
                    json.addProperty("desc", "Expired");
                    logger.error(LOGPFIX + "|CREATE_V2|ERROR|msisdn=" + msisdn + "|expireAt=" + expireAt
                            + "|expire < cureent");
                    return ResponseEntity.ok(json);
                }
            }
            poll.setChoice(choice);
            poll.setCreator(msisdn);
            poll.setCreatedAt(new Date().getTime());
            poll.setGroupId(groupId);
            poll.setOptions(opts);

            pollCollection.createNewPoll(poll);

            // Gui tin sang chat server
            pushMessageQueueChat(poll.getGroupId(), msisdn, "create_poll", g.toJson(poll));

            JsonElement je = new JsonParser().parse(g.toJson(poll));
            json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Them moi mau bau chon thanh cong!");
        } catch (ReengNotAuthorizedException re) {
            logger.error(LOGPFIX + "|CREATE_V2|ERROR|msisdn=" + msisdn + "|title:" + title + "|" + re.getMessage(), re);
            return ResponseEntity.ok(re.getReengCode().getOtpJsonObj());
        } catch (Exception e) {
            json = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOGPFIX + "|CREATE_V2|ERROR|msisdn=" + msisdn + "|" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|CREATE_V2|END|msisdn=" + msisdn + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    /*
     *
     */
    @RequestMapping(value = "/addMore/V2", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> addMoreV2(
                                          @RequestParam("pollId") String pollId, //
                                          @RequestParam("groupId") String groupId, //
                                          //
                                          @RequestParam("options") String optionJson, //
                                          @RequestParam("newOptions") String newOptionJson, //
                                          //
                                          @RequestParam("clientType") String clientType, //
                                          @RequestParam("revision") String revision, //
                                          @RequestParam("timestamp") long timestamp, //
                                          @RequestParam(required = false, value = "security") String security, //
                                          HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|ADD_CHOICE_V2|START|msisdn=" + msisdn + "|pollId:" + pollId + "|groupId:" + groupId
                + "|newOptions:" + newOptionJson + "|timestamp:" + timestamp + "|security:" + security);
        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2(LOGPFIX, request, timestamp, security, msisdn, pollId, groupId, optionJson,
                        newOptionJson, clientType, revision);
            }
            List<String> options = toListOptions(optionJson);
            List<String> newOptions = toListOptions(newOptionJson);

            // todo:add More
            Poll poll = pollCollection.addMoreOptionPoll(pollId, newOptions);

            PollOption poll_;
            for (Iterator iterator = poll.getOptions().iterator(); iterator.hasNext(); ) {
                poll_ = (PollOption) iterator.next();
                if (!newOptions.contains(poll_.getTitle())) {
                    iterator.remove();
                }
            }

            // Gui tin sang chat server
            pushAddVoteMsgQueueChat(poll.getGroupId(), msisdn, g.toJson(poll));

            JsonElement je = new JsonParser().parse(g.toJson(poll));
            json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Cap nhat mau bau chon " + pollId + " thanh cong!");
        } catch (ExpiredException e) {
            json.addProperty("code", 418);
            json.addProperty("desc", "Expired");
        } catch (ReengNotAuthorizedException re) {
            logger.error(LOGPFIX + "|ADD_CHOICE_V2|ERROR|msisdn=" + msisdn + "|" + re.getMessage(), re);
            return ResponseEntity.ok(re.getReengCode().getOtpJsonObj());
        } catch (Exception e) {
            json = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOGPFIX + "|ADD_CHOICE_V2|ERROR|msisdn=" + msisdn + "|" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|ADD_CHOICE_V2|END|msisdn=" + msisdn + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/v1/vote", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> vote(HttpServletRequest request, //
                                                @RequestParam("pollId") String pollId, //
                                                @RequestParam(value = "optionNewIds") String optionNewIdsJson,
                                                @RequestParam(value = "optionOldIds", required = false, defaultValue = "") String optionOldIdsJson, //
                                                @RequestParam(value = "timestamp") long timestamp, //
                                                @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|vote|START|msisdn=" + msisdn + "|pollId:" + pollId + "|optionNewIds" + optionNewIdsJson
                + "|optionOldIds" + optionOldIdsJson + "|timestamp:" + timestamp + "|security:" + security);

        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            JsonObject rs = checkAuthen(timestamp, security, msisdn, pollId, optionNewIdsJson, optionOldIdsJson);
            if (rs != null)
                return ResponseEntity.ok(rs);

            List<String> newOptions = toListOptions(optionNewIdsJson);
            List<String> oldOptions = toListOptions(optionOldIdsJson);

            if (newOptions.isEmpty()) {
                json.addProperty("code", 201);
                json.addProperty("desc", "Khong the bau chon neu khong co lua chon nao!");
            }

            Poll poll = pollCollection.vote(msisdn, pollId, newOptions, oldOptions);

            // Gui tin sang chat server
            pushMessageQueueChat(poll.getGroupId(), msisdn, "send_poll", g.toJson(poll));

            JsonElement je = new JsonParser().parse(g.toJson(poll));
            json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Bau chon thanh cong!");
        } catch (ExpiredException e) {
            json.addProperty("code", 418);
            json.addProperty("desc", "Expired");
        } catch (RecordExistException e) {
            json.addProperty("code", 302);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|vote|ERROR|msisdn=" + msisdn, e);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", "Loi " + e.getMessage());
            logger.info(LOGPFIX + "|vote|ERROR|msisdn=" + msisdn + "|error=" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|vote|END|msisdn=" + msisdn + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/vote/v2", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> voteV2(@RequestParam("pollId") String pollId, //
                                       @RequestParam("optionNewIds") String optionNewIdsJson, //
                                       @RequestParam("optionOldIds") String optionOldIdsJson, //
                                       //
                                       @RequestParam("clientType") String clientType, //
                                       @RequestParam("revision") String revision, //
                                       @RequestParam("timestamp") long timestamp, //
                                       @RequestParam(required = false, value = "security") String security, //
                                       HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(
                LOGPFIX + "|vote|START_V2|msisdn=" + msisdn + "|pollId:" + pollId + "|optionNewIds" + optionNewIdsJson
                        + "|optionOldIds" + optionOldIdsJson + "|timestamp:" + timestamp + "|security:" + security);

        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2(LOGPFIX, request, timestamp, security, msisdn, pollId, optionNewIdsJson,
                        optionOldIdsJson, clientType, revision);
            }

            List<String> newOptions = toListOptions(optionNewIdsJson);
            List<String> oldOptions = toListOptions(optionOldIdsJson);

            if (newOptions.isEmpty()) {
                json.addProperty("code", 201);
                json.addProperty("desc", "Khong the bau chon neu khong co lua chon nao!");
            }

            Poll poll = pollCollection.vote(msisdn, pollId, newOptions, oldOptions);

            // Gui tin sang chat server
            pushMessageQueueChat(poll.getGroupId(), msisdn, "send_poll", g.toJson(poll));

            JsonElement je = new JsonParser().parse(g.toJson(poll));
            json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Bau chon thanh cong!");

        } catch (ExpiredException e) {
            json.addProperty("code", 418);
            json.addProperty("desc", "Expired");
        } catch (RecordExistException e) {
            json.addProperty("code", 302);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|vote|ERROR|msisdn=" + msisdn, e);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", "Loi " + e.getMessage());
            logger.info(LOGPFIX + "|vote|ERROR|msisdn=" + msisdn + "|error=" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|vote|END_V2|msisdn=" + msisdn + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/v1/find/byId", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> getPollByIdV1(HttpServletRequest request,
                                              @RequestParam("pollId") String pollId, @RequestParam(value = "timestamp") long timestamp,
                                              @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|byId|START|msisdn=" + msisdn + "|pollId:" + pollId + "|timestamp:" + timestamp
                + "|security:" + security);
        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            JsonObject rs = checkAuthen(timestamp, security, msisdn, pollId);
            if (rs != null)
                return ResponseEntity.ok(rs);

            Poll poll = pollCollection.getPollById(pollId, true, null);
            JsonElement je = new JsonParser().parse(g.toJson(poll));

            List<PollVoter> msisdnSelecteds = pollCollection.getVotersByPoll(msisdn, pollId, null);
            JsonElement jeSelected = new JsonParser().parse(g.toJson(msisdnSelecteds));

            // Them attribute nhung option ma msisdn nay da chonj vao chi tiet
            // cua poll
            je.getAsJsonObject().add("selected", jeSelected);
            json.add("data", je);

            json.addProperty("code", 200);

        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|byId|ERROR|msisdn=" + msisdn + "|e=" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|byId|END|msisdn=" + msisdn + "|pollId=" + pollId + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/find/byId/v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> getPollByIdV2(@RequestParam("pollId") String pollId, //
                                              //
                                              @RequestParam("clientType") String clientType, //
                                              @RequestParam("revision") String revision, //
                                              @RequestParam("timestamp") long timestamp, //
                                              @RequestParam(required = false, value = "security") String security, //
                                              HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|byId|START|msisdn=" + msisdn + "|pollId:" + pollId + "|timestamp:" + timestamp
                + "|security:" + security);
        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            if (StringUtils.isNotEmpty(security)) {
                authService.checkAuthorizationV2(LOGPFIX, request, timestamp, security, msisdn, pollId, clientType, revision);
            }
            Poll poll = pollCollection.getPollById(pollId, true, null);

            JsonElement je = new JsonParser().parse(g.toJson(poll));

            List<PollVoter> msisdnSelecteds = pollCollection.getVotersByPoll(msisdn, pollId, null);
            JsonElement jeSelected = new JsonParser().parse(g.toJson(msisdnSelecteds));

            // Them attribute nhung option ma msisdn nay da chonj vao chi tiet
            // cua poll
            je.getAsJsonObject().add("selected", jeSelected);
            json.add("data", je);

            json.addProperty("code", 200);

        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|byId|ERROR|msisdn=" + msisdn + "|e=" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|byId|END|msisdn=" + msisdn + "|pollId=" + pollId + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    @RequestMapping(value = "/v1/find/voters/byPoll", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> getVotersByPoll(HttpServletRequest request,
                                                @RequestParam("pollId") String pollId,
                                                @RequestParam(value = "optionIds", required = false, defaultValue = "") String optionIdsJson,
                                                @RequestParam(value = "timestamp") long timestamp, @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|byPoll|START|msisdn=" + msisdn + "|pollId:" + pollId + "|optionIdsJson:" + optionIdsJson
                + "|timestamp:" + timestamp + "|security:" + security);
        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            JsonObject rs = checkAuthen(timestamp, security, msisdn, pollId, optionIdsJson);
            if (rs != null)
                return ResponseEntity.ok(rs);

            List<String> filterOptionIds = toListOptions(optionIdsJson);

            Poll votersByPoll = pollCollection.getVoterByPoll(pollId, true, filterOptionIds);

            JsonElement je = new JsonParser().parse(g.toJson(votersByPoll));
            json.add("data", je);
            json.addProperty("code", 200);
        } catch (RecordNotFoundException e) {
            json.addProperty("code", 404);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|byPoll|ERROR|msisdn=" + msisdn + "|pollId=" + pollId + "|" + e.getMessage(), e);
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "|byPoll|ERROR|msisdn=" + msisdn + "|pollId=" + pollId + "|" + e.getMessage(), e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "|byPoll|END|msisdn=" + msisdn + "|pollId=" + pollId + "|Take: " + (end - start) + "ms");
        return ResponseEntity.ok(json);
    }

    /*
     * Khong dung
     */
    @Deprecated
    @RequestMapping(value = "/v1/delete", method = {RequestMethod.POST,
            RequestMethod.DELETE}, produces = "application/json;charset=utf-8")
    public @ResponseBody ResponseEntity<?> deletePoll(HttpServletRequest request, @RequestParam("pollId") String pollId,
                                           @RequestParam(value = "timestamp") long timestamp, @RequestParam(required = false, value = "security") String security) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        logger.info(LOGPFIX + "|delete|START|msisdn=" + msisdn + "|pollId:" + pollId + "|timestamp:" + timestamp
                + "|security:" + security);
        JsonObject json = new JsonObject();
        long start = System.currentTimeMillis();
        try {

            JsonObject rs = checkAuthen(timestamp, security, msisdn, pollId);
            if (rs != null)
                return ResponseEntity.ok(rs);

            // Poll deletedPoll = pollCollection.removePoll(msisdn, pollId);

            // Gui tin sang chat server
            // pushMessageQueueChat(deletedPoll.getGroupId(), msisdn,
            // "delete_poll", g.toJson(deletedPoll));

            // JsonElement je = new JsonParser().parse(g.toJson(votersByPoll));
            // json.add("data", je);
            json.addProperty("code", 200);
            json.addProperty("desc", "Xoa mau bau chon " + pollId + " thanh cong!");
        } catch (Exception e) {
            json.addProperty("code", 500);
            json.addProperty("desc", e.getMessage());
            logger.info(LOGPFIX + "ERROR /poll/delete msisdn=" + msisdn + "|pollId=" + pollId + " " + e.getMessage(),
                    e);
        }
        long end = System.currentTimeMillis();
        logger.info(LOGPFIX + "END /poll/delete msisdn=" + msisdn + "|pollId=" + pollId + " ||Take: " + (end - start)
                + "ms");
        return ResponseEntity.ok(json);
    }

    /**
     * Parse tu chuoi json sang object option VD:
     * [{\"option\":\"57bad7d00170a687b55ae657\"},
     * {\"option\":\"57bad7d00170a687b55ae658\"}]
     *
     * @param optionJsons
     * @return
     */
    private List<String> toListOptions(String optionJsons) throws Exception {
        try {
            List<String> options = new ArrayList<String>(0);
            if (StringUtils.isNotBlank(optionJsons)) {
                JsonParser jsonParser = new JsonParser();
                JsonElement optionObj = jsonParser.parse(optionJsons);
                JsonArray optionsArr = optionObj.getAsJsonArray();
                for (JsonElement opt : optionsArr) {
                    options.add(opt.getAsString());
                }
            }
            return options;
        } catch (Exception e) {
            logger.error(LOGPFIX + " Parse JSON Error" + optionJsons, e);
            throw e;
        }
    }

    private boolean pushMessageQueueChat(String groupId, String msisdn, String action, String jsonContent)
            throws IOException {

        String roomName = null;
        try {
            roomName = roomCollection.getRoomNameById(groupId);
            roomName = XmlEscapers.xmlContentEscaper().escape(roomName);
        } catch (Exception e) {
            logger.error(LOGPFIX + " pushMessageQueueChat|msisdn=" + msisdn + "|group_id=" + groupId, e);
        }
        String xmlContent = "";
        try {
            xmlContent = String.format(
                    "<message to='%1$s@muc.reeng' from='%2$s@reeng/reeng' timesend='%3$d' id='SERVER_%4$s' type='groupchat' subtype='vote' room='%5$s'><action type = '%6$s' ><![CDATA[%7$s]]></action></message>",
                    groupId, msisdn, new Date().getTime(), ReengUtils.genRandomString(10), roomName, action,
                    jsonContent);

            rabbitMqUtils.sendMessage2Queue139(config.getBackEnd2ClientQueue(), xmlContent);
            return true;
        } catch (Exception e) {
            logger.error(LOGPFIX + " msisdn=" + msisdn + " send Poll Chat " + " " + xmlContent, e);
        }
        return false;
    }

    private void pushAddVoteMsgQueueChat(String groupId, String msisdn, String jsonContent) throws Exception {

        String roomName = roomCollection.getRoomNameById(groupId);
        roomName = XmlEscapers.xmlContentEscaper().escape(roomName);

        StringBuilder sb = new StringBuilder();
        String msgId = "0403000_" + ReengUtils.genRandomString(31);

        sb.append("<message ");
        sb.append("from='" + msisdn + "@reeng/reeng' ");
        sb.append("to='" + groupId + "@muc.reeng' ");
        sb.append("timesend='" + new Date().getTime() + "' ");
        sb.append("type='groupchat' ");
        sb.append("subtype='vote' ");
        sb.append("room='" + roomName + "' ");
        sb.append("id='" + msgId + "' ");

        sb.append(">");
        {
            sb.append("<action type='add_item_poll'>");
            sb.append("<![CDATA[" + jsonContent + "]]></action>");

        }
        sb.append("</message> ");

        rabbitMqUtils.sendMessage2Queue139(config.getBackEnd2ClientQueue(), sb.toString());
    }

    private JsonObject checkAuthen(long timestamp, String security, String msisdn, Object... args) {
        String token = redisService.getUserToken(msisdn);
        StringBuilder sb = new StringBuilder(msisdn);
        for (Object o : args) {
            sb.append(o);
        }
        sb.append(token).append(timestamp);
        String md5String = ReengUtils.encryptMD5(sb.toString());
        if (!rsaService.validate2(msisdn, token, md5String, security)) {
            logger.info(LOGPFIX + " checkAuthen=" + msisdn + " FAILED: ||md5String:" + md5String + " ||token: " + token
                    + " : " + sb);
            return ReengCode.NOT_AUTHORIZED.getOtpJsonObj();
        }

        return null;
    }
}
