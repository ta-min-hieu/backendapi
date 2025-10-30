/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.ringme.superapp.api.service;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import com.ringme.superapp.api.config.IKey;
import com.ringme.superapp.api.dao.mysql.GameDao;
import com.ringme.superapp.api.dao.mysql.OASetupDao;
import com.ringme.superapp.api.dao.mysql.entity.Game_Html5;
import com.ringme.superapp.api.dao.mysql.entity.Loyalty_Tier;
import com.ringme.superapp.api.dao.mysql.entity.OASetupEntity;
import com.ringme.superapp.api.dao.mysql.entity.PackageInfo;
import com.ringme.superapp.api.dao.mysql.entity.telemor.AppBanner;
import com.ringme.superapp.api.dao.mysql.entity.telemor.CmsTelemorBanner;
import com.ringme.superapp.api.dao.mysql.entity.telemor.TelemorStore;
import com.ringme.superapp.api.dao.mysql.telemor.BannerDao;
import com.ringme.superapp.api.dao.mysql.telemor.TelemorApiDao;
import com.ringme.superapp.api.dto.LoyaltyDto;
import com.ringme.superapp.api.dto.telemor.MpsChargingWS;
import com.ringme.superapp.api.utils.*;
import com.ringme.superapp.soap.reg.vas.v2.DataWs;
import com.ringme.superapp.soap.reg.vas.v2.DataWsService;
import com.ringme.superapp.soap.reg.vas.v2.Response;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.HttpConnectionManager;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.NoHttpResponseException;
import org.apache.commons.httpclient.methods.GetMethod;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.methods.RequestEntity;
import org.apache.commons.httpclient.methods.StringRequestEntity;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.math.NumberUtils;
import org.apache.http.client.utils.URIBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import org.json.XML;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.xml.namespace.QName;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.*;
import java.text.DecimalFormat;
import java.text.Format;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class MyTelemorService {
    private static final Logger logger = LogManager.getLogger(MyTelemorService.class);

    private HttpClient httpTransport;

    // Stuffs for sending ws request properly
//	public static String PREFIX = "[MytelemorService]";
    private static String CHARSET = "UTF-8";
    private static String TYPE = "text/xml";

    @Autowired
    private AppConfig appConfig;
    @Autowired
    private Configuration4Kakoak timorCfg;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RedisService redisService;

    @Autowired
    private TelemorApiDao telemorApiDao;

    @Autowired
    private ResourceService resourceService;
    @Autowired
    private GameDao gameDao;
    @Autowired
    private BannerDao bannerDao;
    @Autowired
    private OASetupDao oaSetupDao;

    @Autowired
    RestTemplate restTemplate;
    //
//    private static final String storeLink = "https://play.google.com/store/apps/details?id=com.telemor.superapp";

    private static final int CODE_SUCCESS = 0;
    private static final int CODE_SUCCESS_MOCHA = 200;
    private static final String UNIT_MB = "MB";
    private static final String UNIT_SECOND = "SECOND";
    private static final String UNIT_SMS = "SMS";
    private static final String UNIT_USD = "USD";


//    private static final String VAS_API_GET_FREETALK = "http://10.226.44.87:8888/apivas//getAllVasInfo";
//    private static final String VAS_API_CHARGE_HIS = "http://10.226.44.87:8888/apivas//viewChargeHis";
//    private static final String VAS_API_GET_LIST_VAS = "http://10.226.44.87:8888/apivas//getListVas";
//    private static final String VAS_API_GET_BALANCE_INFO = "http://10.226.44.87:8888/apivas//getBalanceInfo";
//    private static final String VAS_API_GET_VAS_INFO = "http://10.226.44.87:8888/apivas//getVasInfo";
//    private static final String VAS_API_REGISTER_MPS = "http://10.226.44.87:8888/apivas//registerMps";
//    private static final String VAS_API_GET_CAMPAIGN_INFO = "http://10.226.44.87:8888/apivas/getCampaignInfo";
//    public static final String VAS_API_GET_PACKAGE_FOR_YOU = "http://10.226.44.87:8888/apivas/getPackagesForYou";

//    public static final String LOYALTY_GET_POINT_TRANSFER_HISTORY_API = "http://10.226.39.40:8082/loyaltyPointService/getPointTransferHistory?isdn=";
//    public static final String LOYALTY_REDEEM_POINT_API = "http://10.226.39.40:8082/loyaltyPointService/redeemPoint";

    //    public static final String LOYALTY_CHANGE_PRODUCT_API = "http://10.226.39.40:8103/apiloyalty/changeProduct";
//    public static final String LOYALTY_GET_CONFIG_API = "http://10.226.39.40:8103/apiloyalty/getConfig";
//    public static final String LOYALTY_GET_CONFIG_DETAIL_API = "http://10.226.39.40:8103/apiloyalty/getConfigDetail";
//    public static final String LOYALTY_GET_PRODUCT_CONFIG_API = "http://10.226.39.40:8103/apiloyalty/getProductConfig";
//    public static final String LOYALTY_GET_VOUCHER_CONFIG_API = "http://10.226.39.40:8103/apiloyalty/getVoucherConfig?language=";
//    public static final String LOYALTY_BUY_VOUCHER_API = "http://10.226.39.40:8103/apiloyalty/buyVoucher";
//    public static final String LOYALTY_BUY_PACKAGE_API = "http://10.226.39.40:8103/apiloyalty/buyPackage";
//    public static final String LOYALTY_BUY_PACKAGE_APIV2 = "http://10.226.39.40:8103/apiloyalty/buyPackageSuperapp";
//    public static final String LOYALTY_TOPUP_BUY_CARD_API = "http://10.226.39.40:8103/apiloyalty/buyCard";
//    public static final String LOYALTY_BONUS_200MB_API = "http://10.226.39.40:8103/apiloyalty/bonusData";
//    public static final String LOYALTY_GET_VOUCHER_FOR_YOU = "http://10.226.39.40:8103/apiloyalty/getVoucherForYou";

    private static DecimalFormat df = new DecimalFormat("#.##");

    private HttpClient httpclient;
    private MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();

    @PostConstruct
    public void init() {
        HttpConnectionManagerParams params = connectionManager.getParams();
        params.setConnectionTimeout(10000);
        params.setMaxTotalConnections(200);
        params.setDefaultMaxConnectionsPerHost(100);
        connectionManager.setParams(params);
        httpclient = new HttpClient(this.connectionManager);
    }

    private void instanceHttpTransport() {
        if (httpTransport == null) {
            httpTransport = new HttpClient(new MultiThreadedHttpConnectionManager());
            HttpConnectionManager conMgr = httpTransport.getHttpConnectionManager();
            HttpConnectionManagerParams conPars = conMgr.getParams();
            conPars.setConnectionTimeout(10000);
            conPars.setSoTimeout(120000);
        }
    }

    public String getVoucherForYou(String msisdn, String lang) {
        JsonObject objResult = new JsonObject();

        String response = "";
        long start = System.currentTimeMillis();
        String code = "-1";
        try {
            String result = getListDataVoucher(msisdn, lang);
            if (StringUtils.isNotEmpty(result)) {
                JsonObject obj = new Gson().fromJson(result, JsonObject.class);
                if (obj.has("code")) {
                    code = obj.get("code").getAsString();
                    String desc = obj.get("message").getAsString();
                    objResult = getResult(NumberUtils.toInt(code), desc, desc);
                    if ("0".equals(code)) {
                        objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                        JsonArray listVoucher = new JsonArray();
                        try {
                            if (obj.has("voucher")) {
                                listVoucher = obj.get("voucher").getAsJsonArray();
                            }
                        } catch (Exception e) {
                        }
                        objResult.add("data", listVoucher);
                    }
                } else {
                    objResult = getResult(404, "Data not found", "No message available");
                    objResult.addProperty("data", "");
                }
            } else {
                objResult = getResult(404, "Data not found", "No voucher available");
                objResult.addProperty("data", "");
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getVoucherForYou|msisdn|" + msisdn + "|langguage|" + lang + "|ExecuteTime|" + proc + "|" + result);
        } catch (Exception e) {
            logger.error("getVoucherForYou|Exception|" + e.getMessage(), e);
        }
        response = objResult.toString();
        return response;
    }

    public String getListDataVoucher(String msisdn, String language) {
        String result = "";
        String nameMethod = "getVoucherForYou";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_LOYALTY_GET_VOUCHER_FOR_YOU(); // http://10.226.39.40:8103/apiloyalty/getVoucherForYou
        GetMethod getMethod = null;
        JsonObject jsonObject = new JsonObject();
//        logger.info(LOG_PFIX_METHOD + "|" + url + "|START");
        try {
            url += "?msisdn=" + msisdn + "&language=" + language;
            getMethod = new GetMethod(url);
            getMethod.setRequestHeader("Connection", "close");
            getMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

//            JsonObject jobMain = new JsonObject();
//            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
//            jobMain.addProperty("language", lang);
//
//            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());
//
//            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
//                    "UTF-8");
//            getMethod.setRequestEntity(requestEntity);
//
            httpclient.executeMethod(getMethod);
            logger.info("getListDataVoucher|INFO|StatusCode|" + getMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(getMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
//            if (StringUtils.isEmpty(result)) {
//                jsonObject.addProperty("code", 200);
//                jsonObject.addProperty("errorCode", "0");
//                jsonObject.addProperty("message", "no data");
//                jsonObject.addProperty("listPckVas", "");
//                result = jsonObject.toString();
//            }
            logger.info("getListDataVoucher|" + msisdn + "|Result: " + result);
        } catch (Exception ex) {
            logger.error("getListDataVoucher|Exception|" + msisdn + "|" + ex.getMessage(), ex);
//            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + result + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (getMethod != null) {
                getMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getPackageForYou(String msisdn, String language) {
        JsonObject objResult = new JsonObject();
        String log = "getPackageForYou|msisdn|" + msisdn;
        String result = "";
        long start = System.currentTimeMillis();
        String code = "-1";
        logger.info(log + "|START");
        try {
            result = getListDataPackage(getMsisdnLumitelV2(msisdn), language);
            // format
            if (StringUtils.isNotEmpty(result)) {
                JsonObject obj = new Gson().fromJson(result, JsonObject.class);
                if (obj.has("errorCode")) {
                    code = obj.get("errorCode").getAsString();
                    String desc = obj.get("message").getAsString();
                    objResult = getResult(NumberUtils.toInt(code), desc, desc);
                    if ("0".equals(code)) {
                        objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                        JsonArray listPckVas = new JsonArray();
                        try {
                            if (obj.has("listPckVas")) {
                                listPckVas = obj.get("listPckVas").getAsJsonArray();
                            }
                        } catch (Exception e) {
                        }
                        // Edit - 31-03-2022 - Do Minh Hieu
//                        for (int i = 0; i < listPckVas.size(); i++) {
//                            JsonObject jsonObject = (JsonObject) listPckVas.get(i);
//                            String s = jsonObject.get("policy").getAsString();
//                            s = s.replaceAll(" ", "");
//                            String[] s1 = s.split("\\;");
//                            String policy = "";
//                            policy += s1[0];
//                            s1[1] = s1[1].replaceAll("Time:", "");
//                            s1[1] = s1[1].replaceAll("Time", "");
//                            policy += "/" + s1[1];
//                            jsonObject.addProperty("policy", policy);
//                        }
                        objResult.add("data", listPckVas);
                        logger.info("getPackageForYou|" + msisdn + "|ListPckVas: " + listPckVas);
                    }
                } else {
                    objResult = getResult(404, "Data not found", "No message available");
                    objResult.addProperty("data", "");
                }
            } else {
                objResult = getResult(404, "Data not found", "No package available");
                objResult.addProperty("data", "");
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("getPackageForYou|msisdn|" + msisdn + "|language|" + language + "|ExecuteTime|" + proc);
//            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "1", code);
        } catch (Exception e) {
//            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//            logger.error(log + e.getMessage(), e);
//            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "0", code);
            logger.error("getListDataPackage|Exception|" + e.getMessage(), e);
        }
        result = objResult.toString();
        //logger.info(log + "|result=" + objResult.get("code").getAsInt() + objResult.get("desc").getAsString());
        return result;
    }

    public String getListDataPackage(String msisdn, String language) {
        String result = "";
        String nameMethod = "getPackageForYou|" + msisdn;
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_PACKAGE_FOR_YOU(); // http://10.226.44.87:8888/apivas/getPackagesForYou
        PostMethod postMethod = null;
        //logger.info(LOG_PFIX_METHOD + "|" + url + "|START");
        JsonObject jsonObject = new JsonObject();
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

//            NameValuePair[] data = new NameValuePair[]{
//                    new NameValuePair("phoneNumber", msisdn),
//                    new NameValuePair("language", lang)
//            };
//            postMethod.setRequestBody(data);
            httpclient.executeMethod(postMethod);
            logger.info("getListDataPackage|INFO|StatusCode|" + postMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
            logger.info(LOG_PFIX_METHOD + "|Result|" + result);
        } catch (Exception ex) {
//            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + result + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getCustomer(String msisdn, String language) {
        JsonObject objResult = new JsonObject();
        String log = "|getCustomer|msisdn|" + msisdn;
        String result = "";
        long start = System.currentTimeMillis();
        logger.info(log + "|START");
        try {
            int code = -1;
//            result = getCustomerSoap(getMsisdnLumitel(msisdn), language);
            if (StringUtils.isNotEmpty(result)) {
                JSONObject jsonObject_res = XML.toJSONObject(result);
                JsonObject obj = new JsonParser().parse(jsonObject_res.toString()).getAsJsonObject();

                code = obj.get("errCode").getAsInt();
                String desc = "";
                if (obj.has("description")) {
                    desc = obj.get("description").getAsString();
                }
                if (CODE_SUCCESS == code || code == 10) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    obj.remove("errCode");
                    obj.remove("description");
                    JsonElement je = new JsonParser().parse(obj.toString());
                    objResult.add("data", je);
                } else {
                    objResult = getResult(code, desc, desc);
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                log += "|response null";
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(log + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getCustomerInformation", msisdn, "1", String.valueOf(code));
            result = objResult.toString();
        } catch (Exception e) {
            ReengUtils.logKpiSelfcare(start, "getCustomerInformation", msisdn, "0", "-1");
            logger.error(log + e.getMessage() + "|" + result, e);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

        return result;
    }

    public String getListData(String msisdn, String vasType, String language) {
        JsonObject objResult = new JsonObject();
        String log = "|getListData|msisdn|" + msisdn + "|vasType|" + vasType;
        String result = "";

        long start = System.currentTimeMillis();
        String code = "-1";
        logger.info(log + "|START");
        try {
            result = getListVas(getMsisdnLumitel(msisdn), vasType, language);
//            logger.info(log + "|Result|" + result);
            // format
            JsonObject obj = new Gson().fromJson(result, JsonObject.class);
            code = obj.get("errorCode").getAsString();
            String desc = obj.get("message").getAsString();
            objResult = getResult(NumberUtils.toInt(code), desc, desc);

            if ("0".equals(code)) {
                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                JsonArray listPckVas = new JsonArray();
                try {
                    if (obj.has("listPckVas")) {
                        listPckVas = obj.get("listPckVas").getAsJsonArray();
                    }
                } catch (Exception e) {
                }

                objResult.add("data", listPckVas);
            } else {
                log += "|NOT SUCCES|code=" + code;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(log + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "1", code);
        } catch (JsonSyntaxException ex) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + "|" + result + "|" + ex.getMessage());
            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "0", code);
        } catch (Exception e) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "0", code);
        }
        result = objResult.toString();
        logger.info(log + "|result=" + objResult.get("code").getAsInt() + objResult.get("desc").getAsString());
        return result;
    }

    public String getListDataV2(String msisdn, String vasType, String language) {
        JsonObject objResult = new JsonObject();
        String log = "|getListDataV2|msisdn|" + msisdn + "|vasType|" + vasType;
        String result = "";

        long start = System.currentTimeMillis();
        String code = "-1";
        logger.info(log + "|START");
        try {
            result = getListVas(getMsisdnLumitel(msisdn), vasType, language);
            // format
            JsonObject obj = new Gson().fromJson(result, JsonObject.class);
            code = obj.get("errorCode").getAsString();
            String desc = obj.get("message").getAsString();
            objResult = getResult(NumberUtils.toInt(code), desc, desc);

            if ("0".equals(code)) {
                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                JsonArray listPckVas = new JsonArray();
                try {
                    if (obj.has("listPckVas")) {
                        listPckVas = obj.get("listPckVas").getAsJsonArray();
                    }
                } catch (Exception e) {
                }
                // Edit - 31-03-2022 - Do Minh Hieu
                for (int i = 0; i < listPckVas.size(); i++) {
                    JsonObject jsonObject = (JsonObject) listPckVas.get(i);
                    String s = jsonObject.get("policy").getAsString();
                    s = s.replaceAll(" ", "");
                    String[] s1 = s.split("\\;");
                    String policy = "";
                    policy += s1[0];
                    s1[1] = s1[1].replaceAll("Time:", "");
                    s1[1] = s1[1].replaceAll("Time", "");
                    policy += "/" + s1[1];
                    jsonObject.addProperty("policy", policy);
                }
                objResult.add("data", listPckVas);
            } else {
                log += "|NOT SUCCES|code=" + code;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(log + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "1", code);
        } catch (Exception e) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "getListVas", msisdn, "0", code);
        }
        result = objResult.toString();
        logger.info(log + "|result=" + objResult.get("code").getAsInt() + objResult.get("desc").getAsString());
        return result;
    }

    public String topUp(String msisdn, String calling, String userId, String pin, String serviceId, String language) {
        JsonObject objResult = new JsonObject();
        String log = "|topUp|msisdn|" + msisdn + "|calling|" + calling;
        String result = "";
        long start = System.currentTimeMillis();
        int code = -1;
        try {
//			if("67075667777|67076777888|67076769555|67075615473|67076338666|67075644022|67075644028|67075511818|67075219830|67076397594".contains(msisdn)) {
            result = topUpBuyCardApi(getMsisdnLumitel(msisdn), calling, pin);
            JsonParser parser = new JsonParser();
            JsonObject respObj = (JsonObject) parser.parse(result);

            code = convertResponseCode(respObj.get("code").getAsString());
            String desc = respObj.get("message").getAsString();
            if (CODE_SUCCESS_MOCHA == code) {
                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                // send OA
                String message = resourceService.getMessage("topup.buycard.success", "en", "VN");
                sendOA("+" + msisdn, message);
            } else {
                objResult = getResult(code, desc, desc);
            }
//            } else {
//				result = topUpSoap(getMsisdnLumitel(msisdn), calling, userId, pin, serviceId, language);
//				if (StringUtils.isNotEmpty(result)) {
//					JSONObject jsonObject_res = XML.toJSONObject(result);
//					JsonObject obj = new JsonParser().parse(jsonObject_res.toString()).getAsJsonObject();
//
//					code = obj.get("responseCode").getAsInt();
//					String desc = obj.get("description").getAsString();
//					if (CODE_SUCCESS == code) {
//						objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
//					} else {
//						objResult = getResult(code, desc, desc);
//					}
//				} else {
//					objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//					log += "|response null";
//				}
//            }

            ReengUtils.logKpiSelfcare(start, "topUp", msisdn, "1", String.valueOf(code));
        } catch (Exception e) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "topUp", msisdn, "0", String.valueOf(code));
        }
        result = objResult.toString();
        logger.info(log + "|result=" + result);
        return result;
    }

    public String chargeHis(String msisdn, long fromDate, long toDate, String language) {
        String log = "|chargeHis|msisdn|" + msisdn + "|fromDate|" + fromDate;
        String result = "";
        JsonObject objResult = new JsonObject();
        long start = System.currentTimeMillis();
        String code = "-1";
        logger.info(log + "|START");
        try {
            result = getChargeHisApi(getMsisdnLumitel(msisdn), fromDate, toDate, language);
//            logger.info(" ringme result b1 : " + result);
            if (StringUtils.isNotEmpty(result)) {
                JsonObject obj = new Gson().fromJson(result, JsonObject.class);
                code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("0".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    if (obj.has("listHis")) {
                        JsonArray listHis = new JsonArray();
                        try {
                            listHis = obj.get("listHis").getAsJsonArray();
                        } catch (Exception e) {
                        }
                        objResult.add("data", listHis);
                    }
                } else {
                    log += "|NOT SUCCESS|code=" + code;
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                log += "|response null";
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(log + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "viewChargeHis", msisdn, "1", code);
        } catch (Exception e) {
            ReengUtils.logKpiSelfcare(start, "viewChargeHis", msisdn, "0", code);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + "|" + e.getMessage(), e);
        }
        result = objResult.toString();
//		logger.info(log + "|result=" + objResult.get("code").getAsInt() + objResult.get("desc").getAsString());
        return result;
    }

//    public String regVas(String msisdn, String vasType, String pkgName, String channel, String actionType,
//                         String language) {
//        String log = "|regVas|msisdn|" + msisdn + "|vasType|" + vasType;
//        String result = "";
//        int http_code = 99;
//        int reg_code = 99;
//
//        long start = System.currentTimeMillis();
//        int code = -1;
//
//        try {
//            // Data package
//            if ("1".equals(vasType)) { // && "+67075667777|+67076777888|+67076769555|+67075615473|+67076338666|+67075644022|+67075644028|+67075511818|+67075219830|67076397594".contains(msisdn)
//                result = regVasApi(getMsisdnLumitel(msisdn), vasType, pkgName, channel, actionType, language);
//                JsonParser parser = new JsonParser();
//                JsonObject respObj = (JsonObject) parser.parse(result);
//                code = convertResponseCode(respObj.get("code").getAsString());
//                String desc = respObj.get("message") == null ? "" : respObj.get("message").getAsString();
//                if (code == CODE_SUCCESS_MOCHA) {
//                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
//                    // check and send OA
//                    if ("DF|FB2|D1|4G1|DJ|DY".contains(pkgName)) {
//                        String message = resourceService.getMessage("reg.package.success", "en", "VN");
//                        message = String.format(message, pkgName, getBonusBuyPackage(pkgName), getExpireBonusBuyPackage(pkgName));
//                        sendOA(msisdn, message);
//                    }
//                } else {
//                    objResult = getResult(code, desc, desc);
//                }
//            } else {
//                result = regVasSoap(getMsisdnLumitel(msisdn), vasType, pkgName, channel, actionType, language);
//                if (StringUtils.isNotEmpty(result)) {
//                    JSONObject jsonObject_res = XML.toJSONObject(result);
//                    JsonObject obj = new JsonParser().parse(jsonObject_res.toString()).getAsJsonObject();
//                    String desc = "";
//                    code = obj.get("responseCode").getAsInt();
//                    http_code = code;
//                    desc = obj.get("description").getAsString();
//                    if (code == CODE_SUCCESS) {
//                        objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
//                        if (obj.has("mo")) {
//                            JsonObject objMo = new JsonObject();
//                            try {
//                                objMo = obj.get("mo").getAsJsonObject();
//                                code = objMo.get("errCode").getAsInt();
//                                desc = objMo.get("errOcs").getAsString();
//                                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
//                                reg_code = code;
//                                if (code != CODE_SUCCESS) {
//                                    objResult = getResult(code, desc, desc);
//                                }
//                            } catch (Exception e) {
//
//                            }
//                            objResult.add("data", objMo);
//                        }
//                    } else {
//                        objResult = getResult(code, desc, desc);
//                    }
//                } else {
//                    objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//                    log += "|response null";
//                }
//            }
//
//            ReengUtils.logKpiSelfcare(start, "regVas", msisdn, "1", String.valueOf(code));
//            // insert log reg
//            try {
//                telemorApiDao.insertLogReg(getMsisdnLumitel(msisdn), vasType, pkgName, channel, actionType, http_code,
//                        reg_code);
//            } catch (Exception e) {
//                logger.error(e);
//            }
//        } catch (Exception e) {
//            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
//            logger.error(log + "|" + e.getMessage(), e);
//            ReengUtils.logKpiSelfcare(start, "regVas", msisdn, "0", String.valueOf(code));
//        }
//        result = objResult.toString();
////		logger.info(log + "|result=" + result);
//        return result;
//    }

    public String regVasV2(String msisdn, String vasType, String pkgName, String channel, String actionType,
                           String language) {
        String log = "regVasV2|msisdn|" + msisdn + "|vasType|" + vasType + "|Package|" + pkgName;
        String result = "";
        int http_code = 99;
        int reg_code = 99;
        JsonObject objResult = new JsonObject();
        long start = System.currentTimeMillis();
        int code = -1;

        try {

            result = regVasApiV2(getMsisdnLumitel(msisdn), vasType, pkgName, channel, actionType, language);
            JsonParser parser = new JsonParser();
            JsonObject respObj = (JsonObject) parser.parse(result);
            code = convertResponseCode(respObj.get("code").getAsString());
            String desc = respObj.get("message") == null ? "" : respObj.get("message").getAsString();
            if (code == CODE_SUCCESS_MOCHA) {
                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                // check and send OA
//                if ("DF|FB2|D1|4G1|DJ|DY".contains(pkgName)) {
                logger.info(log + "|result|" + result);
//                String message = resourceService.getMessage("reg.package.success", "en", "VN");
//                message = String.format(message, pkgName, getBonusBuyPackage(pkgName), getExpireBonusBuyPackage(pkgName));
                // new message oa
                String message = getPackageDesc("MESS");
                message = message.replace("_PACKAGE_NAME_", pkgName) + getPackageDesc(pkgName);
                sendOA(msisdn, message);
//                }
            } else {
                objResult = getResult(code, desc, desc);
                logger.info(log + "|result|" + result);
            }


            ReengUtils.logKpiSelfcare(start, "regVas", msisdn, "1", String.valueOf(code));
            // insert log reg
//            try {
//                telemorApiDao.insertLogReg(getMsisdnLumitel(msisdn), vasType, pkgName, channel, actionType, http_code,
//                        reg_code);
//            } catch (Exception e) {
//                logger.error(e);
//            }
        } catch (Exception e) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + "|" + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "regVas", msisdn, "0", String.valueOf(code));
        }
        result = objResult.toString();
//		logger.info(log + "|result=" + result);
        return result;
    }

    public String getInfo(String msisdn, String userInfo, String language) {
        JsonObject objResult = new JsonObject();
        String log = "|getInfo|msisdn|" + msisdn + "|userInfo|" + userInfo;
        String result = "";
        long start = System.currentTimeMillis();
        int code = -1;

        try {

//            result = getInfoSoap(getMsisdnLumitel(msisdn), userInfo, language);
            if (StringUtils.isNotEmpty(result)) {
                JSONObject jsonObject_res = XML.toJSONObject(result);
                JsonObject obj = new JsonParser().parse(jsonObject_res.toString()).getAsJsonObject();
                String desc = "";
                code = obj.get("errCode").getAsInt();
                desc = obj.get("description").getAsString();
                if (code == CODE_SUCCESS) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    obj.remove("errCode");
                    obj.remove("description");

                    String[] balances = obj.get("balances").getAsString().split("&");
                    String[] expireTimes = obj.get("expireTimes").getAsString().split("&");
                    String[] balanceName = obj.get("balanceName").getAsString().split("&");
                    String[] balanceTypeId = obj.get("balanceTypeId").getAsString().split("&");
                    JsonArray array = new JsonArray();
                    JsonObject item = new JsonObject();
                    for (int idx = 0; idx < balances.length; idx++) {
                        item = new JsonObject();
                        item.addProperty("balances", formatBalances(balances[idx], balanceTypeId[idx]));
                        item.addProperty("expireTimes", expireTimes[idx]);
                        item.addProperty("balanceName", balanceName[idx]);
                        item.addProperty("balanceTypeId", balanceTypeId[idx]);
                        array.add(item);
                    }
                    objResult.add("data", array);
                } else {
                    objResult = getResult(code, desc, desc);
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                log += "|response null";
            }

            ReengUtils.logKpiSelfcare(start, "getCustomerInformation", msisdn, "1", String.valueOf(code));
        } catch (Exception e) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(log + "|" + result + "|" + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "getCustomerInformation", msisdn, "0", String.valueOf(code));
        }
        result = objResult.toString();
        // logger.info(log + "|result=" + objResult.get("code").getAsInt() +
        // objResult.get("desc").getAsString());
        return result;
    }

//    public String getCustomerSoap(String msisdn, String language) {
////		String log = PREFIX + "getCustomer|msisdn|" + msisdn;
//        long start = System.currentTimeMillis();
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = lumitelGetCustomerInfo.getWsdlLocation();
//        String soapResponse = "";
//        PostMethod post = new PostMethod(wsdl);
//        try {
//            String soapAction = lumitelGetCustomerInfo.getSoapAction();
//            soapReq = buildRequestLumitel(lumitelGetCustomerInfo, msisdn, language);
//            // log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", soapAction);
//
//            httpTransport.executeMethod(post);
//
//
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
//            // logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" +
//            // soapResponse);
//
//            String returnTag = "original";
//            if (soapResponse != null && soapResponse.contains(returnTag)) {
//                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                returnTag = lumitelGetCustomerInfo.getReturnTag();
//                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                res = soapResponse;
//            } else {
//                logger.error("getCustomerSoap|" + msisdn + "|" + wsdl + "|" + soapResponse);
//            }
//        } catch (Exception ex) {
//            logger.error("getCustomerSoap|" + msisdn + "|" + wsdl + "|" + soapResponse + "|exception|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
//        logger.info("getCustomerSoap|excuteTime=" + (System.currentTimeMillis() - start));
//        return res;
//    }

//    public String getListDataSoap(String msisdn, String vasType) {
////		String log = "getCustomer|vasType|" + vasType + "|msisdn|" + msisdn;
//        long start = System.currentTimeMillis();
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = lumitelVasData.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
//        try {
//            String soapAction = lumitelVasData.getSoapAction();
//            soapReq = buildRequestLumitelData(lumitelVasData, vasType);
////			log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", soapAction);
//
//            httpTransport.executeMethod(post);
//            String soapResponse = "";
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
//            // logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" +
//            // soapResponse);
//            String returnTag = "original";
//            if (soapResponse != null && soapResponse.contains(returnTag)) {
//                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                returnTag = lumitelVasData.getReturnTag();
//                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                res = soapResponse;
//            } else {
//                // do nothing here
//            }
//        } catch (Exception ex) {
//            logger.error("getListDataSoap|" + msisdn + "|exception|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
////		logger.info(log + "|excuteTime=" + (System.currentTimeMillis() - start));
//        return res;
//    }

    /**
     * wscode=topUpPayByCard
     * replace by topUpBuyCardApi
     */
//    @Deprecated
//    public String topUpSoap(String msisdn, String calling, String userId, String pin, String serviceId,
//                            String language) {
////		String log = "topUpSoap|calling|" + calling + "|msisdn|" + msisdn;
//        long start = System.currentTimeMillis();
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
//        try {
//            String soapAction = lumitelTopUP.getSoapAction();
//            soapReq = buildRequestTopUp(lumitelTopUP, msisdn, calling, userId, pin, serviceId, language);
////			log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", soapAction);
//
//            httpTransport.executeMethod(post);
//            String soapResponse = "";
//
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
////			logger.info("topUpSoap|{}|Response|{}", msisdn, soapResponse);
//            String returnTag = "original";
//            if (soapResponse != null && soapResponse.contains(returnTag)) {
//                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                returnTag = lumitelTopUP.getReturnTag();
//                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                res = soapResponse;
//            } else {
//                // do nothing here
//            }
//        } catch (Exception ex) {
//            logger.error("topUpSoap|" + msisdn + "|exception|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
////		logger.info(log + "|excuteTime=" + (System.currentTimeMillis() - start));
//        return res;
//    }
    public String topUpBuyCardApi(String msisdn, String calling, String pin) {
        String log = "topUpBuyCardApi|calling|" + calling + "|msisdn|" + msisdn;
        long start = System.currentTimeMillis();
        String res = "-1";
        try {
            log += "|ApiReq|pin=" + pin;

            LoyaltyDto.TopupBuyCard topupBuyCard = new LoyaltyDto.TopupBuyCard();
            topupBuyCard.setPhoneNumber(calling);
            topupBuyCard.setPinNo(pin);
            res = loyaltyTopUpPayByCard(topupBuyCard);

            logger.info("topUpBuyCardApi|{}|Response|{}", msisdn, res);
        } catch (Exception ex) {
            logger.error("topUpBuyCardApi|" + msisdn + "|exception|" + ex.getMessage(), ex);
            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
                res = "-1";
            }
        }
        logger.info(log + "|excuteTime=" + (System.currentTimeMillis() - start));
        return res;
    }

    /**
     * wscode=registerVas
     * Replace by regVasApi
     */
//    @Deprecated
//    public String regVasSoap(String msisdn, String vasType, String pkgName, String channel, String actionType,
//                             String language) {
////		String log = "regSoap|vasType|" + vasType + "|msisdn|" + msisdn;
////		long start = System.currentTimeMillis();
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = lumitelRegVas.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
//        String soapResponse = "";
//        try {
//            String soapAction = lumitelRegVas.getSoapAction();
//            soapReq = buildRequestReg(lumitelRegVas, msisdn, vasType, pkgName, channel, actionType, language);
////			log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", soapAction);
//
//            httpTransport.executeMethod(post);
//
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
//            // logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" +
//            // soapResponse);
//            String returnTag = "original";
//            if (soapResponse != null && soapResponse.contains(returnTag)) {
//                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                returnTag = lumitelRegVas.getReturnTag();
//                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//                res = soapResponse;
//            } else {
//                // do nothing here
//            }
//        } catch (Exception ex) {
//            logger.error("regVasSoap|msisdn=" + msisdn + "|soapResponse=" + soapResponse + "|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
////		logger.info(log + "|excuteTime=" + (System.currentTimeMillis() - start));
//        return res;
//    }

    /**
     * wscode=registerVas
     */
    public String regVasApi(String msisdn, String vasType, String pkgName, String channel, String actionType,
                            String language) {
        String log = "regVasApi|vasType|" + vasType + "|msisdn|" + msisdn + "|pkgName|" + pkgName;
        long start = System.currentTimeMillis();
        String res = "-1";
        try {
            LoyaltyDto.ChangeProduct changeProduct = new LoyaltyDto.ChangeProduct();
            changeProduct.setPhoneNumber(msisdn);
            changeProduct.setProductCode(pkgName);

            res = loyaltyBuyPackage(changeProduct);

            logger.info("regVasApi|response msisdn=" + msisdn + "|Response=" + res);
        } catch (Exception ex) {
            logger.error("regVasApi|msisdn=" + msisdn + "|Response=" + res + "|" + ex.getMessage(), ex);
            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
                res = "-1";
            }
        }
        logger.info(log + "|executeTime=" + (System.currentTimeMillis() - start));
        return res;
    }

    public String regVasApiV2(String msisdn, String vasType, String pkgName, String channel, String actionType,
                              String language) {
        String log = "regVasApiV2|vasType|" + vasType + "|msisdn|" + msisdn + "|pkgName|" + pkgName;
        long start = System.currentTimeMillis();
        String res = "-1";
        try {
            LoyaltyDto.ChangeProduct changeProduct = new LoyaltyDto.ChangeProduct();
            changeProduct.setPhoneNumber(msisdn);
            changeProduct.setProductCode(pkgName);
            changeProduct.setType(vasType);

            res = loyaltyBuyPackageV2(changeProduct);

            logger.info("regVasApiV2|response msisdn=" + msisdn + "|Response=" + res);
        } catch (Exception ex) {
            logger.error("regVasApiV2|msisdn=" + msisdn + "|Response=" + res + "|" + ex.getMessage(), ex);
            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
                res = "-1";
            }
        }
        logger.info(log + "|executeTime=" + (System.currentTimeMillis() - start));
        return res;
    }

//    public String getInfoSoap(String msisdn, String userInput, String language) {
////		String log = "getInfoSoap|userInput|" + userInput + "|msisdn|" + msisdn;
//        long start = System.currentTimeMillis();
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = lumitelGetInfo.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
//        String soapResponse = "";
//        logger.info("getInfoSoap|Msisdn|" + msisdn + "|UserInput|" + userInput + "|START");
//        try {
//            String soapAction = lumitelGetInfo.getSoapAction();
//            soapReq = buildRequestGetInfo(lumitelGetInfo, msisdn, userInput, language);
////			log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", soapAction);
//
//            httpTransport.executeMethod(post);
//
//
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
//            // logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" +
//            // soapResponse);
//            String returnTag = "original";
//            if (soapResponse != null && soapResponse.contains(returnTag)) {
//                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//
//                returnTag = lumitelGetInfo.getReturnTag();
//                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//                res = soapResponse;
//            } else {
//                // do nothing here
//            }
//            long proc = System.currentTimeMillis() - start;
//            logger.info("getInfoSoap|Msisdn|" + msisdn + "|UserInput|" + userInput + "|END|" + proc);
//        } catch (Exception ex) {
//            logger.error("getInfoSoap|msisdn=" + msisdn + "|soapResponse=" + soapResponse + "|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
//        return res;
//    }

    private String buildRequestLumitel(MpsChargingWS lumitelWs, String msisdn, String language) {
        String log = "|buildRequestLumitel|msisdn|" + msisdn;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__MSISDN__", msisdn);
        result = result.replace("__LANGUAGE__", language);
        logger.info(log + "|result=" + result);
        return result;
    }

    private String buildRequestLumitelData(MpsChargingWS lumitelWs, String vasType) {
        String log = "|buildRequestLumitel|vasType|" + vasType;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__VASTYPE__", vasType);
        logger.info(log + "|result=" + result);
        return result;
    }

    private String buildRequestTopUp(MpsChargingWS lumitelWs, String msisdn, String calling, String userId, String pin,
                                     String serviceId, String language) {
        String log = "|buildRequestTopUp|msisdn|" + msisdn;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__MSISDN__", msisdn);
        result = result.replace("__CALLING__", calling);
        result = result.replace("__USERID__", userId);
        result = result.replace("__PIN__", pin);
        result = result.replace("__SERVICEID__", serviceId);
        result = result.replace("__LANGUAGE__", language);
        logger.info(log + "|result=" + result);
        return result;
    }

    private String buildRequestChargeHis(MpsChargingWS lumitelWs, String msisdn, String fromDate, String toDate) {
        String log = "|buildRequestChargeHis|msisdn|" + msisdn;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__MSISDN__", msisdn);
        result = result.replace("__FROMDATE__", fromDate);
        result = result.replace("__TODATE__", toDate);
        logger.info(log + "|result=" + result);
        return result;
    }

    private String buildRequestReg(MpsChargingWS lumitelWs, String msisdn, String vasType, String pkgName,
                                   String channel, String actionType, String language) {
        String log = "|buildRequestReg|msisdn|" + msisdn;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__MSISDN__", msisdn);
        result = result.replace("__VASTYPE__", vasType);
        result = result.replace("__PACKAGENAME__", pkgName);
        result = result.replace("__CHANNEL__", channel);
        result = result.replace("__ACTIONTYPE__", actionType);
        result = result.replace("_REQUESTID__", String.valueOf(System.currentTimeMillis()));
        result = result.replace("_LANGUAGE__", language);
        logger.info(log + "|result=" + result);
        return result;
    }

    private String buildRequestGetInfo(MpsChargingWS lumitelWs, String msisdn, String userInput, String language) {
        String log = "|buildRequestGetInfo|msisdn|" + msisdn;
        String result = lumitelWs.getRequestTemplate();
        result = result.replace("__USERS__", lumitelWs.getUsername());
        result = result.replace("__PASS__", lumitelWs.getPassword());
        result = result.replace("__MSISDN__", msisdn);
        result = result.replace("__USERINPUT__", userInput);
        result = result.replace("__REQUESTID__", String.valueOf(System.currentTimeMillis()));
        result = result.replace("__LANGUAGE__", language);
        logger.info(log + "|result=" + result);
        return result;
    }

    public String convertTime(long time) {
        Date date = new Date(time);
        Format format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        return format.format(date);
    }

    public String convertTime1(long time) {
        Date date = new Date(time);
        Format format = new SimpleDateFormat("dd/MM/yyyy");
        return format.format(date);
    }

    public JsonObject getResult(int code, String desc, String message) {
        JsonObject obj = new JsonObject();
        obj.addProperty("code", code);
        obj.addProperty("desc", desc);
        obj.addProperty("message", message);
        return obj;
    }

    private String getMsisdnLumitel(String number) {
        return number.replaceFirst("\\+", "");
    }

    private String getMsisdnLumitelV2(String number) {
        return number.replaceFirst("\\+", "").replaceFirst("670", "");
    }

    private String formatBalances(String input, String balanceId) {
        String balances = "";
        balances = input.replace("-", "");
        String unit = getUnitBalance(NumberUtils.toInt(balanceId));
        if (UNIT_USD.equals(unit)) {
            double balanceD = NumberUtils.toDouble(balances);
            double roundOff = (double) (balanceD / 1000000);
            balances = df.format(roundOff);
        } else if (UNIT_MB.equals(unit)) {
            int balanceL = NumberUtils.toInt(balances);
            int result = balanceL / 1024;
            balances = String.valueOf(result);
        }
        return balances;
    }

    private String getUnitBalance(int balanceId) {
        switch (balanceId) {
            case 13:
            case 500:
            case 12:
                return UNIT_MB;// MB
            case 14:
            case 40:
                return UNIT_SECOND;// second
            case 11:
                return UNIT_SMS;// SMS
            default:
                return UNIT_USD;// USD
        }
    }

    public String getFreeTalkInfo(String msisdn, String language) {
        String response = "";
        String nameMethod = "getFreeTalkInfo";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_FREETALK();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|START");
        JsonObject objResult = new JsonObject();

        long start = System.currentTimeMillis();
        String code = "-1";

        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("language", language);

            // logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);


            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|END|" + proc);
            // int codeStatus = postMethod.getStatusCode();
            // logger.info("getFreeTalkInfo=" + msisdn + "|codeStatus=" + codeStatus);

            JsonObject obj = new GsonBuilder().serializeNulls().create().fromJson(response, JsonObject.class);

            code = obj.get("errorCode").getAsString();

            ReengUtils.logKpiSelfcare(start, "getAllVasInfo", msisdn, "1", code);

            String desc = obj.get("message").getAsString();
            objResult = getResult(NumberUtils.toInt(code), desc, desc);
            if ("0".equals(code)) {
                objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                JsonObject objList = new JsonObject();
                try {
                    if (obj.has("listFreeTalk") && !obj.get("listFreeTalk").isJsonNull()) {
                        JsonArray jsonArray = obj.get("listFreeTalk").getAsJsonArray();
                        JsonElement je = new JsonParser().parse(jsonArray.toString());
                        objList.add("listFreeTalk", je);
                    }
                } catch (Exception e) {
                    logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", e.getMessage(), e);
                }
                try {
                    if (obj.has("listMdata") && !obj.get("listMdata").isJsonNull()) {
                        JsonArray jsonArray = obj.get("listMdata").getAsJsonArray();
                        JsonElement je = new JsonParser().parse(jsonArray.toString());
                        objList.add("listMdata", je);
                    }
                } catch (Exception e) {
                    logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", e.getMessage(), e);
                }
                try {
                    if (obj.has("listMPS") && !obj.get("listMPS").isJsonNull()) {
                        JsonArray jsonArray = obj.get("listMPS").getAsJsonArray();
                        JsonElement je = new JsonParser().parse(jsonArray.toString());
                        objList.add("listMPS", je);
                    }
                } catch (Exception e) {
                    logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", e.getMessage(), e);
                }
                try {
                    if (obj.has("listMCA") && !obj.get("listMCA").isJsonNull()) {
                        JsonArray jsonArray = obj.get("listMCA").getAsJsonArray();
                        JsonElement je = new JsonParser().parse(jsonArray.toString());
                        objList.add("listMCA", je);
                    }
                } catch (Exception e) {
                    logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", e.getMessage(), e);
                }
                try {
                    if (obj.has("listCRBT") && !obj.get("listCRBT").isJsonNull()) {
                        JsonArray jsonArray = obj.get("listCRBT").getAsJsonArray();
                        JsonElement je = new JsonParser().parse(jsonArray.toString());
                        objList.add("listCRBT", je);
                    }
                } catch (Exception e) {
                    logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", e.getMessage(), e);
                }

                objResult.add("data", objList);
            }
            response = objResult.toString();
        } catch (Exception ex) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            ReengUtils.logKpiSelfcare(start, "getAllVasInfo", msisdn, "0", code);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    public String getChargeHisApi(String msisdn, long fromDate, long toDate, String language) {
        String response = "";
        String nameMethod = "getChargeHisApi";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_CHARGE_HIS();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|" + url + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("fromDate", convertTime1(fromDate));
            jobMain.addProperty("toDate", convertTime1(toDate));
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }

            // logger.info(LOG_PFIX_METHOD + "response=" + response);
        } catch (Exception ex) {
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    /**
     * 16 API Lấy list banner
     *
     * @param limit
     * @param offset
     * @param language
     * @return
     */
    public String wsGetBanner(int limit, int offset, String language) {
        String rs = "";
        List<CmsTelemorBanner> lstBanner = new ArrayList<>();
        String LOG_PFIX_METHOD = "wsGetBanner";
        JsonObject jobResult = new JsonObject();
        try {
            String key = String.format(IKey.REDIS_TELEMOR_GET_BANNER, offset, limit);
            // String resultRedis =
            // String.valueOf(redisService.getRedisUICluster().opsForHash().get(key,"result"));
            String resultRedis = "";
            try {
                resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "result");
            } catch (Exception ex) {
                logger.error(LOG_PFIX_METHOD + "|ERROR", ex);
                resultRedis = "";
            }
            if (StringUtils.isEmpty(resultRedis)) {

                logger.info("DEBUG_KK:  loadBannerv2");
                lstBanner = bannerDao.loadBannerv2(offset, limit, language);
                if (lstBanner != null & lstBanner.size() > 0) {
                    redisService.getRedisUICluster().opsForHash().put(key, "result", new Gson().toJson(lstBanner));
                    redisService.getRedisUICluster().expire(key, 30, TimeUnit.MINUTES);
                    logger.info(LOG_PFIX_METHOD + "|key|" + key + "|set data to redis|" + new Gson().toJson(lstBanner));
                } else {
                    logger.error("language: {}, offset: {}, limit {} ==> NULL", language, offset, limit);
                }
            } else {
                lstBanner = new Gson().fromJson(resultRedis, new TypeToken<List<CmsTelemorBanner>>() {
                }.getType());
                logger.info(LOG_PFIX_METHOD + "|key|" + key + "|get data from redis|" + new Gson().toJson(lstBanner));
            }
        } catch (Exception ex) {
            logger.error(LOG_PFIX_METHOD + "|ERROR", ex);
            // response = responseFail();
        }
        jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
        jobResult.add("result", new Gson().toJsonTree(lstBanner));
//        logger.info(LOG_PFIX_METHOD + " Response|" + jobResult.toString());
        rs = jobResult.toString();
        return rs;
    }

    public String getBannerHome(String msisdn, String position) {
        List<AppBanner> list = new ArrayList<>();
        String key = "ListBanner:" + position;
        String redisResult = "";
        long start = System.currentTimeMillis();
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception e) {
            logger.error("getBannerHome|Exception|" + e.getMessage(), e);
            redisResult = "";
        }
        if (StringUtils.isEmpty(redisResult)) {
            list = bannerDao.loadAppBannerHome(position);
            if (list.size() > 0) {
                redisService.getRedisUICluster().opsForHash().get(key, "data");
                redisService.getRedisUICluster().expire(key, 10, TimeUnit.MINUTES);
                long proc = System.currentTimeMillis() - start;
                logger.info("getBannerHome|PutDATAToRedis|Msisdn|" + msisdn + "|Key|" + key + "|ExecuteTime|" + proc);
            }
        } else {
            list = new Gson().fromJson(redisResult, new TypeToken<List<AppBanner>>() {
            }.getType());
            long proc = System.currentTimeMillis() - start;
            logger.info("getBannerHome|GetDATAFromRedis|Msisdn|" + msisdn + "|Key|" + key + "|ExecuteTime|" + proc);
        }
        JsonObject jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
        jobResult.add("result", new Gson().toJsonTree(list));
        return jobResult.toString();
    }

    public JsonObject getBanner(String msisdn, String revision, String clientType, String position, boolean clear, String remoteIp) throws UnsupportedEncodingException {
        List<AppBanner> lstBanner = new ArrayList<>();
        String key = "listBanner:" + position;
        try {
            String resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "result");
            if (StringUtils.isEmpty(resultRedis) || clear) {
                lstBanner = bannerDao.loadAppBanner(position);
                if (lstBanner.size() > 0) {
                    redisService.getRedisUICluster().opsForHash().put(key, "result", new Gson().toJson(lstBanner));
                    redisService.getRedisUICluster().expire(key, 30, TimeUnit.MINUTES);
                }
            } else {
                lstBanner = new Gson().fromJson(resultRedis, new TypeToken<List<AppBanner>>() {
                }.getType());
            }

            Collections.shuffle(lstBanner);
        } catch (Exception e) {
            logger.error("getBanner|Exception|Msisdn|" + msisdn + "|position|" + position + "|" + e.getMessage(), e);
        }
        logger.info("getBanner|Msisdn|" + msisdn + "|Revision|" + revision + "|Position|" + position + "|Key|" + key);
        JsonObject jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
        jobResult.add("result", new Gson().toJsonTree(lstBanner));
        return jobResult;
    }

    public Game_Html5 getGamehtml(int gameid) {
        String key = String.format("GameHtml5:%s", gameid);
        Game_Html5 game = new Game_Html5();
        String redisResult = "";
        long start = System.currentTimeMillis();
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception e) {
            logger.error("getGameHtml5|Exception|" + e.getMessage(), e);
            redisResult = "";
        }
        if (StringUtils.isEmpty(redisResult)) {
            game = gameDao.getGame(gameid);
            if (game != null) {
                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(game));
                redisService.getRedisUICluster().expire(key, 1, TimeUnit.HOURS);
                long proc = System.currentTimeMillis() - start;
                logger.info("getGameHtml5|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
            }
        } else {
            game = new Gson().fromJson(redisResult, Game_Html5.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getGameHtml5|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
        }
        return game;
    }

    public int getCurrentVersion(String client_type) {
        String key = "LatestVersion:" + client_type;
        long start = System.currentTimeMillis();
        String redisResult = "";
        try {
            redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
        } catch (Exception e) {
            logger.error("checkVersion|Exception|" + e.getMessage(), e);
            redisResult = "";
        }
        //logger.info("getCurrentVersion|" + redisResult);
        // check null
        if (StringUtils.isEmpty(redisResult)) {
            int ver = bannerDao.getCurrentVersionDao(client_type);
            if (ver > 0) {
                redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(ver));
                redisService.getRedisUICluster().expire(key, 5, TimeUnit.HOURS);
                long proc = System.currentTimeMillis() - start;
                logger.info("getCurrentVersion|PutDATAToRedis|Key|" + key + "|DATA|" + ver + "|ExecuteTime|" + proc);
            }
            return ver;
        } else {
            long proc = System.currentTimeMillis() - start;
            int version = new Gson().fromJson(redisResult, Integer.class);
            logger.info("getCurrentVersion|GetDATAFromRedis|Key|" + key + "|DATA|" + version + "|ExecuteTime|" + proc);
            return version;
        }
    }

    public String wsGetNearestStores(String longitude, String latitude) {
        String rs = "";
        List<TelemorStore> telemorStoreList = new ArrayList<>();
        String LOG_PFIX_METHOD = "wsGetBanner";
        JsonObject jobResult = new JsonObject();
        try {
            telemorStoreList = telemorApiDao.getAllStoreList();
            jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
            jobResult.add("result", new Gson().toJsonTree(telemorStoreList));
        } catch (Exception ex) {
            logger.error(LOG_PFIX_METHOD + "|ERROR", ex);
            return responseFail();
        }
        // logger.info(LOG_PFIX_METHOD + " Response|" + jobResult.toString());
        rs = jobResult.toString();
        return rs;
    }

    private String responseFail() {
        String rs = "";
        String LOG_PFIX_METHOD = "responseFail";
        try {
            JsonObject job = new JsonObject();
            job = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            rs = job.toString();
        } catch (Exception ex) {
            logger.error(LOG_PFIX_METHOD + "|ex|" + ex.getMessage(), ex);
        }
        return rs;
    }

    public String getListVas(String msisdn, String vasType, String language) {
        String response = "";
        String nameMethod = "getListVas";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_LIST_VAS();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|START");
        try {
            long start = System.currentTimeMillis();
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("vasType", vasType);
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|END|" + proc);
        } catch (Exception ex) {
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    public String getBalanceInfo(String msisdn, String language) throws UnknownHostException {
        long start = System.currentTimeMillis();
        JsonObject objResult;
        String response = "";
        String nameMethod = "getBalanceInfo";
        String code = "-1";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_BALANCE_INFO();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);


            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }


            if (StringUtils.isNotEmpty(response)) {
                JsonObject obj = new Gson().fromJson(response, JsonObject.class);
                code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("0".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    if (obj.has("listBalances")) {
                        JsonArray listBalances = new JsonArray();
                        try {
                            listBalances = obj.get("listBalances").getAsJsonArray();
                        } catch (Exception e) {
                        }
                        objResult.add("data", listBalances);
                    }
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getBalanceInfo", msisdn, "1", code);
        } catch (Exception ex) {
            ReengUtils.logKpiSelfcare(start, "getBalanceInfo", msisdn, "0", code);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        response = objResult.toString();
        return response;
    }

    public String getVasInfo(String msisdn, String packageName, String language) {
        String response = "";
        String nameMethod = "getVasInfo";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_VAS_INFO();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|Package|" + packageName + "|START");
        JsonObject objResult = new JsonObject();
        long start = System.currentTimeMillis();
        String code = "-1";

        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("packName", packageName);
            jobMain.addProperty("language", language);
            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            logger.info(LOG_PFIX_METHOD + " response=" + response + "|" + msisdn);
            if (StringUtils.isNotEmpty(response)) {
                JsonObject obj = new Gson().fromJson(response, JsonObject.class);
                code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("0".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    if (obj.has("vasPck")) {
                        JsonObject listBalances = new JsonObject();
                        try {
                            listBalances = obj.get("vasPck").getAsJsonObject();
                        } catch (Exception e) {
                        }
                        objResult.add("data", listBalances);
                    }
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|Package|" + packageName + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getVasInfo", msisdn, "1", code);

        } catch (Exception ex) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            ReengUtils.logKpiSelfcare(start, "getVasInfo", msisdn, "0", code);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        response = objResult.toString();
        return response;
    }

    public String registerMps(String msisdn, String shortCode, String content, String language) {
        String response = "";
        String nameMethod = "registerMps";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_REGISTER_MPS();
        JsonObject objResult = new JsonObject();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|" + url + "|START");

        String code_log = "";
        String mess_log = "";
        long start = System.currentTimeMillis();
        String code = "-1";
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("shortCode", shortCode);
            jobMain.addProperty("content", content);
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            logger.info(LOG_PFIX_METHOD + " response=" + response + "|" + msisdn);

//            response = postMethod.getResponseBodyAsString();
//            logger.info(LOG_PFIX_METHOD + "response=" + response + "|" + msisdn);

            if (StringUtils.isNotEmpty(response)) {
                JsonObject obj = new Gson().fromJson(response, JsonObject.class);
                // String code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                code = obj.get("responseCode").getAsString();
                code_log = code;
                mess_log = desc;
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("200".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                } else {
                    objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            // insert log reg
            try {
                telemorApiDao.insertLogRegMps(getMsisdnLumitel(msisdn), shortCode, content, code_log, mess_log);
            } catch (Exception e) {
                logger.error(e);
            }

            ReengUtils.logKpiSelfcare(start, "registerMps", msisdn, "1", code);
        } catch (Exception ex) {
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            ReengUtils.logKpiSelfcare(start, "registerMps", msisdn, "0", code);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        response = objResult.toString();
        return response;
    }

    public String getCampaignInfo(String msisdn, String language) {
        String response = "";
        String nameMethod = "getCampaignInfo";
        String LOG_PFIX_METHOD = nameMethod;
        language = language.isEmpty() ? "en" : language;
        long start = System.currentTimeMillis();
        String code = "-1";
        JsonObject objResult = new JsonObject();
        String url = timorCfg.get_VAS_API_GET_CAMPAIGN_INFO();
        PostMethod postMethod = null;

        logger.info(LOG_PFIX_METHOD + "|" + url + "|START");

        String code_log = "";
        String mess_log = "";
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
//			logger.info(LOG_PFIX_METHOD + "response=" + response + "|" + msisdn);

            response = postMethod.getResponseBodyAsString();
            logger.info(LOG_PFIX_METHOD + "response=" + response + "|" + msisdn);

            if (StringUtils.isNotEmpty(response)) {
                JsonObject obj = new Gson().fromJson(response, JsonObject.class);
                // String code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                code = obj.get("responseCode").getAsString();
                JsonArray jsonArray = new JsonArray();
                try {
                    if (obj.get("lstCampaign") != null)
                        jsonArray = obj.get("lstCampaign").getAsJsonArray();
                } catch (Exception e) {
                    logger.error(response + " --> getCampaignInfo: " + e.getMessage(), e);
                }

//				code_log = code;
//				mess_log = desc;
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("200".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    objResult.add("data", jsonArray);
                } else {
                    objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }

            ReengUtils.logKpiSelfcare(start, "getCampaignInfo", msisdn, "1", code);
        } catch (Exception ex) {
            ReengUtils.logKpiSelfcare(start, "getCampaignInfo", msisdn, "0", code);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        response = objResult.toString();
        return response;
    }

    public String loyaltyGetProductConfig() {
        String resultString = "";
        String url = timorCfg.get_LOYALTY_GET_PRODUCT_CONFIG_API();
        GetMethod getMethod = null;
        long start = System.currentTimeMillis();
        try {
//            java.net.URI uri = new URIBuilder(url).build();
//            getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//            httpclient.executeMethod(getMethod);
//            String response = IOUtils.toString(getMethod.getResponseBodyAsStream(), "UTF-8");
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
//            int statusCode = getMethod.getStatusCode();
            long proc = System.currentTimeMillis() - start;
            logger.info("loyaltyGetProductConfig|Response: " + response + "|statusCode=" + response.getStatusCode() + "|ExecuteTime|" + proc);
            resultString = response.getBody();
        } catch (Exception ex) {
            logger.error("loyaltyGetProductConfig|Exception|" + ex.getMessage(), ex);
        }
        return resultString;
    }

    public String loyaltyRedeemPoint(LoyaltyDto.RedeemPoint point) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_REDEEM_POINT_API(), point);
    }

    public String loyaltyChangeProduct(LoyaltyDto.ChangeProduct product) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_CHANGE_PRODUCT_API(), product);
    }

    public String loyaltyGetConfig(LoyaltyDto.Phone phoneNumber) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_GET_CONFIG_API(), phoneNumber);
    }

    public String loyaltyGetConfigDetail(LoyaltyDto.Phone phoneNumber) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_GET_CONFIG_DETAIL_API(), phoneNumber);
    }

    public String loyaltyBuyPackage(LoyaltyDto.ChangeProduct buyPackage) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_BUY_PACKAGE_API(), buyPackage);
    }

    public String loyaltyBuyPackageV2(LoyaltyDto.ChangeProduct buyPackage) {
        return callLoyaltyAPIV2(timorCfg.get_LOYALTY_BUY_PACKAGE_APIV2(), buyPackage);
    }

    public String loyaltyTopUpPayByCard(LoyaltyDto.TopupBuyCard topupBuyCard) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_TOPUP_BUY_CARD_API(), topupBuyCard);
    }

    public String loyaltyBoundData(LoyaltyDto.Phone topupBuyCard) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_BONUS_200MB_API(), topupBuyCard);
    }

    private String callLoyaltyAPI(String url, Object object) {
        String response = "";
        String bodyRequest = "";
        PostMethod postMethod = null;
        logger.info(url + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            bodyRequest = new Gson().toJson(object);
            logger.info("callLoyaltyAPI|Msisdn|" + bodyRequest);

            StringRequestEntity requestEntity = new StringRequestEntity(bodyRequest, "application/json", "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }

            logger.info("callLoyaltyAPI|Msisdn|" + bodyRequest + "|response=" + response);
        } catch (Exception ex) {
            logger.error(bodyRequest + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            response = "{}";
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    private String callLoyaltyAPIV2(String url, Object object) {
        String response = "";
        String bodyRequest = "";
        PostMethod postMethod = null;
        logger.info(url + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            bodyRequest = new Gson().toJson(object);
            logger.info("jsonRequest|" + bodyRequest);

            StringRequestEntity requestEntity = new StringRequestEntity(bodyRequest, "application/json", "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);

            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }

            // logger.info(LOG_PFIX_METHOD + "response=" + response);
        } catch (Exception ex) {
            logger.error(bodyRequest + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
            response = "{}";
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return response;
    }

    public String loyaltyGetVourcherConfig(String language) {
        String resultString = "";
        String url = timorCfg.get_LOYALTY_GET_VOUCHER_CONFIG_API() + language;
        GetMethod getMethod = null;
        try {
            URI uri = new URIBuilder(url).build();
            getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
            httpclient.executeMethod(getMethod);

            String response = IOUtils.toString(getMethod.getResponseBodyAsStream(), "UTF-8");

            int statusCode = getMethod.getStatusCode();

//			logger.info("[loyaltyGetVourcherConfig]  Response: " + response + "|statusCode=" + statusCode);
            resultString = response;
        } catch (Exception ex) {
            logger.info(ex);
        }
        return resultString;
    }

    public String loyaltyBuyVoucher(LoyaltyDto.BoughtVoucher req) {
        return callLoyaltyAPI(timorCfg.get_LOYALTY_BUY_VOUCHER_API(), req);
    }

    public String getPointTransferHistory(String username) {
        String resultString = "";
        String url = timorCfg.get_LOYALTY_GET_POINT_TRANSFER_HISTORY_API() + username;
        GetMethod getMethod = null;
        try {
            URI uri = new URIBuilder(url).build();
            getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
            httpclient.executeMethod(getMethod);

            String response = IOUtils.toString(getMethod.getResponseBodyAsStream(), "UTF-8");

            int statusCode = getMethod.getStatusCode();

//			logger.info("[loyaltyGetVourcherConfig]  Response: " + response + "|statusCode=" + statusCode);
            resultString = response;
        } catch (Exception ex) {
            logger.info(ex);
        }
        return resultString;
    }


    private int convertResponseCode(String sCode) {
        if (org.springframework.util.StringUtils.isEmpty(sCode)) {
            return -1;
        }
        if ("0".equals(sCode) || "000".equals(sCode)) {
            return 200;
        }
        return ReengUtils.stringToInt(sCode, -1);
    }

    public String getBonusBuyPackage(String pkn) {
        Map<String, String> map = new HashMap<>();
//        map.put("DF", "200MB");
//        map.put("FB2", " and get bonus 15% free to Promotion account");
//        map.put("D1", "200MB");
//        map.put("4G1", "500MB");
//        map.put("DJ", " and get bonus 3$ free to Promotion account");
//        map.put("PJ", " and get bonus 3$ free to Promotion account");
//        map.put("DU", "$0.90");
//        map.put("DU4G7", "");
//        map.put("GO", "$11.25");
//        map.put("DI", "$22.5");
//        map.put("KING", "$35");
//        map.put("F10", "0,1$");
//        map.put("F20", "0,2$");
//        map.put("VJ", "1$");
//        map.put("DY", " and get bonus 15% free to Promotion account");
//        map.put("DIAMOND", "");
//        map.put("GOLD", "");
//        map.put("DU7", "$4.50");
        String key = "getBonusBuyPackage";
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                List<PackageInfo> list = bannerDao.getListPackageInfo();
                for (PackageInfo p : list) {
                    if (p.getBonus() != null)
                        map.put(p.getPackageName(), p.getBonus());
                }
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(map));
                }
            } else {
                TypeToken<Map<String, String>> token = new TypeToken<Map<String, String>>() {
                };
                map = new Gson().fromJson(redisResult, token.getType());
            }
        } catch (Exception e) {
            logger.error("getBonusBuyPackage|Package|" + pkn + "|Exception|" + e.getMessage(), e);
        }
        return map.get(pkn);
    }

    public String getExpireBonusBuyPackage(String pkn) {
        Map<String, String> map = new HashMap<>();
//        map.put("DF", "24 hours");
//        map.put("FB2", "15 days");
//        map.put("D1", "24 hours");
//        map.put("4G1", "24 hours");
//        map.put("DJ", "7 days");
//        map.put("DY", "7 days");
//        map.put("PJ", "7 days");
//        map.put("DU", "24 hours");
//        map.put("DU4G7", "7 days");
//        map.put("GO", "10 days");
//        map.put("DI", "30 days");
//        map.put("KING", "30 days");
//        map.put("F10", "10 mu");
//        map.put("F20", "0,2$");
//        map.put("VJ", "1$");
//        map.put("DIAMOND", "30 days");
//        map.put("GOLD", "30 days");
//        map.put("DU7", "7 days");
        String key = "getExpireBonusBuyPackage";
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                List<PackageInfo> list = bannerDao.getListPackageInfo();
                for (PackageInfo p : list) {
                    if (p.getExpired() != null)
                        map.put(p.getPackageName(), p.getExpired());
                }
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(map));
                }
            } else {
                TypeToken<Map<String, String>> token = new TypeToken<Map<String, String>>() {
                };
                map = new Gson().fromJson(redisResult, token.getType());
            }
        } catch (Exception e) {
            logger.error("getExpireBonusBuyPackage|Package|" + pkn + "|Exception|" + e.getMessage(), e);
        }
        return map.get(pkn);
    }

    private String getPromotionBuyPackage(String pkn) {
        Map<String, String> map = new HashMap<>();
        map.put("DU", "10%");
        map.put("DI", "25%");
        map.put("KING", "30%");
        map.put("GO", "25%");
        map.put("DU7", "10%");

        return map.get(pkn);
    }

    private String getPackageName(String pkn) {
        Map<String, String> map = new HashMap<>();
        map.put("DU", "DU");
        map.put("DI", "DIAMOND");
        map.put("KING", "KING");
        map.put("GO", "GOLD");
        map.put("DU7", "DU7");

        return map.get(pkn);
    }

    public Message makeOAWithoutDeepLink(String to, String content) {
        String oa_template = "<message id=\"__MESSAGE_ID__\" from=\"support_telemor@offical.reeng/reeng\" to=\"__TO__@reeng/reeng\" type=\"offical\" subtype=\"__SUBTYPE__\"  expired=\"__EXPIRED__\"><body><![CDATA[__CONTENT__]]></body><name>MyTelemor</name><officalname>MyTelemor</officalname></message>";
        Calendar now = Calendar.getInstance();
        now.add(Calendar.DATE, 15);
        oa_template = oa_template.replace("__MESSAGE_ID__", ReengStringUtils.randomString(10));
        oa_template = oa_template.replace("__TO__", to);
        oa_template = oa_template.replace("__SUBTYPE__", "text");
        oa_template = oa_template.replace("__EXPIRED__", now.getTimeInMillis() + "");
        oa_template = oa_template.replace("__CONTENT__", content);
        return new Message(oa_template.getBytes(), new MessageProperties());
    }

    private void sendOA(String sender, String kakoakMsg) {
        // check oa setup
        OASetupEntity oaSetupEntity = oaSetupDao.getOaSetup(sender, "support_telemor");
        if (oaSetupEntity.getStatus().equals("1")) {
            Message oaMessage = makeOAWithoutDeepLink(sender, kakoakMsg);
            rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), oaMessage);
            logger.info("sendOA|" + sender + "|oaMessage|" + oaMessage.toString() + "|kakoakMsg|" + kakoakMsg);
        } else {
            logger.warn("sendOA|Msisdn|" + sender + "|Turn off oa");
        }
    }

    public String synBalanceInfo(String msisdn, String lang) throws UnknownHostException, ParseException {
        String result = "";
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new Gson().fromJson(getBalanceInfoV2(msisdn, lang), JsonObject.class);
        JsonObject jsonObject1 = new JsonObject();
        String bonusType = "|10|15|17|22|23|26|28|33|37|38|44|50|52|53|57|58|59|60|61|";
        String dataType = "|12|13|18|19|24|34|39|41|43|45|46|";
        String dataUnlimited = "|HH|HD|DU|DU4G|DU4G7|DU7|DU4G30|DU30|DN1|DUMAX|KING|DIAMOND|GOLD|";
        try {
            Map<Integer, JsonObject> map = new HashMap<>();
            initMap(map);
            boolean hasDataUnlimited = false;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd hh:mm:ss");
            SimpleDateFormat sdf1 = new SimpleDateFormat("MM/dd/yyyy hh:mm:ss aaa");
//            logger.info("Test!!!" + jsonObject.has("pckInfor"));
            JsonObject pckInfor = new JsonObject();
            int is_dataPackage = 0;

            if (jsonObject.has("pckInfor")) {
                pckInfor = jsonObject.get("pckInfor").getAsJsonObject();
                String dataPackage = pckInfor.get("dataPackage").getAsString();
                String[] listdata = dataPackage.split("\\&");
                int lastIndex = listdata.length - 1;
                String date = pckInfor.get("dateExpire").getAsString();
                String[] dateExpire = date.split("\\&");
                Date date1 = sdf.parse(dateExpire[dateExpire.length - 1]);
                String expireDate = sdf1.format(date1);
                logger.info("synBalanceInfo|Name Balance|" + listdata[lastIndex] + "|expireTime|" + expireDate);
                if (dataUnlimited.contains("|" + listdata[lastIndex] + "|")) {
                    JsonObject dataUnlimit = new JsonObject();
                    String balance = listdata[lastIndex];
                    if ("|KING|".contains(listdata[lastIndex])) {
                        balance = "The King";
                    } else if ("|DIAMOND|".contains(listdata[lastIndex])) {
                        balance = "Diamond";
                    } else if ("|Gold|".contains(listdata[lastIndex])) {
                        balance = "Gold";
                    }
                    dataUnlimit.addProperty("balance", "Unlimited");
                    dataUnlimit.addProperty("balanceName", balance);
                    dataUnlimit.addProperty("expireTime", expireDate);
                    dataUnlimit.addProperty("priority", 4);
                    dataUnlimit.addProperty("unit", "MB");
                    dataUnlimit.addProperty("balanceTypeId", 4);
                    map.put(4, dataUnlimit);
                    hasDataUnlimited = true;
                    is_dataPackage = 1;
                }

            }
            if (jsonObject.has("data")) {
                JsonArray jsonArray = jsonObject.getAsJsonArray("data");
                for (int i = 0; i < jsonArray.size(); i++) {
                    JsonObject json = jsonArray.get(i).getAsJsonObject();
                    if ("|1|".contains("|" + json.get("balanceTypeId").getAsString() + "|")) { // TYPE 1, TKG
                        if (map.containsKey(1)) {
                            JsonObject jsonMap = map.get(1);
                            String balance = getTotalBalance(json.get("balance").getAsString(), jsonMap.get("balance").getAsString());
                            String expireTime = getDate(json.get("expireTime").getAsString(), jsonMap.get("expireTime").getAsString());
                            jsonMap.addProperty("expireTime", expireTime);
                            jsonMap.addProperty("balance", balance);
//                            jsonMap.addProperty("type", "Basic balance");
                            map.put(1, jsonMap);
                        } else {
                            map.put(1, json);
                        }
                    } else if (dataType.contains("|" + json.get("balanceTypeId").getAsString() + "|") && hasDataUnlimited == false) { // TYPE 2, DATA
                        logger.info("synBalanceInfo|Data connect");
                        if (map.containsKey(2)) {
                            JsonObject jsonMap = map.get(2);
                            String balance = getTotalBalance(json.get("balance").getAsString(), jsonMap.get("balance").getAsString());
                            String expireTime = getDate(json.get("expireTime").getAsString(), jsonMap.get("expireTime").getAsString());
                            jsonMap.addProperty("expireTime", expireTime);
                            jsonMap.addProperty("balance", balance);
                            float dataBalance = Float.parseFloat(balance);
                            if (dataBalance > 0) {
                                is_dataPackage = 1;
                            }
//                            jsonMap.addProperty("type", "Data");
                            map.put(2, jsonMap);
                        } else {
                            map.put(2, json);
                        }
                    } else if (bonusType.contains("|" + json.get("balanceTypeId").getAsString() + "|")) { //TYPE 4, BONUS
                        if (map.containsKey(3)) {
                            JsonObject jsonMap = map.get(3);
                            String balance = getTotalBalance(json.get("balance").getAsString(), jsonMap.get("balance").getAsString());
                            String expireTime = getDate(json.get("expireTime").getAsString(), jsonMap.get("expireTime").getAsString());
                            jsonMap.addProperty("expireTime", expireTime);
                            jsonMap.addProperty("balance", balance);
//                            jsonMap.addProperty("type", "Bonus balance");
                            map.put(3, jsonMap);
                        } else {
                            map.put(3, json);
                        }
                    }
                }
            }
            jsonObject1.addProperty("code", 200);
            jsonObject1.addProperty("desc", "Get balance success");
            jsonObject1.addProperty("message", "Get balance success");
            JsonArray jsonArray1 = new JsonArray();
            if (map.containsKey(4)) map.remove(2);
            for (Integer i : map.keySet()) {
                jsonArray1.add(map.get(i));
            }
//            jsonArray1.add(pckInfor);
            jsonObject1.add("data", jsonArray1);
            jsonObject1.addProperty("is_data", is_dataPackage);
            long proc = System.currentTimeMillis() - start;
            logger.info("synBalanceInfo|Msisdn|" + msisdn + "|Language|" + lang + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("synBalanceInfo|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        result = jsonObject1.toString();
        return result;
    }

    private String getDate(String date1, String date2) throws ParseException {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy hh:mm:ss aaa");
        Date date_1 = sdf.parse(date1);
        Date date_2 = sdf.parse(date2);
        if (date_1.compareTo(date_2) == 1) return date1;
        else return date2;
    }

    private String getTotalBalance(String balance1, String balance2) {
        String result = "0";
        double balance_1 = Double.parseDouble(balance1.replaceAll(",", ""));
        double balance_2 = Double.parseDouble(balance2.replaceAll(",", ""));
        result = String.valueOf(Math.round((balance_1 + balance_2) * 100.0) / 100.0);
        return result;
    }

    private void initMap(Map<Integer, JsonObject> map) {
        JsonObject basicBalance = new JsonObject();
        // basic balance
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy hh:mm:ss aaa");
        basicBalance.addProperty("balance", "0");
        basicBalance.addProperty("balanceName", "Basic balance");
        basicBalance.addProperty("expireTime", sdf.format(new Date()));
        basicBalance.addProperty("priority", 1);
        basicBalance.addProperty("unit", "USD");
        basicBalance.addProperty("balanceTypeId", 1);
        map.put(1, basicBalance);
        // data balance
        JsonObject dataBalance = new JsonObject();
        dataBalance.addProperty("balance", "0");
        dataBalance.addProperty("balanceName", "Data balance");
        dataBalance.addProperty("expireTime", sdf.format(new Date()));
        dataBalance.addProperty("priority", 2);
        dataBalance.addProperty("unit", "MB");
        dataBalance.addProperty("balanceTypeId", 2);
        map.put(2, dataBalance);

        // promo balance
        JsonObject promoBalance = new JsonObject();
        promoBalance.addProperty("balance", "0");
        promoBalance.addProperty("balanceName", "Promo balance");
        promoBalance.addProperty("expireTime", sdf.format(new Date()));
        promoBalance.addProperty("priority", 3);
        promoBalance.addProperty("unit", "USD");
        promoBalance.addProperty("balanceTypeId", 3);
        map.put(3, promoBalance);

    }

    public String getBalanceInfoV2(String msisdn, String language) throws UnknownHostException {
        long start = System.currentTimeMillis();
        JsonObject objResult = new JsonObject();
        String response = "";
        String nameMethod = "getBalanceInfoV2";
        String code = "-1";
        String LOG_PFIX_METHOD = nameMethod;
        String url = timorCfg.get_VAS_API_GET_BALANCE_INFO();
        PostMethod postMethod = null;
        logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|START");
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("phoneNumber", getMsisdnLumitel(msisdn));
            jobMain.addProperty("language", language);

            logger.info(LOG_PFIX_METHOD + "|jsonRequest|" + jobMain.toString());

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);


            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }

            if (StringUtils.isNotEmpty(response)) {
                JsonObject obj = new Gson().fromJson(response, JsonObject.class);
                code = obj.get("errorCode").getAsString();
                String desc = obj.get("message").getAsString();
                objResult = getResult(NumberUtils.toInt(code), desc, desc);
                if ("0".equals(code)) {
                    objResult = getResult(CODE_SUCCESS_MOCHA, desc, desc);
                    if (obj.has("listBalances")) {
                        JsonArray listBalances = new JsonArray();
                        try {
                            listBalances = obj.get("listBalances").getAsJsonArray();
                        } catch (Exception e) {
                        }
                        objResult.add("data", listBalances);
                    }
                    if (obj.has("pckInfor")) {
                        JsonObject jsonObject = obj.get("pckInfor").getAsJsonObject();
                        objResult.add("pckInfor", jsonObject);
                    }
                }
            } else {
                objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            }
            long proc = System.currentTimeMillis() - start;
            logger.info(LOG_PFIX_METHOD + "|Msisdn|" + msisdn + "|END|" + proc);
            ReengUtils.logKpiSelfcare(start, "getBalanceInfo", msisdn, "1", code);
        } catch (Exception ex) {
            ReengUtils.logKpiSelfcare(start, "getBalanceInfo", msisdn, "0", code);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
            logger.error(LOG_PFIX_METHOD + "|" + msisdn + "|" + response + "|ERROR|ex=", ex.getMessage(), ex);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        response = objResult.toString();
        return response;
    }

    public JsonObject getBannerV2(String msisdn, String revision, String clientType, String position, boolean clear, String remoteIp) throws UnsupportedEncodingException {
        List<AppBanner> lstBanner = new ArrayList<>();
        String key = "listBanner:" + position;
        try {
            String resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "result");
            if (StringUtils.isEmpty(resultRedis) || clear) {
                lstBanner = bannerDao.loadAppBanner(position);
                if (lstBanner.size() > 0) {
                    redisService.getRedisUICluster().opsForHash().put(key, "result", new Gson().toJson(lstBanner));
                    redisService.getRedisUICluster().expire(key, 30, TimeUnit.MINUTES);
                }
            } else {
                lstBanner = new Gson().fromJson(resultRedis, new TypeToken<List<AppBanner>>() {
                }.getType());
            }
        } catch (Exception e) {
            logger.error("getBannerV2|Exception|Msisdn|" + msisdn + "|position|" + position + "|" + e.getMessage(), e);
        }

        logger.info("getBannerV2|Msisdn|" + msisdn + "|Revision|" + revision + "|Position|" + position + "|Key|" + key);
        for (AppBanner appBanner : lstBanner) {
            if ("flash10".equals(appBanner.getBnPosition())) {
                //logger.info("make a token: {}, {}", msisdn, remoteIp);

                if (appBanner.getDeepLink().startsWith("http")) {
                    String dataEnc = XXTea.encryptToBase64String(msisdn + "|" + remoteIp, "wnsnf87b6u");

                    String token = URLEncoder.encode(dataEnc, "utf-8");

                    String tokenEncode = URLEncoder.encode("?token=" + token, "utf-8");

                    String url = appBanner.getDeepLink() + tokenEncode;

                    appBanner.setDeepLink(url);
                } else if (appBanner.getDeepLink().startsWith("kakoak://webapp?")) {

                    String dataUri = appBanner.getDeepLink().substring("kakoak://webapp?".length());

                    String dataEnc = XXTea.encryptToBase64String(msisdn + "|" + remoteIp, "wnsnf87b6u");

                    String token = URLEncoder.encode(dataEnc, "utf-8");
//					String tokenEncode = URLEncoder.encode("?token=" + token, "utf-8");

                    String[] pairs = dataUri.split("&");

                    Map<String, String> query_pairs = new LinkedHashMap<String, String>();
                    for (String pair : pairs) {
                        int idx = pair.indexOf("=");
                        try {
                            query_pairs.put(URLDecoder.decode(pair.substring(0, idx), "UTF-8"), URLDecoder.decode(pair.substring(idx + 1), "UTF-8"));
                        } catch (UnsupportedEncodingException e) {
                            e.printStackTrace();
                        }
                    }

                    String new_uri = "";
                    for (String k : query_pairs.keySet()) {
                        String value = query_pairs.get(k);
//						logger.info("===> BANNER URL: " + k + " ==> " + value);
                        if ("ref".equalsIgnoreCase(k)) {
                            new_uri = "&" + "ref=" + URLEncoder.encode(value + "?token=" + token, "utf-8");
//							logger.info("===> BANNER URL: " + new_uri);
                        } else {
                            new_uri = "&" + k + "=" + URLEncoder.encode(value, "utf-8");
                        }
                    }

                    String new_deeplink = "kakoak://webapp?" + new_uri;

//					logger.info("===> BANNER URL: " + new_deeplink);

                    appBanner.setDeepLink(new_deeplink);

                } else if (appBanner.getDeepLink().startsWith("kakoak://gamehtml?")) {
                    String Domain = "http://kakoakgames.ringme.vn";
                    String data = appBanner.getDeepLink().substring("kakoak://gamehtml?".length());
                    String string[] = data.split("\\=");
                    int game_id = Integer.parseInt(string[1]);
                    logger.info("getBanner|ClientType|" + clientType + "|Revision|" + revision + "|GameID|" + game_id);
                    int game_revision = getCurrentVersion("gamehtml5".toUpperCase(Locale.ROOT));
                    int myVersion = Integer.parseInt(revision);
                    if (myVersion >= game_revision) {
                        Game_Html5 game = getGamehtml(game_id);
                        game.setLink(Domain + game.getLink());
                        game.setFont(Domain + game.getFont());
                        String dataUri = "link=" + URLEncoder.encode(game.getLink(), "utf-8") +
                                "&title=" + URLEncoder.encode(game.getName(), "utf-8") +
                                "&font=" + URLEncoder.encode(game.getFont(), "utf-8") +
                                "&gameID=" + URLEncoder.encode(String.valueOf(game_id), "utf-8");

                        String new_deeplink = "kakoak://gamehtml?" + dataUri;

                        appBanner.setDeepLink(new_deeplink);
                    } else {
                        //appBanner.setDeepLink(storeLink);
                        appBanner.setDeepLink("kakoak://update");
                    }
                } else if (appBanner.getDeepLink().startsWith("kakoak://cinema/movie?") || appBanner.getDeepLink().startsWith("kakoak://luckywheel")
                        && clientType.equalsIgnoreCase("ios")) {
                    lstBanner.remove(appBanner);
                }
            }
            //logger.info("===> BANNER URL: " + msisdn + " ==> " + appBanner.getDeepLink());
        }
        JsonObject jobResult = ReengCode.SUCCESSFUL.getOtpJsonObj();
        jobResult.add("result", new Gson().toJsonTree(lstBanner));
        return jobResult;
    }

    public boolean is4GDO(String msisdn, String lang) {
        boolean result = false;
        if (timorCfg.get_CHECK_4GD0_Msisdn().contains(msisdn)) {
            return result;
        }
        //
        String datapackage = timorCfg.get_CHECK_4GD0();
        try {
            String balanceInfo = getBalanceInfoV2(msisdn, lang);
            JsonObject jsonObject = new Gson().fromJson(balanceInfo, JsonObject.class);
            if (jsonObject.has("pckInfor")) {
                JsonObject jsonObject1 = jsonObject.get("pckInfor").getAsJsonObject();
                String dataPackage = jsonObject1.get("dataPackage").getAsString();
                boolean checkNew = dataPackage.contains("D0") || dataPackage.contains("4GD0") || dataPackage.contains("DADUS0");
                if (checkNew) {
                    String[] data_List = dataPackage.split("\\&");
                    for (String data : data_List) {
                        if (datapackage.contains(data)) {
                            return false;
                        }
                    }
                    logger.info("is4GDO|msisdn|" + msisdn + "|has 4GDO");
                    return true;
                }
            }
        } catch (Exception e) {
            logger.error("is4GDO|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String registerVas(String msisdn, String pkgName, String actionType) {
        String url = timorCfg.get_VAS_API_REGISTER_VAS();
        PostMethod postMethod = null;
        String response = "";
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("msisdn", getMsisdnLumitel(msisdn));
            jobMain.addProperty("serviceid", pkgName);
            jobMain.addProperty("params", actionType);
            jobMain.addProperty("transid", UUID.randomUUID().toString());
            logger.info("registerVas|Msisdn|" + msisdn + "|Request|" + jobMain);
            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);


            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            logger.info("registerVas|Msisdn|" + msisdn + "|Response|" + response);
        } catch (Exception e) {
            logger.error("registerVas|Msisdn|" + msisdn + "|Package|" + pkgName + "|ActionType|" + actionType + "|Exception|" + e.getMessage(), e);
        }
        return response;
    }

    public String regVasV2Test(String msisdn, String vasType, String pkgName, String channel, String actionType, String language) {
        JsonObject objResult;
        try {
            URL url = new URL("http://10.226.232.201:8099/DataWs?wsdl");
            DataWsService dataWsService = new DataWsService(url, new QName("http://process.ws.call.viettel.com/", "DataWsService"));
            DataWs ws = dataWsService.getDataWsPort();
            msisdn = getMsisdnLumitel(msisdn);
            String pass = timorCfg.getVasDataPass();
            String user = timorCfg.getVasDataUser();
            Response response;
            if ("0".equalsIgnoreCase(actionType)) {
                response = ws.unregisterData(user, pass, String.valueOf(System.currentTimeMillis()), msisdn, pkgName, null, "1", "1", "KAKOAK");
            } else {
                response = ws.registerData(user, pass, String.valueOf(System.currentTimeMillis()), msisdn, pkgName, null, "1", "1", "KAKOAK");
            }

            Gson gson = new Gson();

            logger.info("|regVasV2Test|msisdn|" + msisdn + "|" + pkgName + "|" + actionType + "|" + response.getErrCode() + "|" + response.getDescription() + "|" + gson.toJson(response));

            if (response.getErrCode().equals("0")) {
                response.setErrCode("200");
                String message = "";
                String sms = "";
                String msisdnSendOA = "+" + msisdn;
//                if (pkgName.equalsIgnoreCase("DU")) {
//                    message = resourceService.getMessage("reg.package.success-unlimited.du.oa", language, "VN");
//                    sms = resourceService.getMessage("reg.package.success-unlimited.du.sms", language, "VN");
//                } else {
//                    message = resourceService.getMessage("reg.package.success-unlimited", "en", "VN");
//                    message = String.format(message, getPromotionBuyPackage(pkgName), getPackageName(pkgName), getBonusBuyPackage(pkgName));
//                    sms = message;
//                }
                // new message oa
                message = getPackageDesc("MESS");
                message = message.replace("_PACKAGE_NAME_", pkgName) + getPackageDesc(pkgName);
                sms = message;
                sendOA(msisdnSendOA, message);
                logger.info("|regVasV2Test|msisdn|" + msisdn + "|SendOA|" + message);
                String smsMsg = makeSmsMsg(msisdnSendOA, sms);
                MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
                rabbitTemplate.send(appConfig.getOTPQueue(), new Message(smsMsg.getBytes(), prop));
                logger.info("|regVasV2Test|msisdn|" + msisdn + "|SendSMS|queueName|" + appConfig.getOTPQueue() + "|smsMsg|" + smsMsg + "|Message|" + new Message(smsMsg.getBytes(), prop));
            }
            objResult = getResult(Integer.valueOf(response.getErrCode()), response.getDescription(), response.getDescription());

        } catch (Exception e) {
            logger.error(e.getMessage() + "|" + msisdn + "|" + pkgName + "|" + actionType, e);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }

        return objResult.toString();
    }

    public JsonObject getLoyaltyPackageUserUsing(String msisdn, String serviceName) {
        JsonObject objResult;
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
        String soapResponse = "";
        msisdn = getMsisdnLumitelV2(msisdn);
        try {
//            String soapAction = lumitelTopUP.getSoapAction();

            String url = "http://10.226.46.24:8866/apiportal";
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getDataLoyaltyTemplate();
            soapReq = soapReq.replace("#SQL_CODE", "APIPORTAL_SUBCRIBER_VIEW");
            soapReq = soapReq.replace("#APP_CODE", "KAKOAK");
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#SERVICE_NAME", serviceName);
            soapReq = soapReq.replace("#TRANS_ID", UUID.randomUUID().toString());
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            logger.info("getLoyaltyPackageUserUsing|soapRequest|" + soapReq);

            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                logger.info("getLoyaltyPackageUserUsing|soapResponse|" + soapResponse);
            }

            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            JSONObject response = jsonObject.getJSONObject("S:Envelope").getJSONObject("S:Body").getJSONObject("sqlResponse");
            JSONObject apiportal_subcriber_view = jsonObject.getJSONObject("S:Envelope").getJSONObject("S:Body").getJSONObject("sqlResponse").getJSONObject("sqlReturn").getJSONObject("apiportal_subcriber_view");

            response.remove("sqlReturn");
            response.put("apiportal_subcriber_view", apiportal_subcriber_view);
            soapResponse = response.toString();

            logger.info("|getLoyaltyPackageUserUsing|msisdn|" + msisdn + "|" + soapResponse);

        } catch (Exception e) {
            logger.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            objResult = ReengCode.ERROR_INTERNAL.getOtpJsonObj();
        }
        objResult = new Gson().fromJson(soapResponse, JsonObject.class);
        return objResult;
    }

    public JsonObject vasLoyaltyRegister(String msisdn, String serviceName, String action, String point) {
        String rs = "";
        long start = System.currentTimeMillis();
        LoyaltyDto.RedeemPoint redeemPoint = new LoyaltyDto.RedeemPoint();
        redeemPoint.setDatatype("DATA");
        redeemPoint.setPointAmount(Integer.valueOf(point));
        // format msisdn -> last 8 number Example: +67075600203 -> 75600203
        String msisdn_format = Format8Number(msisdn);
        redeemPoint.setIsdn(msisdn_format);
        redeemPoint.setTransferType("POINT");
        redeemPoint.setStaffUser("viettelStaff");
        redeemPoint.setPointId(1000001);
        redeemPoint.setIsSendSms(0);

        String code = "-1";
        try {
            String rsRedeem = loyaltyRedeemPoint(redeemPoint);

            JsonParser parser = new JsonParser();
            JsonObject respObj = (JsonObject) parser.parse(rsRedeem);
            if (respObj.get("code").getAsString().equals("000") || respObj.get("code").getAsString().equals("0")) {
                JSONObject resVasMps = regVasLoyaltyToMps(msisdn, serviceName, action);
                if (!resVasMps.get("responseCode").toString().equals("0")) {
                    String revert = revertPoint4User(msisdn, point);
                    logger.info("REVERT" + revert);
                }
                rs = resVasMps.toString();
                logger.info("vasLoyaltyRegister|msisdn|" + msisdn + "|serviceName|" + serviceName + "|point|" + point + "|Success|Response|" + rs);
            } else rs = "{}";
            ReengUtils.logKpiSelfcare(start, "changeProduct", redeemPoint.getIsdn(), "1", code);
        } catch (Exception e) {
            logger.error("vasLoyaltyRegister|[changeProduct] has exception: " + e.getMessage(), e);
            ReengUtils.logKpiSelfcare(start, "changeProduct", redeemPoint.getIsdn(), "0", code);
            rs = "{}";
        }
        JsonObject result = new Gson().fromJson(rs, JsonObject.class);
        return result;
    }

    private String revertPoint4User(String msisdn, String point) {
        long start = System.currentTimeMillis();
        String url = timorCfg.get_LOYALTY_REVERT_POINT_API();
        PostMethod postMethod = null;
        String response = "";
        try {
            postMethod = new PostMethod(url);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");

            JsonObject jobMain = new JsonObject();
            jobMain.addProperty("isdn", getMsisdnLumitel(msisdn));
            jobMain.addProperty("transTypeId", 1000040);
            jobMain.addProperty("pointAmount", point);
            jobMain.addProperty("transId", System.currentTimeMillis());
            jobMain.addProperty("pointId", 1000001);
            jobMain.addProperty("userSystem", "RevertPoint");

            StringRequestEntity requestEntity = new StringRequestEntity(jobMain.toString(), "application/json",
                    "UTF-8");
            postMethod.setRequestEntity(requestEntity);

            httpclient.executeMethod(postMethod);


            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                response += tmp;
            }
            logger.info("revertPoint4User|Msisdn|" + msisdn + "|point|" + point + "|Response|" + response);
        } catch (Exception e) {
            logger.error("revertPoint4User|Msisdn|" + msisdn + "|point|" + point + "|Exception|" + e.getMessage(), e);
        }
        return response;
    }

    public JSONObject regVasLoyaltyToMps(String msisdn, String serviceName, String action) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
        String soapResponse = "";
        msisdn = getMsisdnLumitelV2(msisdn);
        try {
//            String soapAction = lumitelTopUP.getSoapAction();

            String url = "http://10.226.46.24:8866/apiportal";
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegisLoyaltyTemplate();
//            soapReq = soapReq.replace("#SQL_CODE", "APIPORTAL_SUBCRIBER_VIEW");
//            soapReq = soapReq.replace("#APP_CODE", "LOYALTY");
            soapReq = soapReq.replace("#PARAMS", action);
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            soapReq = soapReq.replace("#TRANSID", UUID.randomUUID().toString());
            soapReq = soapReq.replace("#APP_CODE", "KAKOAK");
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            logger.info("regVasLoyaltyToMps|soapRequest|" + soapReq);
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                logger.info("regVasLoyaltyToMps|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            response = jsonObject.getJSONObject("S:Envelope").getJSONObject("S:Body").getJSONObject("sqlResponse");

            logger.info("|regVasLoyaltyToMps|msisdn|" + msisdn + "|" + response);

        } catch (Exception e) {
            logger.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            soapResponse = String.valueOf(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    public static void main(String[] args) {
        String a = "<?xml version=\"1.0\"?><S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\" ><S:Body><sqlResponse xmlns:ns=\"http://service.viettel.com\"><responseCode>0</responseCode></sqlResponse></S:Body></S:Envelope>";
        JSONObject jsonObject = new JSONObject(XML.toJSONObject(a).toString());
        JSONObject response = jsonObject.getJSONObject("S:Envelope").getJSONObject("S:Body").getJSONObject("sqlResponse");
        System.out.println(response);
    }

    private String makeSmsMsg(String username, String smsBody) {
        Map<String, Object> map = new HashMap<>();
        map.put(ReengConstant.SMS_OUT_FROM, "325");
        ArrayList<String> lsUser = new ArrayList<>();
        lsUser.add(username);
        map.put(ReengConstant.SMS_OUT_TO, lsUser);
        map.put(ReengConstant.SMS_OUT_CONTENT, smsBody);
        map.put(ReengConstant.SMS_OUT_SRC, "REGISTER_VAS");
        return ReengUtils.toJson(map);
    }

    public JsonArray getLoyalty_Tier() {
        String LOG_PFIX_METHOD = "getLoyalty_Tier";
        String key = "Loyalty_Tier:List";
        String resultRedis = "";
        List<Loyalty_Tier> loyaltyTier = new ArrayList<>();
        long start = System.currentTimeMillis();
        try { // get data from redis
            resultRedis = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
            if (StringUtils.isEmpty(resultRedis)) { // check data from redis // if null
                loyaltyTier = bannerDao.getLoyalty_Tier();
                if (loyaltyTier != null) {
                    redisService.getRedisUICluster().opsForHash().put(key, "data", new Gson().toJson(loyaltyTier));
                    redisService.getRedisUICluster().expire(key, 1, TimeUnit.DAYS);
                    long proc = System.currentTimeMillis() - start;
                    logger.info(LOG_PFIX_METHOD + "|PutDATAToRedis|Key|" + key + "|ExecuteTime|" + proc);
                }
            } else {
                loyaltyTier = new Gson().fromJson(resultRedis, new TypeToken<List<Loyalty_Tier>>() {
                }.getType());
                long proc = System.currentTimeMillis() - start;
                logger.info(LOG_PFIX_METHOD + "|GetDATAFromRedis|Key|" + key + "|ExecuteTime|" + proc);
            }
            if (loyaltyTier.size() > 0) {
                JsonArray jsonElements = new JsonArray();
                for (Loyalty_Tier loyaltyTier1 : loyaltyTier) {
                    JsonObject jsonObject = new JsonObject();
                    jsonObject.addProperty("type", loyaltyTier1.getTier());
                    if (loyaltyTier1.getTier().equalsIgnoreCase("welcome")) {
                        jsonObject.addProperty("point", "<" + loyaltyTier1.getMax_point());
                    } else if (loyaltyTier1.getTier().equalsIgnoreCase("diamond")) {
                        jsonObject.addProperty("point", ">=" + loyaltyTier1.getMin_point());
                    } else {
                        jsonObject.addProperty("point", loyaltyTier1.getMin_point() + "-" + loyaltyTier1.getMax_point());
                    }
                    jsonObject.addProperty("content", loyaltyTier1.getContent());
                    jsonElements.add(jsonObject);
                }
                return jsonElements;
            }
        } catch (Exception e) {
            logger.error("getLoyalty_Tier|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public void sendSMS(String msisdn, String pkgName) {
        try {
//            String message = resourceService.getMessage("reg.package.success-unlimited", "en", "VN");
//            message = String.format(message, getPromotionBuyPackage(pkgName), getPackageName(pkgName), getBonusBuyPackage(pkgName));
            // new message oa
            String message = getPackageDesc("MESS");
            message = message.replace("_PACKAGE_NAME_", pkgName) + getPackageDesc(pkgName);
            String msisdnSendOA = "+" + msisdn;
            sendOA(msisdnSendOA, message);

            String smsMsg = makeSmsMsg(msisdnSendOA, message);
            MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
            rabbitTemplate.send(appConfig.getOTPQueue(), new Message(smsMsg.getBytes(), prop));
            logger.info("|regVasV2Test|msisdn|" + msisdn + "|SendSMS|queueName|" + appConfig.getOTPQueue()
                    + "|smsMsg|" + smsMsg + "|Message|" + new Message(smsMsg.getBytes(), prop));
        } catch (Exception e) {
            logger.error("sendSMS|Msisdn|" + msisdn + "|Package|" + pkgName + "|Exception|" + e.getMessage(), e);
        }
    }

    //    private String vasRegDataV2(String msisdnLumitel, String language, String vasType, String pkgName, String actionType) {
//        long start = System.currentTimeMillis();
//        try {
//            URL url = new URL("http://10.226.44.22:8099/DataWs?wsdl");
//
//            DataWsService dataWsService = new DataWsService(url, new QName("http://process.ws.call.viettel.com/", "DataWsService"));
//            DataWs dataWs = dataWsService.getDataWsPort();
//
//            dataWs.registerData(timorCfg.getVasDataUser(), timorCfg.getVasDataPass(), String.valueOf(System.currentTimeMillis()),
//                    msisdnLumitel, pkgName,"", "1","1", "KAKOAK");
//        } catch (Exception e) {
//            throw new RuntimeException(e);
//        }
//
//
//
//
//        String soapReq = "";
//        String res = "-1";
//        instanceHttpTransport();
//        String wsdl = timorCfg.getWsdlVasData();
//        String soapResponse = "";
//        PostMethod post = new PostMethod(wsdl);
//        try {
////            String soapAction = lumitelGetCustomerInfo.getSoapAction();
//            soapReq += timorCfg.getVasDataTemplate();
//            logger.info("getVasRegDataSoap|BEFORE" + soapReq);
//            soapReq = soapReq.replace("__USERS__", timorCfg.getVasDataUser());
//            soapReq = soapReq.replace("__PASS__", timorCfg.getVasDataPass());
//            soapReq = soapReq.replace("__MSISDN__", msisdnLumitel);
//            soapReq = soapReq.replace("__LANGUAGE__", language);
//            soapReq = soapReq.replace("__PKGNAME__", pkgName);
//            soapReq = soapReq.replace("__ACTION__", actionType);
//            soapReq = soapReq.replace("__REQUESTID__", String.valueOf(System.currentTimeMillis()));
//            logger.info("getVasRegDataSoap|AFTER" + soapReq);
//
//            // log += "|soapReq|" + soapReq;
//            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//            post.setRequestEntity(entity);
//            post.setRequestHeader("SOAPAction", "");
//
//            httpTransport.executeMethod(post);
//
//
//            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                soapResponse += tmp;
//            }
//            soapResponse = StringEscapeUtils.unescapeXml(soapResponse);
//            logger.info("getVasRegDataSoap| response msisdn=" + msisdnLumitel + "|soapResponse=" +
//                    soapResponse);
//
////            String returnTag = "errCode";
////            if (soapResponse != null && soapResponse.contains(returnTag)) {
////                int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
////                int endReturn = soapResponse.indexOf("</" + returnTag + ">");
////                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
////
//////                returnTag = lumitelGetCustomerInfo.getReturnTag();
//////                startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//////                endReturn = soapResponse.indexOf("</" + returnTag + ">");
//////                soapResponse = soapResponse.substring(startReturn, endReturn).trim();
////
////                res = soapResponse;
////            } else {
////                logger.error("getVasRegDataSoap| ERROR" + msisdnLumitel + "|" + wsdl + "|" + soapResponse);
////            }
//        } catch (Exception ex) {
//            logger.error("getVasRegDataSoap|" + msisdnLumitel + "|" + wsdl + "|" + soapResponse + "|exception|" + ex.getMessage(), ex);
//            if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//                res = "-1";
//            }
//            httpTransport = null;
//        } finally {
//            post.releaseConnection();
//        }
//        logger.info("getVasRegDataSoap|excuteTime=" + (System.currentTimeMillis() - start));
//        return soapResponse;
//    }
    private String Format8Number(String msisdn) {
        if (msisdn.length() == 11) {
            msisdn = msisdn.replaceFirst("670", "");
        } else if (msisdn.length() == 12) {
            msisdn = msisdn.replaceFirst("\\+670", "");
        }
        return msisdn;
    }

    public int checkDataBalance(String msisdn) {
        int result = 0;
        try {

        } catch (Exception e) {
            logger.error("checkDataBalance|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public String getPackageDesc(String pkn) {
        Map<String, String> map = new HashMap<>();
        String key = "getPackageDesc";
        try {
            String redisResult = (String) redisService.getRedisUICluster().opsForValue().get(key);
            if (StringUtils.isEmpty(redisResult)) {
                List<PackageInfo> list = bannerDao.getListPackageInfo();
                for (PackageInfo p : list) {
                    if (p.getDesc() != null)
                        map.put(p.getPackageName(), p.getDesc());
                }
                if (list.size() > 0) {
                    redisService.getRedisUICluster().opsForValue().set(key, new Gson().toJson(map));
                }
            } else {
                TypeToken<Map<String, String>> token = new TypeToken<Map<String, String>>() {
                };
                map = new Gson().fromJson(redisResult, token.getType());
            }
        } catch (Exception e) {
            logger.error("getBonusBuyPackage|Package|" + pkn + "|Exception|" + e.getMessage(), e);
        }
        return map.get(pkn);
    }

    public void delCache(String key) {
        try {
            redisService.getRedisUICluster().delete(key);
        } catch (Exception e) {
            logger.error("delCache|Key|" + key + "|Exception|" + e.getMessage(), e);
        }
    }

    public void addPackageInfo(String pkgName, String desc) {
        bannerDao.addPackageInfo(pkgName, desc);
    }
}
