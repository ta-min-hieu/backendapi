package com.ringme.superapp.api.controller;

import com.google.gson.*;
import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.hbase.ContactsHelper;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.Contact;
import com.ringme.superapp.api.dao.mongo.entity.ContactMember;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.AuthenResult;
import com.ringme.superapp.api.dto.JsonSms;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.helper.ContactTask;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.RSAService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.task.EventConfigTask;
import com.ringme.superapp.api.task.SyncTaskHelper;
import com.ringme.superapp.api.utils.*;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.math.NumberUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.*;

@RequestMapping("/contact")
@Controller
public class ContactController {

    private static final Logger logger = LogManager.getLogger(ContactController.class);

    @Autowired
    private AuthenticationService authService;
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RSAService rsaService;
    @Autowired
    private ContactsHelper contactHelper;
    @Autowired
    private UserInfoCollection userInfoCollection;


    private void convertNum_detect(SortedSet<String> contactSet, Map<String, String> contactsMap, String cmsisdn) {
        if (cmsisdn.startsWith("0")) {
//			if (cmsisdn.matches(ReengUtils.getRegxNewNumber())
//					&& !cmsisdn.matches(config.getNewChangedLeadingDigits())) {
//				// thuoc dai chuyen doi (03xx) nhung khong thuoc dai vien thong
//				// ho tro
//			} else {
            String otherContact = ReengUtils.convertNumber(cmsisdn);
            if (!otherContact.equals(cmsisdn)) {
                contactSet.add(otherContact);
                contactsMap.put(ReengUtils.getNumberWithoutLeadingDigit(cmsisdn), cmsisdn);
            }
//			}
        }

    }

    /**
     * cap nhat danh sach contact cho client 06-03-2019. NANG CAP SUPPORT
     * DESKTOP
     *
     * @param msisdn
     * @param contacts
     * @param clientType
     * @param revision
     * @param desktop
     * @param timeStamp
     * @param dataEncrypt
     * @return
     */
    @RequestMapping(value = "/setContact/v3", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject setContactV3(@RequestParam("contacts") String contacts, //
                                   @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                                   @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                   @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                   @RequestParam("timestamp") Long timeStamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest httpServletRequest) {
        String msisdn = Helper.getCurrentUsername();

        String debugInfo = "[SETCONTACT_V3]|Req_msisdn=" + msisdn + "|reqTime=" + timeStamp
                + "|" + dataEncrypt;
        logger.info(debugInfo);
        long startTime = System.currentTimeMillis();
        JsonParser jsonParser = new JsonParser();
        JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);
        if (jsonArray == null || jsonArray.size() == 0 || !ReengUtils.isPhoneNumberNational(msisdn)) {
            logger.error(debugInfo);
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }
        String tokenClient = authService.getTokenFromHttpRequest(httpServletRequest);

//            if (StringUtils.isNotEmpty(dataEncrypt)) {
//                AuthenResult ars = authService.checkAuthorizationV2("SETCONTACT_V3", httpServletRequest, timeStamp, dataEncrypt, msisdn,
//                        contacts, clientType, revision, desktop);
//
//                tokenClient = ars.getClientToken();
//            }

        // parse list contact from input
        SortedSet<String> msisdnSet = new TreeSet<String>();
        ArrayList<ContactMember> members = new ArrayList<ContactMember>();
        Map<String, String> contactsName = new HashMap<>();
        Map<String, String> contactsMap = new HashMap<>();
        for (int i = 0; i < jsonArray.size(); i++) {
            String cname;
            JsonObject jsonObject = (JsonObject) jsonArray.get(i);
            String cmsisdn = ReengUtils
                    .formatTel2AccountId(jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString());
            try {
                cname = jsonObject.get(ReengConstant.CONTACT_NAME).getAsString();
            } catch (Exception ex) {
                cname = cmsisdn;
                logger.error(debugInfo);
                logger.error("setContact: subscriber = " + msisdn + ", contact_msisdn = " + cmsisdn, ex);
            }
            members.add(new ContactMember(cname, cmsisdn));
            contactsName.put(cmsisdn, cname);
            msisdnSet.add(cmsisdn);

        }

        Contact subContact = new Contact(msisdn);
        subContact.setContacts(members);

        // 2018-10-06: MNP - get from Mongo
        // List<User> mochaUserList =
        // mysqlUserDao.getListUserInfo(contactSet);
        //

        List<User> mochaUserList = userInfoCollection.getListUserinfo(new ArrayList<String>(msisdnSet));


//            List<String> listAll = new ArrayList<String>(msisdnSet);
//            for (User user : mochaUserList) {
//                if (user.getUsername().startsWith("0")) {
//                    listAll.remove(user.getUsername());
//                }
//            }

        //convertNum_matching(contactsMap, mochaUserList);

        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());
        JsonArray mochaUserJsonArray = convert2JsonArray(mochaUserList);
        rsJson.add(ReengConstant.CONTACTS, mochaUserJsonArray);

        //logger.info("|SETCONTACT_V3|" + rsJson);
        ContactTask ctask = new ContactTask(context, ReengConstant.CONTACT_ACTION_SET, subContact, mochaUserList,
                contactsName);
        SyncTaskHelper.getInstance().executeTask(ctask);
        //
        String ret = XXTea.encryptToBase64String(rsJson.toString(), tokenClient);
        rsJson = new JsonObject();
        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);

        /* SEND NOTIFY TO OTHER PLATFORM UPDATE CONTACTS */
        sendEventConfig(msisdn, clientType, desktop);

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info("[SETCONTACT_V3]|SUCCESS|" + msisdn + "|ExecuteTime=" + time);

        return rsJson;


    }



    /**
     *
     * @param msisdn
     * @param contacts
     * @param clientType
     * @param revision
     * @param desktop
     * @param timeStamp
     * @param dataEncrypt
     * @return
     */
    @RequestMapping(value = "/addContact/v3", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject addContactV3(@RequestParam("contacts") String contacts, //
                                   @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                                   @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                   @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                   @RequestParam("timestamp") Long timeStamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest httpServletRequest) {
        String msisdn = Helper.getCurrentUsername();
        //logger.info("[ADDCONTACTV3]|req_msisdn=" + msisdn + "|timeStamp" + timeStamp + "|desktop|" + desktop + "|Contacts|" + contacts);
        String debugInfo = "[REQ] msisdn: " + msisdn + ", contacts: " + contacts + ",timeStamp: " + timeStamp + ", dataEncrypt" + dataEncrypt;
        long startTime = System.currentTimeMillis();

        JsonParser jsonParser = new JsonParser();
        JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);
        if (jsonArray == null || jsonArray.size() == 0 || !ReengUtils.isPhoneNumberNational(msisdn)) {
            logger.error(debugInfo);
            logger.error("[ADDCONTACTV3]|req_msisdn=" + msisdn + "|BAD_REQUEST_ERROR");
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }

        String tokenClient = authService.getTokenFromHttpRequest(httpServletRequest);
        SortedSet<String> contactSet = new TreeSet<String>();
        ArrayList<ContactMember> members = new ArrayList<ContactMember>();
        Map<String, String> contactsName = new HashMap<>();
        Map<String, String> contactsMap = new HashMap<>();

        for (int i = 0; i < jsonArray.size(); i++) {
            String cname;
            JsonObject jsonObject = (JsonObject) jsonArray.get(i);
            String cmsisdn = ReengUtils
                    .formatTel2AccountId(jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString());
            try {
                cname = jsonObject.get(ReengConstant.CONTACT_NAME).getAsString();
            } catch (Exception ex) {
                cname = cmsisdn;
                logger.error(debugInfo);
                logger.error("[ADDCONTACTV3]|req_msisdn=" + msisdn + "|subscriber = " + msisdn
                        + ", contact_msisdn = " + cmsisdn + "|" + ex.getMessage(), ex);
            }
            members.add(new ContactMember(cname, cmsisdn));
            contactsName.put(cmsisdn, cname);
            contactSet.add(cmsisdn);

        }

        Contact myContact = new Contact(msisdn);
        myContact.setContacts(members);

        // 2018-10-06: MNP - get from Mongo
        // List<User> mochaUserList =
        // mysqlUserDao.getListUserInfo(contactSet);
        //

        List<User> usersInNoSQLDB = userInfoCollection.getListUserinfo(new ArrayList<>(contactSet));
        // MNP
        List<String> listAll = new ArrayList<String>(contactSet);
        for (User user : usersInNoSQLDB) {
            listAll.remove(user.getUsername());
            if (user.getUsername().startsWith("0")) {
                listAll.remove(ReengUtils.convertNumber(user.getUsername()));
            }
        }

        JsonArray ctArray = convert2JsonArray(usersInNoSQLDB);

        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());

        rsJson.add(ReengConstant.CONTACTS, ctArray);

        ContactTask ctask = new ContactTask(context, ReengConstant.CONTACT_ACTION_ADD, myContact, usersInNoSQLDB,
                contactsName);
        SyncTaskHelper.getInstance().executeTask(ctask);

        /* SEND NOTIFY TO OTHER PLATFORM UPDATE CONTACTS */
        sendEventConfig(msisdn, clientType, desktop);

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info(msisdn + ", size of contact: " + jsonArray.size() + ", ExecuteTime: " + time);
        //
        String ret = XXTea.encryptToBase64String(rsJson.toString(), tokenClient);
        rsJson = new JsonObject();
        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);
        return rsJson;

    }

    @RequestMapping(value = "/removeContact/v2", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject removeContact(@RequestParam("dataEncrypt") String dataEncrypt,
                                    @RequestParam("reqTime") String reqTime,
                                    @RequestParam(value = "contacts", required = false) String contacts,
                                    HttpServletRequest httpServletRequest) {
        String msisdn = Helper.getCurrentUsername();
        long startTime = System.currentTimeMillis();
        logger.info("[REMOVECONTACTV2]|req_msisdn=" + msisdn + "|reqTime=" + reqTime);
        String debugInfo = "[REMOVECONTACTV2]|Req_msisdn=" + msisdn + "|contacts=" + contacts + "|reqTime=" + reqTime
                + "|" + dataEncrypt;
        try {

            String key = msisdn + "%1$s" + reqTime;
            JsonSms jsonSms = rsaService.validate(dataEncrypt, msisdn, key);
            authService.authen(msisdn, jsonSms.getToken());

            JsonParser jsonParser = new JsonParser();
            JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);

            ArrayList<ContactMember> members = new ArrayList<ContactMember>();

            for (int i = 0; i < jsonArray.size(); i++) {
                JsonObject jsonObject = (JsonObject) jsonArray.get(i);

                String cmsisdn = jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString();
                String cname = "";
                if (jsonObject.get(ReengConstant.CONTACT_NAME) != null) {
                    cname = jsonObject.get(ReengConstant.CONTACT_NAME).getAsString();
                }
                cmsisdn = ReengUtils.formatTel2AccountId(cmsisdn);

                members.add(new ContactMember(cname, cmsisdn));

            }

            Contact myContact = new Contact(msisdn);
            myContact.setContacts(members);

            ContactTask ctask = new ContactTask(context, ReengConstant.CONTACT_ACTION_REM_MEM, myContact);
            SyncTaskHelper.getInstance().executeTask(ctask);

            long endTime = System.currentTimeMillis();
            long time = endTime - startTime;
            logger.info("[REMOVECONTACTV2]|req_msisdn=" + msisdn + "|ExecuteTime=" + time);
            return ReengCode.SUCCESSFUL.getOtpJsonObj();

        } catch (ReengNotAuthorizedException re) {
            logger.error(debugInfo);
            logger.error("[REMOVECONTACTV2]|req_msisdn=" + msisdn + "|ReengNotAuthorizedException", re);
            return re.getReengCode().getOtpJsonObj();
        } catch (JsonSyntaxException e) {
            logger.error(debugInfo);
            logger.error("[REMOVECONTACTV2]|req_msisdn=" + msisdn + "|JsonSyntaxException", e);
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        } catch (Exception e) {
            logger.error(debugInfo);
            logger.error("[REMOVECONTACTV2]|req_msisdn=" + msisdn + "|" + e.getMessage(), e);
            return ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

    }

    /**
     * XOA CONTACT 06/03/2019 NANG CAP DESKTOP
     *
     * @param msisdn
     * @param contacts
     * @param clientType
     * @param revision
     * @param desktop
     * @param timeStamp
     * @param dataEncrypt
     * @return
     */
    @RequestMapping(value = "/removeContact/v3", method = RequestMethod.POST, produces = "application/json")
    @ResponseBody
    public JsonObject removeContactV3(@RequestParam("contacts") String contacts, //
                                      @RequestParam(value = "clientType", required = false, defaultValue = "") String clientType, //
                                      @RequestParam(value = "revision", required = false, defaultValue = "") String revision, //
                                      @RequestParam(value = "desktop", required = false, defaultValue = "") String desktop, //
                                      @RequestParam("timestamp") Long timeStamp, //
                                      @RequestParam(required = false, value = "security") String dataEncrypt,
                                      HttpServletRequest request) {
        String msisdn = Helper.getCurrentUsername();
        long startTime = System.currentTimeMillis();
        logger.info("[REMOVECONTACTV3]|req_msisdn|" + msisdn + "|timeStamp|" + timeStamp + "|desktop|" + desktop);
        String debugInfo = "[REMOVECONTACTV3]|Req_msisdn=" + msisdn + "|contacts=" + contacts + "|reqTime=" + timeStamp
                + "|" + dataEncrypt;


        String data = "";
        JsonParser jsonParser = new JsonParser();
        JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);
        if (jsonArray == null || jsonArray.size() == 0 || !ReengUtils.isPhoneNumberNational(msisdn)) {
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }

        String tokenClient = authService.getTokenFromHttpRequest(request);

        ArrayList<ContactMember> members = new ArrayList<ContactMember>();

        for (int i = 0; i < jsonArray.size(); i++) {
            JsonObject jsonObject = (JsonObject) jsonArray.get(i);

            String cmsisdn = jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString();
            String cname = "";
            if (jsonObject.get(ReengConstant.CONTACT_NAME) != null) {
                cname = jsonObject.get(ReengConstant.CONTACT_NAME).getAsString();
            }
            cmsisdn = ReengUtils.formatTel2AccountId(cmsisdn);

            members.add(new ContactMember(cname, cmsisdn));

        }

        Contact myContact = new Contact(msisdn);
        myContact.setContacts(members);

        ContactTask ctask = new ContactTask(context, ReengConstant.CONTACT_ACTION_REM_MEM, myContact);
        SyncTaskHelper.getInstance().executeTask(ctask);

        data = ReengCode.SUCCESSFUL.getOtpJsonString();
        String ret = XXTea.encryptToBase64String(data, tokenClient);
        JsonObject rsJson = new JsonObject();
        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);

        /* SEND NOTIFY TO OTHER PLATFORM UPDATE CONTACTS */
        sendEventConfig(msisdn, clientType, desktop);

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info("[REMOVECONTACTV3]|req_msisdn=" + msisdn + "|ExecuteTime=" + time);

        return rsJson;
    }


    /**
     * GET CONTACT 18/11/2015 NANG CAP ATTT
     *
     * @param msisdn
     * @param contacts
     * @param timeStamp
     * @param dataEncrypt
     * @return
     */
    @RequestMapping(value = "/getContact/v3", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getContactV3(@RequestParam("contacts") String contacts, //
                                   @RequestParam("timestamp") Long timeStamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest request) {
        String msisdn = Helper.getCurrentUsername();
        logger.info("[GETCONTACTV3] msisdn: req=" + msisdn + "|reqTime=" + timeStamp);
        String debugInfo = "[GETCONTACTV3]|req_msisdn=" + msisdn + "|contacts=" + contacts + "|timestamp=" + timeStamp
                + "|" + dataEncrypt;
        long startTime = System.currentTimeMillis();
        if (!ReengUtils.isPhoneNumberNational(msisdn)) {
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }


        String tokenClient = authService.getTokenFromHttpRequest(request);

        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());
        SortedSet<String> contactSet = new TreeSet<String>();

        if (contacts != null && !contacts.isEmpty()) {
            JsonParser jsonParser = new JsonParser();
            JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);

            for (int i = 0; i < jsonArray.size(); i++) {
                JsonObject jsonObject = (JsonObject) jsonArray.get(i);
                String cmsisdn = jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString();
                cmsisdn = ReengUtils.formatTel2AccountId(cmsisdn);
                contactSet.add(cmsisdn);
            }

            List<User> lUsers = getUserWith(msisdn, contactSet);

            logger.info("[GETCONTACTV3] msisdn: req " + msisdn + ", lUser: " + lUsers.size() + " lContact: "
                    + contactSet.size());

            JsonArray ctArray = convert2JsonArray(lUsers);
            rsJson.add(ReengConstant.CONTACTS, ctArray);
        } else {
            List<ContactMember> members = contactHelper.getListContactMembers(msisdn);
            if (members.size() > 0) {
                for (ContactMember m : members) {
                    contactSet.add(m.getMsisdn());
                }

                // 2018-10-06: MNP - get from Mongo
                // List<User> lUsers =
                // mysqlUserDao.getListUserInfo(contactSet);
                //
                List<User> lUsers = userInfoCollection.getListUserinfo(new ArrayList<String>(contactSet));

                JsonArray ctArray = convert2JsonArray(lUsers);
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            } else {
                logger.warn("[GETCONTACTV3]|Cannot find any member in contact of " + msisdn);
                JsonArray ctArray = new JsonArray();
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            }
        }

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info("[GETCONTACTV3]|req_msisdn=" + msisdn + "|ContactSize: "
                + contactSet.size() + "|ExecuteTime=" + time);

        String ret = XXTea.encryptToBase64String(rsJson.toString(), tokenClient);
        rsJson = new JsonObject();

        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);
        return rsJson;

    }

    /**
     * GET CONTACT 15/10/2018: trả về thông tin cả user chưa cài mocha +
     * currOperator
     */
    @RequestMapping(value = "/getContact/v4", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getContactV4(@RequestParam("contacts") String contacts, //
                                   @RequestParam("clientType") String clientType, //
                                   @RequestParam("revision") String revision, //
                                   @RequestParam("timestamp") Long timeStamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest request) {
        String msisdn = Helper.getCurrentUsername();

        long startTime = System.currentTimeMillis();
        if (!ReengUtils.isPhoneNumberNational(msisdn)) {
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }
        String tokenClient = authService.getTokenFromHttpRequest(request);


        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());
        SortedSet<String> contactSet = new TreeSet<String>();

        if (contacts != null && !contacts.isEmpty()) {
            JsonParser jsonParser = new JsonParser();
            JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);

            for (int i = 0; i < jsonArray.size(); i++) {
                JsonObject jsonObject = (JsonObject) jsonArray.get(i);
                String cmsisdn = jsonObject.get(ReengConstant.CONTACT_MSISDN).getAsString();
                cmsisdn = ReengUtils.formatTel2AccountId(cmsisdn);
                contactSet.add(cmsisdn);
            }

            List<User> lUsers = getUserWithMNP(msisdn, contactSet);

//				logger.info("[GETCONTACTV4] msisdn: req " + msisdn + ", lUser: " + lUsers.size() + " lContact: "
//						+ contactSet.size());

            JsonArray ctArray = convert2JsonArrayMNP(lUsers);
            rsJson.add(ReengConstant.CONTACTS, ctArray);
        } else {
            List<ContactMember> members = contactHelper.getListContactMembers(msisdn);
            if (members.size() > 0) {
                for (ContactMember m : members) {
                    contactSet.add(m.getMsisdn());
                }

                List<User> lUsers = userInfoCollection.getListUserinfo(new ArrayList<String>(contactSet));

                JsonArray ctArray = convert2JsonArray(lUsers);
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            } else {
                logger.warn("[GETCONTACTV4]|Cannot find any member in contact of " + msisdn);
                JsonArray ctArray = new JsonArray();
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            }
        }

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info("[GETCONTACTV4]|SUCCESS|" + msisdn + "|ContactSize: " + contactSet.size() + "|ExecuteTime=" + time);
        //
        logger.info("ret|" + rsJson);
        String ret = XXTea.encryptToBase64String(rsJson.toString(), tokenClient);
        rsJson = new JsonObject();

        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);
        return rsJson;
    }

    /**
     * GET CONTACT 28/02/2019: Trả về all contacts ( đã cài + chưa cài) cho bản
     * desktop
     */
    @RequestMapping(value = "/getContact/v5", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
    @ResponseBody
    public JsonObject getContactV5(@RequestParam("contacts") String contacts, //
                                   @RequestParam("clientType") String clientType, //
                                   @RequestParam("revision") String revision, //
                                   @RequestParam("timestamp") Long timeStamp, //
                                   @RequestParam(required = false, value = "security") String dataEncrypt, //
                                   HttpServletRequest request) {
        String msisdn = Helper.getCurrentUsername();
        logger.info("[GETCONTACTV4] msisdn=" + msisdn + "|reqTime=" + timeStamp);
        long startTime = System.currentTimeMillis();
        if (!ReengUtils.isPhoneNumberNational(msisdn)) {
            return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj();
        }
        //
        logger.info("[GETCONTACTV5] msisdn:" + msisdn + "|contacts=" + contacts);
        //
        String tokenClient = authService.getTokenFromHttpRequest(request);


        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());
        SortedSet<String> contactSet = null;

        if (contacts != null && !contacts.isEmpty()) {
            contactSet = new TreeSet<String>();
            JsonParser jsonParser = new JsonParser();
            JsonArray jsonArray = (JsonArray) jsonParser.parse(contacts);

            for (int i = 0; i < jsonArray.size(); i++) {
                JsonObject jsonObject = (JsonObject) jsonArray.get(i);
                JsonElement el = jsonObject.get(ReengConstant.CONTACT_MSISDN);
                if (el != null) {
                    String cmsisdn = el.getAsString();
                    cmsisdn = ReengUtils.formatTel2AccountId(cmsisdn);
                    contactSet.add(cmsisdn);
                }

            }

            List<User> lUsers = getUserWithMNP(msisdn, contactSet);

            logger.info("[GETCONTACTV5] msisdn: req " + msisdn + ", lUser: " + lUsers.size() + " lContact: "
                    + contactSet.size());

            JsonArray ctArray = convert2JsonArrayMNP(lUsers);
            rsJson.add(ReengConstant.CONTACTS, ctArray);
        } else {
            contactSet = new TreeSet<String>();
            List<ContactMember> members = contactHelper.getListContactMembers(msisdn);
            Map<String, String> contactNames = new HashMap<>();
            if (members.size() > 0) {
                for (ContactMember m : members) {
                    contactSet.add(m.getMsisdn());
                    contactNames.put(m.getMsisdn(), m.getName());
                }

                List<User> lUsers = getUserWithMNP(msisdn, contactSet);
                JsonArray ctArray = convert2JsonArray(lUsers, contactNames);
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            } else {
                logger.warn("[GETCONTACTV5]|Cannot find any member in contact of " + msisdn);
                JsonArray ctArray = new JsonArray();
                rsJson.add(ReengConstant.CONTACTS, ctArray);
            }
        }

        long endTime = System.currentTimeMillis();
        long time = endTime - startTime;
        logger.info("[GETCONTACTV5]|req_msisdn=" + msisdn + "|ContactSize: "
                + contactSet.size() + "|ExecuteTime=" + time);
        //
        String ret = XXTea.encryptToBase64String(rsJson.toString(), tokenClient);
        rsJson = new JsonObject();

        rsJson.addProperty("code", "200");
        rsJson.addProperty("data", ret);
        return rsJson;

    }



    private List<User> getUserWith(String msisdn, SortedSet<String> contactSet) {

        List<User> installedUser = userInfoCollection.getListUserinfo(new ArrayList<>(contactSet));
//        if (contactSet.size() < 10) {
//            for (String _msisdn : contactSet) {
////				// TODO: CONVERT_NUMBER
////				if (_msisdn.matches(ReengUtils.getRegxNewNumber())
////						&& !_msisdn.matches(config.getNewChangedLeadingDigits())) {
////					// thuoc dai chuyen doi (03xx) nhung khong thuoc dai vien
////					// thong ho tro
////				} else {
//                User user = userInfoService.getUserProfile(_msisdn);
//                if (user != null) {
//                    lUsers.add(user);
//                }
////				}
//            }
//        } else {
//            // TODO: MNP
//            // lUsers = mysqlUserDao.getListUserInfo(contactSet);
//            //
//            lUsers = userInfoCollection.getListUserinfo(new ArrayList<String>(contactSet));
//        }

        return installedUser;
    }

    private List<User> getUserWithMNP(String msisdn, SortedSet<String> contactSet) {
        Set<String> nonUsers = new TreeSet<>(contactSet);
        List<User> installedUser = userInfoCollection.getListUserinfo(new ArrayList<>(contactSet));
        installedUser.forEach(u -> {
            contactSet.remove(u.getUsername());
        });
        List<User> lUsers = new ArrayList<User>(installedUser);

        if (CollectionUtils.isNotEmpty(nonUsers)) {
            for (String isdn : nonUsers) {
                User user = new User();
                user.setUsername(isdn);
                user.setActive(-1);
                lUsers.add(user);
            }
        }


        return lUsers;
    }

    private JsonArray convert2JsonArray(List<User> lUsers, Map<String, String> allContactsName) {
        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());
        JsonArray ctArray = new JsonArray();
        JsonObject obj = null;
        for (User user : lUsers) {
            obj = new JsonObject();
            obj.addProperty(ReengConstant.CONTACT_MSISDN, user.getUsername());

            obj.addProperty(ReengConstant.CONTACT_OPERATOR, user.getCurrOperator());

            int activeState = user.getActive();
            obj.addProperty(ReengConstant.CONTACT_STATE, activeState);

            if (activeState == ReengConstant.USER_ACTIVE) {
                if (ReengUtils.isNotEmpty(user.getStatus())) {
                    obj.addProperty(ReengConstant.CONTACT_STATUS, user.getStatus());
                }

                if (StringUtils.isNotBlank(user.getLavatar())) {
                    obj.addProperty(ReengConstant.CONTACT_LAVATAR, NumberUtils.toLong(user.getLavatar()));
                }

                if (user.getBirthday() != null) {
                    obj.addProperty("birthday", user.getBirthday().getTime());
                    obj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(user.getBirthday()));
                }

                obj.addProperty(ReengConstant.CONTACT_GENDER, user.getGender());
                obj.addProperty("name", user.getName());
                if (user.getPermission() != null) {
                    obj.addProperty("permission", user.getPermission());
                }

                if (user.getDesktop() != null) {
                    obj.addProperty(ReengConstant.CONTACT_DESKTOP, user.getDesktop());
                }

                if (StringUtils.isNotEmpty(user.getE2e_prekey()) && !"MOCHA_UNKNOWN".equals(user.getE2e_prekey())) {
                    obj.addProperty(ReengConstant.CONTACT_PREKEYS, user.getE2e_prekey());
                }

            }

            String cname = allContactsName.remove(user.getUsername());
            if (StringUtils.isNotEmpty(cname)) {
                obj.addProperty(ReengConstant.CONTACT_CNAME, cname);
            }
            ctArray.add(obj);
        }

        Iterator<String> pItr = allContactsName.keySet().iterator();
        while (pItr.hasNext()) {
            obj = new JsonObject();
            String pMsisdn = pItr.next();
            obj.addProperty(ReengConstant.CONTACT_MSISDN, pMsisdn);
            obj.addProperty(ReengConstant.CONTACT_STATE, -1);

            String cname = allContactsName.get(pMsisdn);
            if (StringUtils.isNotEmpty(cname)) {
                obj.addProperty(ReengConstant.CONTACT_CNAME, cname);
            }
            ctArray.add(obj);
        }

        return ctArray;

    }

    private JsonArray convert2JsonArray(List<User> lUsers) {
        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());

        JsonArray ctArray = new JsonArray();
        for (User user : lUsers) {
            if (user.getActive() != null && user.getActive() > 0) {// user co su
                // dung dich
                // vuj

                JsonObject obj = new JsonObject();
                obj.addProperty(ReengConstant.CONTACT_MSISDN, user.getUsername());

                obj.addProperty(ReengConstant.CONTACT_OPERATOR, user.getCurrOperator());

                int activeState = user.getActive();
                obj.addProperty(ReengConstant.CONTACT_STATE, activeState);

                if (activeState == ReengConstant.USER_ACTIVE) {
                    if (ReengUtils.isNotEmpty(user.getStatus())) {
                        obj.addProperty(ReengConstant.CONTACT_STATUS, user.getStatus());
                    }

                    if (StringUtils.isNotBlank(user.getLavatar())) {
                        obj.addProperty(ReengConstant.CONTACT_LAVATAR, NumberUtils.toLong(user.getLavatar()));
                    }
//                    else {
//                        UsersAvatar usersAvatar = userInfoCollection.getLastAvatarByUname(user.getUsername());
//                        logger.info("usersAvatar|"+usersAvatar);
//                        if (usersAvatar != null) {
//                            obj.addProperty(ReengConstant.CONTACT_LAVATAR, usersAvatar.getLavatar());
//                        }
//                    }

                    if (user.getBirthday() != null) {
                        obj.addProperty("birthday", user.getBirthday().getTime());
                        obj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(user.getBirthday()));
                    }

                    obj.addProperty(ReengConstant.CONTACT_GENDER, user.getGender());
                    obj.addProperty("name", user.getName());
                    if (user.getPermission() != null) {
                        obj.addProperty("permission", user.getPermission());
                    }

                    if (user.getDesktop() != null) {
                        obj.addProperty(ReengConstant.CONTACT_DESKTOP, user.getDesktop());
                    }

                    if (StringUtils.isNotEmpty(user.getE2e_prekey()) && !"MOCHA_UNKNOWN".equals(user.getE2e_prekey())) {
                        obj.addProperty(ReengConstant.CONTACT_PREKEYS, user.getE2e_prekey());
                    }

                }

                ctArray.add(obj);
            }
        }

        return ctArray;

    }

    private JsonArray convert2JsonArrayMNP(List<User> lUsers) {
        JsonObject rsJson = ReengCode.SUCCESSFUL.getOtpJsonObj();
        rsJson.addProperty("timestamps", System.currentTimeMillis());

        JsonArray ctArray = new JsonArray();
        for (User user : lUsers) {

            JsonObject obj = new JsonObject();
            obj.addProperty(ReengConstant.CONTACT_MSISDN, user.getUsername());

            obj.addProperty("currOperator", user.getCurrOperator());

            int activeState = user.getActive();
            obj.addProperty(ReengConstant.CONTACT_STATE, activeState);

            if (activeState == ReengConstant.USER_ACTIVE) {
                if (ReengUtils.isNotEmpty(user.getStatus())) {
                    obj.addProperty(ReengConstant.CONTACT_STATUS, user.getStatus());
                }

                if (StringUtils.isNotBlank(user.getLavatar())) {
                    obj.addProperty(ReengConstant.CONTACT_LAVATAR, NumberUtils.toLong(user.getLavatar()));
                } else {
                    UsersAvatar usersAvatar = userInfoCollection.getLastAvatarByUname(user.getUsername());
                    logger.info("usersAvatar|"+usersAvatar);
                    if (usersAvatar != null) {
                        obj.addProperty(ReengConstant.CONTACT_LAVATAR, usersAvatar.getLavatar());
                    }
                }

                if (user.getBirthday() != null) {
                    obj.addProperty("birthday", user.getBirthday().getTime());
                    obj.addProperty("birthdayStr", ReengUtils.yyyyMMdd.get().format(user.getBirthday()));
                }

                obj.addProperty(ReengConstant.CONTACT_GENDER, user.getGender());
                obj.addProperty("name", user.getName());
                if (user.getPermission() != null) {
                    obj.addProperty("permission", user.getPermission());
                }

            }

            ctArray.add(obj);
        }

        return ctArray;

    }

    private void sendEventConfig(String msisdn, String clientType, String desktop) {
        boolean usingDesktop = ("1".equals(desktop));
        if (!usingDesktop) {
            return;
        }
        EventConfigTask task = new EventConfigTask(context, msisdn, clientType, "GET_CONTACT");
        SyncTaskHelper.getInstance().executeTask(task);

    }

    private static final ThreadLocal<SimpleDateFormat> formatter = new ThreadLocal<SimpleDateFormat>() {
        @Override
        protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat("yyyy-MM-dd");
        }
    };
}
