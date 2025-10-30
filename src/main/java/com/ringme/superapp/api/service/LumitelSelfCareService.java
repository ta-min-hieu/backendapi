package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mysql.entity.VasRegEntity;
import com.ringme.superapp.api.dto.vas.Package;
import com.ringme.superapp.api.dto.vas.PackageElement;
import com.ringme.superapp.api.dto.vas.RingmeVasResponse;
import com.ringme.superapp.api.dto.vas.VasResponse;
import com.ringme.superapp.api.dto.vas.VasService;
import com.ringme.superapp.api.helper.RingmeAuthenticationUser;
import com.ringme.superapp.api.utils.ErrorExeption;
import com.ringme.superapp.api.utils.ErrorUtils;
import com.ringme.superapp.api.utils.HttpGetWithEntity;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class LumitelSelfCareService {
    private static final Logger logger = LogManager.getLogger(LumitelSelfCareService.class);

    private final String LOG_PFIX = "[SelfCareService|Mytelemor]";
    @Autowired
    @Qualifier("redisTemplate")
    RedisTemplate<String, Object> redisService;
    @Autowired
    @Qualifier("timeoutRestTemplate")
    RestTemplate restTemplate;

    @Autowired
    Configuration4Burundi configuration4Burundi;
    private final MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
    HttpClient httpClient;
    @Autowired
    LumicashService lumicashService;
    @Autowired
    ErrorUtils errorUtils;
    @Autowired
    LumitelSelfcareCallAPI lumitelSelfcareCallAPI;
    @Autowired
    LogKpiService logKpiService;
    @Autowired
    Gson gson;

    @PostConstruct
    public void init() {
        logger.info(LOG_PFIX + "|init|START");
        HttpConnectionManagerParams params = connectionManager.getParams();
        params.setConnectionTimeout(10000);
        params.setMaxTotalConnections(200);
        params.setDefaultMaxConnectionsPerHost(100);
        connectionManager.setParams(params);
        httpClient = new HttpClient(this.connectionManager);
        logger.info(LOG_PFIX + "|init|END");
    }

    @PreDestroy
    public void cleanUp() throws Exception {
        connectionManager.shutdown();
    }

    public JsonObject getTelAccountInfo(String msisdn, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            headers.set("Content-Type", "application/json");
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            HttpEntity<String> entity = new HttpEntity<>(headers);
            String url = configuration4Burundi.getApi_tel_account_uri() + "?isdn=" + msisdn;
            logger.info("msisdn: " + msisdn + ", request: " + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("msisdn: " + msisdn + ", response: " + response + ", ExecuteTime: " + proc);
            return JsonParser.parseString(response.getBody()).getAsJsonObject();
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("msisdn: " + msisdn + "|Internal error", e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("msisdn: " + msisdn + "|Timeout", e);
            return jsonObject;
        } catch (Exception e) {
            logger.error("msisdn: " + msisdn + "|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.error("msisdn: " + msisdn + "|Timeout");
            return jsonObject;
        }
    }

    public RingmeVasResponse<?> getListVasOrData(String lang, String msisdn, String type, String appName) {
        long start = System.currentTimeMillis();
        try {
            msisdn = formatMsisdn(msisdn);

            VasResponse response;
            if(type.equals("vas"))
                response = gson.fromJson(lumitelSelfcareCallAPI.getVasList(lang, msisdn, appName), VasResponse.class);
            else
                response = gson.fromJson(lumitelSelfcareCallAPI.getDataList(lang, msisdn, appName), VasResponse.class);

            List<VasService> vasServices = response.getData();

            if(vasServices != null && !vasServices.isEmpty()) {
                List<PackageElement> packageElements = new ArrayList<>();

                for (VasService vasService : vasServices) {
                    if(type.equals("vas"))
                        packageElements.add(new PackageElement(vasService));
                    else {
                        String groupid = vasService.getGroupId();
                        String validityUnit = "";
                        String groupName = vasService.getGroupNameStr();
                        JsonObject discountInfo = new JsonObject();

                        if (vasService.getDiscountInfo() != null)
                            discountInfo = vasService.getDiscountInfo();

                        if(groupName != null && !groupName.isEmpty())
                            validityUnit = groupName;

                        List<Package> packages = vasService.getPackages();
                        if(packages != null && !packages.isEmpty())
                            for(Package p : packages)
                                packageElements.add(new PackageElement(groupid, validityUnit, configuration4Burundi.getVas_icon_domain(), discountInfo, p));
                    }
                }

                logger.info("Success type: {} msisdn: {}, lang: {}, proc: {}", type, msisdn, lang, System.currentTimeMillis() - start);
                return new RingmeVasResponse<>(200, "Get infor Vas success", "Get infor Vas success", packageElements);
            }

            logger.error("Failed type: {}, msisdn: {}, lang: {}, proc: {}", type, msisdn, lang, System.currentTimeMillis() - start);
            return new RingmeVasResponse<>(500, "Vas response is null", "Error", null);
        } catch (Exception e) {
            logger.error("Failed 999 type: {} msisdn: {}, lang: {}, proc: {}, ERROR: {}", type, msisdn, lang, System.currentTimeMillis() - start, e.getMessage(), e);
            return new RingmeVasResponse<>(999, errorUtils.getErrorDesc("R", 999, lang), errorUtils.getErrorDesc("R", 999, lang), null);
        } catch (ErrorExeption e) {
            logger.error("Failed 998 type: {}, msisdn: {}, lang: {}, proc: {}, ERROR: {}, {}", type, msisdn, lang, System.currentTimeMillis() - start, e.getErrorCode(), e.getJsonObject(), e);
            return new RingmeVasResponse<>(998, errorUtils.getErrorDesc("R", 999, lang), errorUtils.getErrorDesc("R", 999, lang), null);
        }
    }

    public JsonObject getDataDetail(String lang, String serviceId, String msisdn) {
        try {
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(configuration4Burundi.getApi_tel_service_data_uri() + "/" + serviceId, HttpMethod.GET, entity, String.class);
            return JsonParser.parseString(Objects.requireNonNull(response.getBody())).getAsJsonObject();
        } catch (HttpServerErrorException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getVasDetail|ServiceId|" + serviceId + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getVasDetail|ServiceId|" + serviceId + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            JsonObject result = new JsonObject();
            result.addProperty("success", false);
            result.addProperty("errorCode", "UNDEFINED_ERROR");
            result.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            result.add("data", new JsonObject());
            logger.error("getVasDetail|Exception|" + e.getMessage(), e);
            return result;
        }
    }

    public JsonObject getVasDetail(String lang, String serviceId, String msisdn) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            logger.info("getVasDetail|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            HttpEntity<Void> entity = new HttpEntity<>(headers);  // Không có body

            logger.info("getVasDetail|Msisdn|" + msisdn + "|Lang|" + lang + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));
            ResponseEntity<String> response = restTemplate.exchange(
                    configuration4Burundi.getApi_tel_service_vas_detail_uri() + serviceId + "?isdn=" + msisdn,
                    HttpMethod.GET,
                    entity,
                    String.class
            );
            logger.info("getVasDetail|Msisdn|" + msisdn + "|Lang|" + lang + "|Response|" + response);
            long proc = System.currentTimeMillis() - start;
            logger.info("getVasDetail|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
            //
            return JsonParser.parseString(Objects.requireNonNull(response.getBody())).getAsJsonObject();
        } catch (HttpServerErrorException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("desc", "500");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getVasDetail|ServiceId|" + serviceId + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "504");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getVasDetail|ServiceId|" + serviceId + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            logger.error("getVasDetail|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "999");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            return jsonObject;
        }
    }

//    public JsonObject getListData(String lang, String msisdn) {
//        try {
//            long start = System.currentTimeMillis();
////            logger.info("getListData|Lang|" + lang + "|START");
//            msisdn = formatMsisdn(msisdn);
//            JsonObject jsonObject = JsonParser.parseString(Objects.requireNonNull(lumitelSelfcareCallAPI.getDataList(lang, msisdn))).getAsJsonObject();
//            //
//            if (jsonObject.has("data")) {
//                JsonArray list_ = new JsonArray();
//                JsonArray array = jsonObject.get("data").getAsJsonArray();
//                if (array.size() < 1) {
//                    logger.error("getListData|Lang|" + lang + "|List Null");
//                }
//                for (int i = 0; i < array.size(); i++) {
//                    JsonObject j = array.get(i).getAsJsonObject();
//                    String groupId = j.get("groupId").getAsString();
//                    String validityUnit = "";
//                    String groupNameStr = j.get("groupNameStr").getAsString();
//                    validityUnit = groupNameStr.split(" ")[0].toUpperCase(Locale.ROOT);
//                    JsonArray packages = j.get("packages").getAsJsonArray();
//                    for (int p = 0; p < packages.size(); p++) {
//                        JsonObject pack = packages.get(p).getAsJsonObject();
//                        JsonObject package_element = new JsonObject();
//                        package_element.addProperty("groupid", groupId);
//                        package_element.addProperty("vasType", pack.get("serviceCode").getAsString());
//                        package_element.addProperty("productName", pack.get("shortName").getAsString());
//                        package_element.addProperty("vasCode", pack.get("code").getAsString());
//                        package_element.addProperty("description", pack.get("description").getAsString());
//                        package_element.addProperty("fee", pack.get("price").getAsString());
//                        package_element.addProperty("validityUnit", validityUnit);
//                        package_element.addProperty("priority", "1");
//                        package_element.addProperty("promotion", "1");
//                        package_element.addProperty("shortCode", pack.get("id").getAsString());
//                        package_element.addProperty("sortDesc", pack.get("description").getAsString());
//                        String url = pack.get("url").getAsString();
//                        if (org.apache.commons.lang.StringUtils.isNotEmpty(url) && !url.startsWith("http")) {
//                            url = configuration4Burundi.getVas_icon_domain() + url;
//                        }
//                        package_element.addProperty("pathImageShow", url);
//                        package_element.addProperty("isRegistered", false);
//                        if (pack.has("discountInfo") && !pack.get("discountInfo").isJsonNull()) {
//                            JsonObject discountInfo = pack.get("discountInfo").getAsJsonObject();
//                            package_element.add("discountInfo", discountInfo);
//                        } else {
//                            package_element.add("discountInfo", new JsonObject());
//                        }
//                        list_.add(package_element);
//                    }
//                }
//                JsonObject result = new JsonObject();
//                result.addProperty("code", 200);
//                result.addProperty("desc", "Get infor Vas success");
//                result.addProperty("message", "Get infor Vas success");
//                result.add("data", list_);
//                long proc = System.currentTimeMillis() - start;
//                logger.info("msisdn: " + msisdn + ", lang: " + lang + ", ExecuteTime: " + proc);
//                return result;
//            } else {
//                long proc = System.currentTimeMillis() - start;
//                logger.info("msisdn: " + msisdn + ", lang: " + lang + ", without data!, ExecuteTime: " + proc);
//                return jsonObject;
//            }
//        } catch (Exception e) {
//            logger.error("msisdn: " + msisdn + ", lang: " + lang + "Exception|" + e.getMessage(), e);
//            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("code", 999);
//            jsonObject.addProperty("desc", errorUtils.getErrorDesc("R", 999, lang));
//            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
//            jsonObject.add("data", new JsonArray());
//            return jsonObject;
//        } catch (ErrorExeption e) {
//            logger.error("msisdn: " + msisdn + ", lang: " + lang + "Exception|" + e.getMessage(), e);
//            return e.getJsonObject();
//        }
//    }

//    public JsonObject registerPackage(String msisdn, String serviceCode, String packageCode, String
//            paymentMethod, String lang, String autoRenew, String msisdn_receiver, String otp) {
//        JsonObject reg_vas_result = new JsonObject();
//        long start = System.currentTimeMillis();
//        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
//        try {
//            msisdn = formatMsisdn(msisdn);
//            msisdn_receiver = formatMsisdn(msisdn_receiver);
//            JsonObject result = callApiRegisterPackage(msisdn, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver);
//            String success = result.get("success").getAsString();
//            String transactionId_lumicash = "";
//            String paymentCode = "";
//            String transactionId_payment = "";
//            String amount = "0.0";
//            String amount_init = "0.0";
//            String message = "";
//            String error_code = result.get("errorCode").getAsString();
//            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
//                // reg vas by lumicash
//                if (result.get("data").isJsonNull() || result.get("data") == null) {
//                    reg_vas_result.addProperty("success", success);
//                    reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
//                    reg_vas_result.addProperty("errorCode", error_code);
//                    reg_vas_result.add("data", new JsonObject());
//                    long proc = System.currentTimeMillis();
//                    // logkpi register
//                    String transactionId = UUID.randomUUID().toString();
//                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_" + error_code + "_Data response null", transactionId);
//                    // log register vas
//                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "request", created_at, amount);
//                    logKpiService.pushLogRegVas(vasReg);
//                    return reg_vas_result;
//                }
//                JsonObject data = result.get("data").getAsJsonObject();
//                String transactionId = data.get("transactionId").getAsString();
//                long proc_request = System.currentTimeMillis();
//                // logkpi register
//                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc_request, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc_request - start), "Lumicash", transactionId);
//                if (success.equals("true")) {
//                    amount = data.get("totalAmount").getAsString();
//                    // payment 1 step
//                    String transType = "2";
//                    if (msisdn.equals(msisdn_receiver)) {
//                        transType = "1";
//                    }
//                    String desc = "reg_" + packageCode;
//                    JsonObject payment_1_step = lumicashService.paymentOneStep(transactionId, msisdn, msisdn_receiver, amount, transType, desc, otp, lang);
//                    String payment_responseCode = payment_1_step.get("ResponseCode").getAsString();
//                    message = payment_1_step.get("ResponseMessage").getAsString();
//                    if (payment_responseCode.equals("01")) {
//                        // payment success
//                        transactionId_lumicash = payment_1_step.get("TransactionId").getAsString();
//                        paymentCode = payment_1_step.get("PaymentCode").getAsString();
//                        transactionId_payment = payment_1_step.get("TransactionId").getAsString();
//                        // bccs confirm
//                        JsonObject regVasConfirm = regVasConfirmOTP(transactionId, msisdn, lang, "");
//                        String confirm_success = regVasConfirm.get("success").getAsString();
//                        error_code = regVasConfirm.get("errorCode").getAsString();
//                        if (confirm_success.equals("true")) {
//                            // confirm success
//                            long proc = System.currentTimeMillis();
//                            logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                                    + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                            regVasConfirm.addProperty("message", errorUtils.getErrorDesc("success.reg.vas.lumicash", lang));
//                            // logkpi register
//                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_OK", transactionId);
//                            // log register vas
//                            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "", created_at, amount_init);
//                            logKpiService.pushLogRegVas(vasReg);
//                            logKpiService.pushLogRegVasMission(vasReg);
//                            return regVasConfirm;
//                        } else {
//                            // confirm fail
//                            // refund
//                            desc = desc + "_refund";
//                            if (error_code.equals("DELIVERY_ERROR")) {
//                                JsonObject refund = lumicashService.refundPaymentOneStep(msisdn, amount, transType, desc, otp, 2, paymentCode, transactionId_payment, lang, transactionId);
//                                error_code = refund.get("errorCode").getAsString();
//                                payment_responseCode = refund.get("ResponseCode").getAsString();
//                                message = refund.get("ResponseMessage").getAsString();
//                                reg_vas_result = new JsonObject();
//                                reg_vas_result.addProperty("success", false);
//                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
//                                reg_vas_result.addProperty("errorCode", error_code);
//                                long proc = System.currentTimeMillis();
//                                logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                                        + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                                // logkpi register
//                                if ("500|504|".contains(error_code)) {
//                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
//                                } else {
//                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
//                                }
//                                // log register vas
//                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
//                                logKpiService.pushLogRegVas(vasReg);
//                                return reg_vas_result;
//                            } else {
//                                reg_vas_result = new JsonObject();
//                                reg_vas_result.addProperty("success", false);
//                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVT", lang));
//                                reg_vas_result.addProperty("errorCode", error_code);
//                                long proc = System.currentTimeMillis();
//                                logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                                        + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                                // logkpi register
//                                if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
//                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_" + error_code, transactionId);
//                                } else {
//                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_" + error_code, transactionId);
//                                }
//                                // log register vas
//                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
//                                logKpiService.pushLogRegVas(vasReg);
//                                return reg_vas_result;
//                            }
//                        }
//                    } else {
//                        // payment fail
////                        error_code = payment_1_step.get("errorCode").getAsString();
////                        message = payment_1_step.get("ResponseMessage").getAsString();
//                        reg_vas_result = new JsonObject();
//                        reg_vas_result.addProperty("success", false);
//                        reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_W", lang));
//                        reg_vas_result.addProperty("errorCode", error_code);
//                        long proc = System.currentTimeMillis();
//                        logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                                + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                        // logkpi register
//                        if ("|500|504|".contains("|" + payment_responseCode + "|")) {
//                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
//                        } else {
//                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
//                        }
//                        // log register vas
//                        VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "payment", created_at, amount_init);
//                        logKpiService.pushLogRegVas(vasReg);
//                        return reg_vas_result;
//                    }
//
//                } else {
//                    // request fail
//                    long proc = System.currentTimeMillis() - start;
//                    logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                            + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + proc);
//                    // logkpi register
//                    if ("INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
//                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
//                    } else {
//                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
//                    }
//                    // log register vas
//                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "confirm", created_at, amount);
//                    logKpiService.pushLogRegVas(vasReg);
//                    return result;
//                }
//            } else {
//                // reg vas by telco
//                message = result.get("message").getAsString();
//                error_code = result.get("errorCode").getAsString();
//                String transactionId = "";
//                if (success.equals("true")) {
//                    // log register vas
//                    JsonObject data = result.get("data").getAsJsonObject();
//                    amount = data.get("totalAmount").getAsString();
//                    amount_init = data.get("amount").getAsString();
//                    transactionId = data.get("transactionId").getAsString();
//                    long proc = System.currentTimeMillis();
//                    logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                            + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                    // logkpi register
//                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco", transactionId);
//                    // log register vas
//                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "", created_at, amount_init);
//                    logKpiService.pushLogRegVas(vasReg);
//                } else {
//                    long proc = System.currentTimeMillis();
//                    logger.info("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                            + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + (proc - start));
//                    // logkpi register
//                    if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
//                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS_" + error_code, transactionId);
//                    } else {
//                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS_" + error_code, transactionId);
//                    }
//                    // log register vas
//                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "Request", created_at, amount);
//                    logKpiService.pushLogRegVas(vasReg);
//                }
//                return result;
//            }
//        } catch (Exception e) {
//            logger.error("telServiceRegister|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                    + serviceCode + "|paymentMethod|" + paymentMethod + "|Exception|" + e.getMessage(), e);
//            reg_vas_result.addProperty("success", false);
//            reg_vas_result.addProperty("code", 400);
//            reg_vas_result.addProperty("desc", "Register package fail");
//            long proc = System.currentTimeMillis();
//            // logkpi register
//            String type = "Telco";
//            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
//                type = "Lumicash";
//            }
//            String message = e.getMessage();
//            if (message.length() > 255) {
//                message = message.substring(0, 255);
//            }
//            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), type + "_R999_" + message, UUID.randomUUID().toString());
//        }
//        return null;
//    }
    public JsonObject registerPackageV1(String tx, String msisdn, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver, String otp) {
        JsonObject reg_vas_result = new JsonObject();
        long start = System.currentTimeMillis();
        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            JsonObject result = callApiRegisterPackageV1(tx, msisdn, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver);
            String success = result.get("success").getAsString();
            String transactionId_lumicash = "";
            String paymentCode = "";
            String transactionId_payment = "";
            String amount = "0.0";
            String amount_init = "0.0";
            String message = "";
            String error_code = result.get("errorCode").getAsString();
            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
                // reg vas by lumicash
                if (result.get("data").isJsonNull() || result.get("data") == null) {
                    reg_vas_result.addProperty("success", success);
                    reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
                    reg_vas_result.addProperty("errorCode", error_code);
                    reg_vas_result.add("data", new JsonObject());
                    long proc = System.currentTimeMillis();
                    // logkpi register
                    String transactionId = UUID.randomUUID().toString();
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_" + error_code + "_Data response null", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                    return reg_vas_result;
                }
                JsonObject data = result.get("data").getAsJsonObject();
                String transactionId = data.get("transactionId").getAsString();
                long proc_request = System.currentTimeMillis();
                // logkpi register
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc_request, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc_request - start), "Lumicash", transactionId);
                if (success.equals("true")) {
                    amount = data.get("totalAmount").getAsString();
                    // payment 1 step
                    String transType = "2";
                    if (msisdn.equals(msisdn_receiver)) {
                        transType = "1";
                    }
                    String desc = "reg_" + packageCode;
                    JsonObject payment_1_step = lumicashService.paymentOneStepV3(tx, transactionId, msisdn, msisdn_receiver, amount, transType, desc, otp, lang);
                    String payment_responseCode = payment_1_step.get("ResponseCode").getAsString();
                    message = payment_1_step.get("ResponseMessage").getAsString();
                    if (payment_responseCode.equals("01")) {
                        // payment success
                        transactionId_lumicash = payment_1_step.get("TransactionId").getAsString();
                        paymentCode = payment_1_step.get("PaymentCode").getAsString();
                        transactionId_payment = payment_1_step.get("TransactionId").getAsString();
                        // bccs confirm
                        JsonObject regVasConfirm = regVasConfirmOTP(transactionId, msisdn, lang, "");
                        String confirm_success = regVasConfirm.get("success").getAsString();
                        error_code = regVasConfirm.get("errorCode").getAsString();
                        if (confirm_success.equals("true")) {
                            // confirm success
                            long proc = System.currentTimeMillis();
                            logger.info("tx: {}, Finish success!, ExecuteTime: {}", tx, (proc - start));
                            regVasConfirm.addProperty("message", errorUtils.getErrorDesc("success.reg.vas.lumicash", lang));
                            // logkpi register
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_OK", transactionId);
                            // log register vas
                            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "", created_at, amount_init);
                            logKpiService.pushLogRegVas(vasReg);
                            logKpiService.pushLogRegVasMission(vasReg);
                            return regVasConfirm;
                        } else {
                            // confirm fail
                            // refund
                            desc = desc + "_refund";
                            if (error_code.equals("DELIVERY_ERROR")) {
                                logger.info("tx: {}, Begin refund ...", tx);
                                JsonObject refund = lumicashService.refundPaymentOneStepV3(tx,msisdn, amount, transType, desc, otp, 2, paymentCode, transactionId_payment, lang, transactionId);
                                error_code = refund.get("errorCode").getAsString();
                                payment_responseCode = refund.get("ResponseCode").getAsString();
                                message = refund.get("ResponseMessage").getAsString();
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
                                reg_vas_result.addProperty("errorCode", error_code);
                                long proc = System.currentTimeMillis();
                                logger.info("tx: {}, End refund with result: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                                // logkpi register
                                if ("500|504|".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            } else {
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVT", lang));
                                reg_vas_result.addProperty("errorCode", error_code);
                                long proc = System.currentTimeMillis();
                                logger.info("tx: {}, no refund with code: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                                // logkpi register
                                if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            }
                        }
                    } else {
                        // payment fail
//                        error_code = payment_1_step.get("errorCode").getAsString();
//                        message = payment_1_step.get("ResponseMessage").getAsString();
                        reg_vas_result = new JsonObject();
                        reg_vas_result.addProperty("success", false);
                        reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_W", lang));
                        reg_vas_result.addProperty("errorCode", error_code);
                        long proc = System.currentTimeMillis();
                        logger.warn("tx: {}, code: {}, payment fail: {}", tx, payment_responseCode, message);
                        // logkpi register
                        if ("|500|504|".contains("|" + payment_responseCode + "|")) {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        } else {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        }
                        // log register vas
                        VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "payment", created_at, amount_init);
                        logKpiService.pushLogRegVas(vasReg);
                        return reg_vas_result;
                    }

                } else {
                    // request fail
                    long proc = System.currentTimeMillis() - start;
                    logger.warn("tx: {}, request fail: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    if ("INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "confirm", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                    return result;
                }
            } else {
                // reg vas by telco
                message = result.get("message").getAsString();
                error_code = result.get("errorCode").getAsString();
                String transactionId = "";
                if (success.equals("true")) {
                    // log register vas
                    JsonObject data = result.get("data").getAsJsonObject();
                    amount = data.get("totalAmount").getAsString();
                    amount_init = data.get("amount").getAsString();
                    transactionId = data.get("transactionId").getAsString();
                    long proc = System.currentTimeMillis();
                    logger.info("tx: {}, request success: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "", created_at, amount_init);
                    logKpiService.pushLogRegVas(vasReg);
                } else {
                    long proc = System.currentTimeMillis();
                    logger.warn("tx: {}, request fail: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS_" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS_" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "Request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                }
                return result;
            }
        } catch (Exception e) {
            logger.error("tx: {}, Exception: {}", tx, e.getMessage(), e);
            reg_vas_result.addProperty("success", false);
            reg_vas_result.addProperty("code", 400);
            reg_vas_result.addProperty("desc", "Register package fail");
            long proc = System.currentTimeMillis();
            // logkpi register
            String type = "Telco";
            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
                type = "Lumicash";
            }
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), type + "_R999_" + message, UUID.randomUUID().toString());
        }
        return null;
    }

    public JsonObject regVasConfirmOTP(String transactionId, String msisdn, String lang, String otp) {
        long start = System.currentTimeMillis();
        try {
            msisdn = formatMsisdn(msisdn);
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|START");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.add("Content-Type", "application/json");
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("transactionId", transactionId);
            jsonObject.addProperty("otp", otp);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_confirm_v2(), entity, String.class);
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Request|" + response.getBody());
            JsonObject jsonObject1 = new Gson().fromJson(response.getBody(), JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|ExecuteTime|" + proc);
            return jsonObject1;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|Transaction|" + transactionId + "|Token|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("regVasConfirmOTP|Msisdn|" + msisdn + "|Transaction|" + transactionId + "|Token|Timeout");
            return jsonObject;
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.error("regVasConfirmOTP|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Exception|" + e.getMessage(), e);
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Confirm_R999_" + message, transactionId);
            return jsonObject;
        }
    }
    public JsonObject regVasConfirmOTPV3(String tx, String transactionId, String msisdn, String lang, String otp) {
        long start = System.currentTimeMillis();
        try {
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.add("Content-Type", "application/json");
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("transactionId", transactionId);
            jsonObject.addProperty("otp", otp);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("tx: {}, Request_Entity: {}", tx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_confirm_v2(), entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("tx: {}, Response: {}, ExecuteTime: {}", tx, response, proc);
            JsonObject jsonObject1 = new Gson().fromJson(response.getBody(), JsonObject.class);

            String message = "";
            if (jsonObject1 != null && jsonObject1.has("message") && !jsonObject1.get("message").isJsonNull())
                message = jsonObject1.get("message").getAsString();

            if (message.equalsIgnoreCase("otp is invalid"))
                jsonObject1.addProperty("message", errorUtils.getErrorDesc("otp-is-invalid", lang));
            else if (message.equalsIgnoreCase("register data service failed"))
                jsonObject1.addProperty("message", errorUtils.getErrorDesc("register-data-service-failed", lang));
            else if (message.equalsIgnoreCase("otp error"))
                jsonObject1.addProperty("message", errorUtils.getErrorDesc("otp-error", lang));

            return jsonObject1;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {}, Internal error", tx, e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {}, Timeout error", tx, e);
            return jsonObject;
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {}, Error: {}", tx, e.getMessage(), e);
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Confirm_R999_" + message, transactionId);
            return jsonObject;
        }
    }
    public JsonObject topupByCard(String msisdn, String msisdn_receiver, String cardPin, String lang) {
        long start = System.currentTimeMillis();
        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn_receiver);
            jsonObject.addProperty("cardPin", cardPin);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("msisdn: {}, cardPin: {}, Request_Entity: {}", msisdn, cardPin, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_account_recharge_uri(), entity, String.class);
            logger.info("msisdn: {}, cardPin: {}, response: {}", msisdn, cardPin, response);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            String success = result.get("success").getAsString();
            String error_code = result.get("errorCode").getAsString();
            String message = result.get("message").getAsString();
            String transactionId = "";
            double amount = 0;
            if (!result.get("data").isJsonNull() && result.get("data") != null) {
                JsonObject data = result.get("data").getAsJsonObject();
                if (data.get("totalAmount") != null && !data.get("totalAmount").isJsonNull()) {
                    amount = result.get("totalAmount").getAsDouble();
                }
                transactionId = data.get("transactionId").getAsString();
            }
            String total_amount = String.format("%.1f", amount);
            long proc = System.currentTimeMillis();
            // logkpi topup card
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Card", transactionId);
            // log topup
            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", cardPin, "CARD", transactionId, success, message, error_code, "", total_amount, "", created_at, total_amount);
            logKpiService.pushLogRegVas(vasReg);
            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            logger.error("msisdn: {}, cardPin: {}, Internal Error: {}", msisdn, cardPin, e.getMessage(), e);
            // logkpi topup card
            long proc = System.currentTimeMillis();
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Card_INTERNAL_ERROR", UUID.randomUUID().toString());
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            logger.error("msisdn: {}, cardPin: {}, Timeout Error: {}", msisdn, cardPin, e.getMessage(), e);
            // logkpi topup card
            long proc = System.currentTimeMillis();
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Card_TIME_OUT", UUID.randomUUID().toString());
            return jsonObject;
        } catch (Exception e) {
            logger.error("msisdn: {}, cardPin: {}, Error: {}", msisdn, cardPin, e.getMessage(), e);
            // logkpi topup card
            long proc = System.currentTimeMillis() - start;
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Card_R999_" + message, UUID.randomUUID().toString());
            // log topup
            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", cardPin, "CARD", "", "false", "exception", "EXCEPTION", "", "0", "", created_at, "0");
            logKpiService.pushLogRegVas(vasReg);
        }
        return null;
    }

//    public JsonObject callApiRegisterPackage(String msisdn, String serviceCode, String packageCode, String
//            paymentMethod, String lang, String autoRenew, String msisdn_receiver) {
//        long start = System.currentTimeMillis();
//        try {
//            msisdn = formatMsisdn(msisdn);
//            msisdn_receiver = formatMsisdn(msisdn_receiver);
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                    + serviceCode + "|paymentMethod|" + paymentMethod + "|START|");
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            headers.add("Accept", "application/json");
//            headers.add("language", lang);
//            headers.set("x-isdn", msisdn);
//            headers.set("apikey", configuration4Burundi.getBccs_api_key());
//            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("isdn", msisdn);
//            jsonObject.addProperty("receiverIsdn", msisdn_receiver);
//            if (serviceCode.equalsIgnoreCase("VAS")) {
//                // serviceCode = packageCode
//                jsonObject.addProperty("serviceCode", packageCode);
//                jsonObject.addProperty("packageCode", packageCode);
//            } else {
//                jsonObject.addProperty("serviceCode", serviceCode);
//                jsonObject.addProperty("packageCode", packageCode);
//            }
//            jsonObject.addProperty("serviceType", serviceCode);
//            jsonObject.addProperty("paymentMethod", paymentMethod);
//            jsonObject.addProperty("autoRenew", Integer.valueOf(autoRenew));
//            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Request|" + entity);
//
//            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_uri(), entity, String.class);
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Response|" + response);
//            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
//            long proc = System.currentTimeMillis() - start;
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                    + serviceCode + "|paymentMethod|" + paymentMethod + "|ExecuteTime|" + proc);
//            return result;
//        } catch (HttpServerErrorException.InternalServerError e) {
//            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("success", false);
//            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
//            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
//            jsonObject.add("data", new JsonObject());
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Msisdn receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Internal error");
//            return jsonObject;
//        } catch (ResourceAccessException e) {
//            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("success", false);
//            jsonObject.addProperty("errorCode", "TIME_OUT");
//            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
//            jsonObject.add("data", new JsonObject());
//            logger.info("callApiRegisterPackage|Msisdn|" + msisdn + "|Msisdn receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Timeout");
//            return jsonObject;
//        } catch (Exception e) {
//            logger.error("callApiRegisterPackage|Msisdn|" + msisdn + "|Receiver|" + msisdn_receiver + "|Package|" + packageCode + "|Type|"
//                    + serviceCode + "|paymentMethod|" + paymentMethod + "|Exception|" + e.getMessage(), e);
//            JsonObject jsonObject = new JsonObject();
//            jsonObject.addProperty("success", false);
//            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
//            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
//            jsonObject.add("data", new JsonObject());
//            long proc = System.currentTimeMillis();
//            String message = e.getMessage();
//            if (message.length() > 255) {
//                message = message.substring(0, 255);
//            }
//            if (paymentMethod.equalsIgnoreCase("Lumicash")) {
//                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
//            } else {
//                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
//            }
//        }
//        return null;
//    }
    public JsonObject callApiRegisterPackageV1(String tx, String msisdn, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver) {
        long start = System.currentTimeMillis();
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("receiverIsdn", msisdn_receiver);
            if (serviceCode.equalsIgnoreCase("VAS")) {
//                 serviceCode = packageCode;
                jsonObject.addProperty("serviceCode", packageCode);
                jsonObject.addProperty("packageCode", packageCode);
            } else {
                jsonObject.addProperty("serviceCode", serviceCode);
                jsonObject.addProperty("packageCode", packageCode);
            }
            jsonObject.addProperty("serviceType", serviceCode);
            jsonObject.addProperty("paymentMethod", paymentMethod);
            jsonObject.addProperty("autoRenew", Integer.valueOf(autoRenew));
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("tx: {}, Request_Entity: {}", tx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_uri(), entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("tx: {}, Response: {}, ExecuteTime: {}", tx, response, proc);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {}, Internal Error: {}", tx, e.getMessage(), e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {}, Timeout Error: {}", tx, e.getMessage(), e);
            return jsonObject;
        } catch (Exception e) {
            logger.error("tx: {}, Error: {}", tx, e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            if (paymentMethod.equalsIgnoreCase("Lumicash")) {
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
            } else {
                logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
            }
        }
        return null;
    }
    public JsonObject getPackageForYou(String msisdn, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            JsonObject jsonObject;
            String key = configuration4Burundi.getRedis_package_for_you() + msisdn;
            Object redisResult = redisService.opsForValue().get(key);
            if (ObjectUtils.isEmpty(redisResult)) {
                jsonObject = getTelServiceOffer(msisdn, lang);
                if (jsonObject != null) {
                    redisService.opsForValue().set(key, jsonObject.toString());
                    redisService.expire(key, 30, TimeUnit.MINUTES);
//                    logger.info("getPackageForYou|Msisdn|" + msisdn + "|Lang|" + lang + "|To Redis");
                } else {
//                    logger.error("getPackageForYou|Msisdn|" + msisdn + "|Lang|" + lang + "|NULL");
                }
            } else {
                jsonObject = new Gson().fromJson(redisResult.toString(), JsonObject.class);
            }
            long proc = System.currentTimeMillis() - start;
//            logger.info("getPackageForYou|Msisdn|" + msisdn + "|Lang|" + lang + "|ExecuteTime|" + proc);
            return jsonObject;
        } catch (Exception e) {
            logger.error("msisdn|" + msisdn + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getTelServiceOffer(String msisdn, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            //logger.info("getTelServiceOffer|Msisdn|" + msisdn + "|Lang|" + lang + "|START");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
//            headers.set("Authorization", "Bearer " + token);
            HttpEntity<String> entity = new HttpEntity<>(headers);
            String url = configuration4Burundi.getApi_tel_service_offer_uri() + "?isdn=" + msisdn;
            logger.info("msisdn: " + msisdn + ", request: " + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("msisdn: " + msisdn + ", response: " + response + ", ExecuteTime: " + proc);
            return JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
        } catch (HttpServerErrorException.InternalServerError e) {
            logger.info("msisdn: " + msisdn + "|Internal error", e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            return jsonObject;
        } catch (ResourceAccessException e) {
            logger.info("msisdn: " + msisdn + "|Timeout", e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            return jsonObject;
        } catch (Exception e) {
            logger.error("msisdn: " + msisdn + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject getTelCommonShop(String msisdn, String lang, String latitude, String longitude, int radius) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            String url = configuration4Burundi.getApi_tel_common_shop_uri();
            HttpGetWithEntity httpGet = new HttpGetWithEntity(url);

//            logger.info("getTelCommonShop|Msisdn|" + msisdn + "|Lang|" + lang + "|latitude|" + latitude
//                    + "|longtitude|" + longitude + "|radius|" + radius + "|START");
//            String token = getAccessToken();
//            if (token.equals("500")) {
//                JsonObject jsonObject = new JsonObject();
//                jsonObject.addProperty("success", false);
//                jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
//                jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
//                jsonObject.add("data", new JsonObject());
//                logger.info("getTelCommonShop|Msisdn|" + msisdn + "|Token|Internal error");
//                return jsonObject;
//            } else if (token.equals("504")) {
//                JsonObject jsonObject = new JsonObject();
//                jsonObject.addProperty("success", false);
//                jsonObject.addProperty("errorCode", "TIME_OUT");
//                jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
//                jsonObject.add("data", new JsonObject());
//                logger.info("getTelCommonShop|Msisdn|" + msisdn + "|Token|Timeout");
//                return jsonObject;
//            }
            CloseableHttpClient httpClient = HttpClients.createDefault();
            httpGet.setHeader("Content-Type", "application/json");
            httpGet.setHeader("Accept", "application/json");
            httpGet.setHeader("language", lang);
            httpGet.setHeader("x-isdn", msisdn);
            httpGet.setHeader("apikey", configuration4Burundi.getBccs_api_key());
//            httpGet.setHeader("Authorization", "Bearer " + token);

            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("latitude", latitude);
            jsonObject.addProperty("longitude", longitude);
            jsonObject.addProperty("radius", radius);
            StringEntity entity = new StringEntity(jsonObject.toString());
            httpGet.setEntity(entity);
            // Thực hiện request
            logger.info("msisdn: " + msisdn + ", request: " + jsonObject);
            CloseableHttpResponse response = httpClient.execute(httpGet);
            // Lấy kết quả
            long proc = System.currentTimeMillis() - start;
            logger.info("msisdn: " + msisdn + ", response|" + response + ", ExecuteTime: " + proc);
            String responseString = EntityUtils.toString(response.getEntity(), "UTF-8");
            return JsonParser.parseString(responseString).getAsJsonObject();
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            logger.info("msisdn|" + msisdn + "|Internal error", e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", "Selfcare Service is internal error, please try again later.");
            jsonObject.add("data", new JsonObject());
            logger.info("Msisdn|" + msisdn + "|Timeout", e);
            return jsonObject;
        } catch (Exception e) {
            logger.error("Msisdn|" + msisdn + "|Lang|" + lang + "|latitude|" + latitude
                    + "|longtitude|" + longitude + "|radius|" + radius + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public JsonObject topupByLumicash(String logtx, String msisdn, String msisdn_receiver, int amount, String lang, String otp) {
        JsonObject topup_result = new JsonObject();
        long start = System.currentTimeMillis();
        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            // topup
            JsonObject jsonObject1 = topupByLumicashStep01(logtx, msisdn, msisdn_receiver, amount, lang);
            if (jsonObject1 != null) {
                String success = jsonObject1.get("success").getAsString();
                String error_code = jsonObject1.get("errorCode").getAsString();
                String message = jsonObject1.get("message").getAsString();
                String desc = "topup";
                if (success.equalsIgnoreCase("TRUE")) {
                    JsonObject data = jsonObject1.get("data").getAsJsonObject();
                    String transactionId = data.get("transactionId").getAsString();
                    String totalAmount = data.get("totalAmount").getAsString();
                    long proc_request = System.currentTimeMillis();
                    // logkpi topup
                    logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc_request, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc_request - start), "Lumicash_RequestBCCS_OK", transactionId);
                    // payment
                    String paymentCode = "";
                    // payment 1 step
                    String transactionId_payment = "";
                    JsonObject payment_1_step = lumicashService.paymentOneStepV3(logtx, transactionId, msisdn, msisdn_receiver, totalAmount, "1", "topup", otp, lang);
                    String payment_responseCode = payment_1_step.get("ResponseCode").getAsString();
                    message = payment_1_step.get("ResponseMessage").getAsString();
                    if (payment_responseCode.equals("01")) {
                        // payment success
                        paymentCode = payment_1_step.get("PaymentCode").getAsString();
                        transactionId_payment = payment_1_step.get("TransactionId").getAsString();
                        // topup confirm
                        JsonObject rechargeConfirm = rechargeConfirm(transactionId, msisdn, lang, msisdn_receiver);
                        String confirm_success = rechargeConfirm.get("success").getAsString();
                        error_code = rechargeConfirm.get("errorCode").getAsString();
                        if (confirm_success.equals("true")) {
                            // confirm success
//                            topup_result.addProperty("code", 200);
//                            topup_result.addProperty("desc", "Topup success");
                            long proc = System.currentTimeMillis();
                            logger.info("tx: {}, Topup success, ExecuteTime: {}", logtx, (proc - start));
                            rechargeConfirm.addProperty("message", errorUtils.getErrorDesc("success.topup.lumicash", lang));
                            // logkpi topup
                            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_OK", transactionId);
                            // log register vas
                            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", transactionId, success, message, error_code, transactionId, totalAmount, "", created_at, String.valueOf(amount));
                            logKpiService.pushLogRegVas(vasReg);
                            logKpiService.pushLogRegVasMission(vasReg);
                            return rechargeConfirm;
                        } else {
                            // confirm fail
                            // refund
                            desc = desc + "_refund";
                            if (error_code.equals("DELIVERY_ERROR")) {
                                logger.info("tx: {}, Begin refund...", logtx);
                                JsonObject refund = lumicashService.refundPaymentOneStepV3(logtx, msisdn, totalAmount, "1", desc, otp, 2, paymentCode, transactionId_payment, lang, transactionId);
                                error_code = refund.get("ResponseCode").getAsString();
                                topup_result = new JsonObject();
                                topup_result.addProperty("success", false);
                                topup_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_TL", lang));
                                topup_result.addProperty("errorCode", error_code);
                                topup_result.add("data", new JsonObject());
                                long proc = System.currentTimeMillis();
                                logger.info("tx: {}, End refund with code: {}", logtx, error_code);
                                // logkpi topup
                                if ("500|504|".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", transactionId, success, message, error_code, transactionId, totalAmount, "confirm", created_at, String.valueOf(amount));
                                logKpiService.pushLogRegVas(vasReg);
                                return topup_result;
                            } else {
                                long proc = System.currentTimeMillis();
                                logger.warn("tx: {}, no refund with code: {}", logtx, error_code);
                                // logkpi topup
                                if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                }
                                // log topup
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", transactionId, success, message, error_code, transactionId, totalAmount, "confirm", created_at, String.valueOf(amount));
                                logKpiService.pushLogRegVas(vasReg);
                                rechargeConfirm.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_TL", lang));
                                return rechargeConfirm;
                            }
                        }
                    } else {
                        // payment fail
                        topup_result = new JsonObject();
                        topup_result.addProperty("success", false);
                        topup_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_W", lang));
                        topup_result.addProperty("errorCode", payment_responseCode);
                        topup_result.add("data", new JsonObject());
                        long proc = System.currentTimeMillis();
                        logger.info("tx: {}, Topup by lumicash fail with code: {}", logtx, error_code);
                        // logkpi topup
                        if ("|INTERNAL_ERROR|TIME_OUT|".contains(payment_responseCode)) {
                            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_Payment_" + payment_responseCode, transactionId);
                        } else {
                            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_Payment_" + payment_responseCode, transactionId);
                        }
                        // log topup
                        VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", transactionId, success, message, payment_responseCode, transactionId, totalAmount, "payment", created_at, String.valueOf(amount));
                        logKpiService.pushLogRegVas(vasReg);
                        return topup_result;
                    }
                } else {
                    // case false
                    String transactionId = "";
                    if (jsonObject1.has("data") && !jsonObject1.get("data").isJsonNull()) {
                        JsonObject data = jsonObject1.get("data").getAsJsonObject();
                        transactionId = data.get("transactionId").getAsString();
                    } else {
                        transactionId = UUID.randomUUID().toString();
                    }
                    // save log kpi
                    long proc = System.currentTimeMillis();
                    if ("|INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    }
                    // log topup
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", "", success, message, error_code, "", String.valueOf(amount), "topup", created_at, String.valueOf(amount));
                    logKpiService.pushLogRegVas(vasReg);
                    jsonObject1.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_T", lang));
                    long proc1 = System.currentTimeMillis() - start;
                    logger.info("tx: {}, Topup by lumicash fail with code: {}", logtx, error_code);
                    return jsonObject1;
                }
            } else {
                long proc = System.currentTimeMillis();
                logger.info("tx: {}, Topup by lumicash step 01 fail", logtx);
                jsonObject1 = new JsonObject();
                jsonObject1.addProperty("success", false);
                jsonObject1.addProperty("errorCode", "INTERNAL_ERROR");
                jsonObject1.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
                jsonObject1.add("data", new JsonObject());
                // logkpi topup
                String transactionId = UUID.randomUUID().toString();
                logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_INTERNAL_ERROR", transactionId);
                // log topup
                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, "TOPUP", "", "LUMICASH", transactionId, "false", errorUtils.getErrorDesc("R", 999, lang), "INTERNAL_ERROR", "", String.valueOf(amount), "topup", created_at, String.valueOf(amount));
                logKpiService.pushLogRegVas(vasReg);
                return jsonObject1;
            }
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.info("tx: {}, Topup by lumicash exception: {}", logtx, e.getMessage(), e);
            long proc = System.currentTimeMillis();
            // logkpi topup
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash", UUID.randomUUID().toString());
            return jsonObject;
        }
    }

    public JsonObject topupByLumicashStep01(String logtx, String msisdn, String msisdn_receiver, int amount, String lang) {
        long start = System.currentTimeMillis();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.add("Content-Type", "application/json");
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
//            headers.set("Authorization", "Bearer " + token);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn_receiver);
            jsonObject.addProperty("amount", amount);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("tx: {}, request_entity: {}", logtx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_account_recharge_lumicash(), entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("tx: {}, response: {}, ExecuteTime: {}", logtx, response, proc);
            JsonObject jsonObject1 = new Gson().fromJson(response.getBody(), JsonObject.class);
            return jsonObject1;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("tx: {}, Internal Error: {}", logtx, e.getMessage(), e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("tx: {}, Timeout Error: {}", logtx, e.getMessage(), e);
            return jsonObject;
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.info("tx: {}, Error: {}", logtx, e.getMessage(), e);
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
            return jsonObject;
        }
    }

    public JsonObject rechargeConfirm(String transactionId, String msisdn, String lang, String msisdn_receiver) {
        long start = System.currentTimeMillis();
        try {
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|START");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.add("Content-Type", "application/json");
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
//            headers.set("Authorization", "Bearer " + token);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn_receiver);
            jsonObject.addProperty("transactionId", transactionId);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_account_recharge_lumicash_confirm(), entity, String.class);
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|Response|" + response.getBody());
            JsonObject jsonObject1 = new Gson().fromJson(response.getBody(), JsonObject.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|ExecuteTime|" + proc);
            return jsonObject1;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            logger.error("rechargeConfirm|Msisdn|" + msisdn + "|Msisdn Receiver|" + msisdn_receiver + "|TransactionId|" + transactionId + "|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERRPR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_TOPUP, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_Confirm_R999_" + message, transactionId);
            return jsonObject;
        }
    }

    public JsonObject getListUsage(String msisdn, String fromDate, String toDate, int page, String type, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            String url = configuration4Burundi.getApi_tel_service_list_usage();
            HttpGetWithEntity httpGet = new HttpGetWithEntity(url);
            logger.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate
                    + "|Type|" + type + "|Page|" + page + "|START");
//            String token = getAccessToken();
//            if (token.equals("500")) {
//                JsonObject jsonObject = new JsonObject();
//                jsonObject.addProperty("success", false);
//                jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
//                jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
//                jsonObject.add("data", new JsonObject());
//                logger.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate + "|Token|Internal error");
//                return jsonObject;
//            } else if (token.equals("504")) {
//                JsonObject jsonObject = new JsonObject();
//                jsonObject.addProperty("success", false);
//                jsonObject.addProperty("errorCode", "TIME_OUT");
//                jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
//                jsonObject.add("data", new JsonObject());
//                logger.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate + "|Token|Timeout");
//                return jsonObject;
//            }
            CloseableHttpClient httpClient = HttpClients.createDefault();
            httpGet.setHeader("Content-Type", "application/json");
            httpGet.setHeader("Accept", "application/json");
            httpGet.setHeader("language", "en");
//            httpGet.setHeader("Authorization", "Bearer " + token);
            httpGet.setHeader("x-isdn", msisdn);
            httpGet.setHeader("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("type", type);
            jsonObject.addProperty("fromDate", fromDate);
            jsonObject.addProperty("toDate", toDate);
            jsonObject.addProperty("page", page);
            StringEntity entity = new StringEntity(jsonObject.toString());
            httpGet.setEntity(entity);
            // Thực hiện request
            CloseableHttpResponse response = httpClient.execute(httpGet);
            // Lấy kết quả
            String responseString = EntityUtils.toString(response.getEntity(), "UTF-8");

            logger.info("getListUsage|Msisdn|" + msisdn + "|Request|" + jsonObject);
            long proc = System.currentTimeMillis() - start;
            logger.info("getListUsage|Msisdn|" + msisdn + "|Response|" + responseString);
            logger.info("getListUsage|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
            JsonObject result = JsonParser.parseString(responseString).getAsJsonObject();

            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonObject());
            logger.error("getListUsage|Msisdn|" + msisdn + "|From|" + fromDate + "|To|" + toDate
                    + "|Type|" + type + "|Page|" + page + "|Exception|" + e.getMessage(), e);
            return jsonObject;
        }
    }

    public JsonObject getVasRegistered(String msisdn, String lang, String type) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            logger.info("getVasRegistered|Msisdn|" + msisdn + "|Lang|" + lang + "|START");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());

            HttpEntity<String> entity = new HttpEntity<>(headers);
            String url = configuration4Burundi.getApi_tel_service_registered() + "?isdn=" + msisdn + "&serviceType=" + type;
            logger.info("getVasRegistered|Msisdn|" + msisdn + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            long proc = System.currentTimeMillis() - start;
            logger.info("getVasRegistered|Msisdn|" + msisdn + "|Response|" + response + "|ExecuteTime|" + proc);
            JsonObject jsonObject = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            //
            JsonArray data = jsonObject.get("data").getAsJsonArray();
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getAsJsonObject().get("autoRenew").isJsonNull() || data.get(i).getAsJsonObject().get("autoRenew") == null) {
                    data.get(i).getAsJsonObject().addProperty("autoRenew", 0);
                }
                data.get(i).getAsJsonObject().addProperty("url", "");
//                if (data.get(i).getAsJsonObject().get("url").isJsonNull() || data.get(i).getAsJsonObject().get("url") == null) {
//                    data.get(i).getAsJsonObject().add("url",null);
//                }
                if (data.get(i).getAsJsonObject().get("remainBalance").isJsonNull() || data.get(i).getAsJsonObject().get("remainBalance") == null) {
                    data.get(i).getAsJsonObject().addProperty("remainBalance", 0);
                } else {
                    double remainBalance = data.get(i).getAsJsonObject().get("remainBalance").getAsDouble();
                    long r = Math.round(remainBalance);
                    data.get(i).getAsJsonObject().addProperty("remainBalance", r);
                }
            }
            return jsonObject;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
            jsonObject.add("data", new JsonArray());
            logger.info("getVasRegistered|Msisdn|" + msisdn + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
            jsonObject.add("data", new JsonArray());
            logger.info("getVasRegistered|Msisdn|" + msisdn + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.add("data", new JsonArray());
            logger.error("getVasRegistered|Msisdn|" + msisdn + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            return jsonObject;
        }
    }

    public JsonObject telServiceUnregister(String tx, String msisdn, String serviceType, String serviceCode, String packageCode, String lang) {
        JsonObject response_result;
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            // serviceCode = packageCode
            jsonObject.addProperty("serviceCode", serviceCode);
            jsonObject.addProperty("packageCode", packageCode);
            jsonObject.addProperty("serviceType", serviceType);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("call api| tx: {}, entity: {}", tx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_unregister_uri(), entity, String.class);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            logger.info("tx: {}, response: {}, proc: {}", tx, response, System.currentTimeMillis() - start);
            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            logger.error("tx: {}, exception: {}", tx, e.getMessage(), e);
            response_result = new JsonObject();
            response_result.addProperty("success", false);
            response_result.addProperty("errorCode", "INTERNAL_ERROR");
            response_result.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_T", lang));
            response_result.add("data", new JsonObject());
            return response_result;
        } catch (ResourceAccessException e) {
            logger.error("tx: {}, exception: {}", tx, e.getMessage(), e);
            response_result = new JsonObject();
            response_result.addProperty("success", false);
            response_result.addProperty("errorCode", "TIME_OUT");
            response_result.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_T", lang));
            response_result.add("data", new JsonObject());
            return response_result;
        } catch (Exception e) {
            logger.error("tx: {}, exception: {}", tx, e.getMessage(), e);
            response_result = new JsonObject();
            response_result.addProperty("success", false);
            response_result.addProperty("errorCode", "UNDEFINED_ERROR");
            response_result.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            response_result.add("data", new JsonObject());
            return response_result;
        }
    }

    private String formatMsisdn(String msisdn) {
        msisdn = msisdn.replaceAll(" ", "");
        if (msisdn.startsWith("+257")) {
            msisdn = msisdn.replace("+257", "");
        }
        if (msisdn.startsWith("257") && msisdn.length() == 11) {
            msisdn = msisdn.replace("257", "");
        }
        return msisdn;
    }

    public JsonObject sendOtp(String msisdn, String transactionId, String lang, String transType) {
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            logger.info("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Lang|" + lang + "|START|");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject req = new JsonObject();
            req.addProperty("isdn", msisdn);
            req.addProperty("transactionId", transactionId);
            req.addProperty("transType", transType);
            HttpEntity<String> entity = new HttpEntity<String>(req.toString(), headers);
            logger.info("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_common_resend_otp(), entity, String.class);
            logger.info("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Response|" + response.getBody());
            long proc = System.currentTimeMillis() - start;
            logger.info("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|ExecuteTime|" + proc);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "INTERNAL_ERROR_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "TIME_OUT_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", 999, lang));
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            logger.error("sendOtp|Msisdn|" + msisdn + "|TransactionId|" + transactionId + "|Exception|" + e.getMessage(), e);
            return jsonObject;
        }
    }

    public JsonObject registerPackageV2(String tx, String msisdn, String serviceType, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver, String otp) {
        JsonObject reg_vas_result = new JsonObject();
        long start = System.currentTimeMillis();
        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            JsonObject result = callApiRegisterPackageV2(tx, msisdn, serviceType, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver);
            String success = result.get("success").getAsString();
            String transactionId_lumicash = "";
            String paymentCode = "";
            String transactionId_payment = "";
            String amount = "0.0";
            String amount_init = "0.0";
            String message = "";
            String error_code = result.get("errorCode").getAsString();
            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
                // reg vas by lumicash
                if (result.get("data").isJsonNull() || result.get("data") == null) {
                    reg_vas_result.addProperty("success", success);
                    reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
                    reg_vas_result.addProperty("errorCode", error_code);
                    reg_vas_result.add("data", new JsonObject());
                    long proc = System.currentTimeMillis();
                    // logkpi register
                    String transactionId = UUID.randomUUID().toString();
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_Data response null", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "Request", created_at, amount_init);
                    logKpiService.pushLogRegVas(vasReg);
                    return reg_vas_result;
                }
                JsonObject data = result.get("data").getAsJsonObject();
                String transactionId = data.get("transactionId").getAsString();
                if (success.equals("true")) {
                    // logkpi register
                    long proc_request = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc_request, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc_request - start), "Lumicash_RequestBCCS_OK", transactionId);
                    amount = data.get("totalAmount").getAsString();
                    amount_init = data.get("amount").getAsString();
                    // payment 1 step
                    String transType = "2";
                    if (msisdn.equals(msisdn_receiver)) {
                        transType = "1";
                    }
                    String desc = "reg_" + packageCode;
                    JsonObject payment_1_step = lumicashService.paymentOneStep(transactionId, msisdn, msisdn_receiver, amount, transType, desc, otp, lang);
                    String payment_responseCode = payment_1_step.get("ResponseCode").getAsString();
                    message = payment_1_step.get("ResponseMessage").getAsString();
                    if (payment_responseCode.equals("01")) {
                        // payment success
                        transactionId_lumicash = payment_1_step.get("TransactionId").getAsString();
                        paymentCode = payment_1_step.get("PaymentCode").getAsString();
                        transactionId_payment = payment_1_step.get("TransactionId").getAsString();
                        // bccs confirm
                        JsonObject regVasConfirm = regVasConfirmOTP(transactionId, msisdn, lang, "");
                        String confirm_success = regVasConfirm.get("success").getAsString();
                        error_code = regVasConfirm.get("errorCode").getAsString();
                        if (confirm_success.equals("true")) {
                            // confirm success
                            long proc = System.currentTimeMillis();
                            logger.info("success|tx: {}", tx);
                            regVasConfirm.addProperty("message", errorUtils.getErrorDesc("success.reg.vas.lumicash", lang));
                            // logkpi register
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), error_code, transactionId);
                            // log register vas
                            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "", created_at, amount_init);
                            logKpiService.pushLogRegVas(vasReg);
                            logKpiService.pushLogRegVasMission(vasReg);
                            return regVasConfirm;
                        } else {
                            // confirm fail
                            // refund
                            desc = desc + "_refund";
                            if (error_code.equals("DELIVERY_ERROR")) {
                                JsonObject refund = lumicashService.refundPaymentOneStepV3(tx, msisdn, amount, transType, desc, otp, 2, paymentCode, transactionId_payment, lang, transactionId);
//                                error_code = refund.get("errorCode").getAsString();
                                payment_responseCode = refund.get("ResponseCode").getAsString();
                                message = refund.get("ResponseMessage").getAsString();
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_RVL", lang));
                                reg_vas_result.addProperty("errorCode", payment_responseCode);
                                long proc = System.currentTimeMillis();
                                logger.info("confirm fail and refund|DELIVERY_ERROR|tx: {}", tx);
                                // logkpi register
                                if ("500|504|".contains(payment_responseCode)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Refund_" + payment_responseCode, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Refund_" + payment_responseCode, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            } else {
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVT", lang));
                                reg_vas_result.addProperty("errorCode", error_code);
                                long proc = System.currentTimeMillis();
                                logger.info("confirm fail without refund|error code: {}|tx: {}", error_code, tx);
                                // logkpi register
                                if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            }
                        }
                    } else {
                        // payment fail
//                        error_code = payment_1_step.get("errorCode").getAsString();
                        message = payment_1_step.get("ResponseMessage").getAsString();
                        reg_vas_result = new JsonObject();
                        reg_vas_result.addProperty("success", false);
                        reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_W", lang));
                        reg_vas_result.addProperty("errorCode", error_code);
                        long proc = System.currentTimeMillis();
                        logger.info("payment fail|tx: {}", tx);
                        // logkpi register
                        if ("|500|504|".contains("|" + payment_responseCode + "|")) {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        } else {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        }                   // log register vas
                        VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "payment", created_at, amount_init);
                        logKpiService.pushLogRegVas(vasReg);
                        return reg_vas_result;
                    }

                } else {
                    // request fail
                    long proc = System.currentTimeMillis();
                    logger.info("request fail|error_code: {}|tx: {}", error_code, tx);
                    // logkpi register
                    if ("|INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                    return result;
                }
            } else {
                // reg vas by telco
                message = result.get("message").getAsString();
                error_code = result.get("errorCode").getAsString();
                String transactionId = "";
                if (success.equals("true")) {
                    // log register vas
                    JsonObject data = result.get("data").getAsJsonObject();
                    amount = data.get("totalAmount").getAsString();
                    amount_init = data.get("amount").getAsString();
                    transactionId = data.get("transactionId").getAsString();
                    long proc = System.currentTimeMillis();
                    logger.info("success|tx: {}", tx);
                    // logkpi register
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS_OK", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "", created_at, amount_init);
                    logKpiService.pushLogRegVas(vasReg);
                } else {
                    long proc = System.currentTimeMillis();
                    logger.info("fail|tx: {}, error_code: {}", tx, error_code);
                    // logkpi register
                    if ("|INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "Request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                }
                return result;
            }
        } catch (Exception e) {
            logger.error( "tx: {}, Error: {}", tx, e.getMessage(), e);
            reg_vas_result.addProperty("success", false);
            reg_vas_result.addProperty("code", 400);
            reg_vas_result.addProperty("desc", "Register package fail");
            long proc = System.currentTimeMillis();
            // logkpi register
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), paymentMethod + "_R999_" + message, UUID.randomUUID().toString());
        }
        return null;
    }
    public JsonObject registerPackageV3(String tx, String msisdn, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver, String otp) {
        JsonObject reg_vas_result = new JsonObject();
        long start = System.currentTimeMillis();
        String created_at = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            JsonObject result = callApiRegisterPackageV3(tx, msisdn, serviceCode, packageCode, paymentMethod, lang, autoRenew, msisdn_receiver);
            String success = result.get("success").getAsString();
            String transactionId_lumicash = "";
            String paymentCode = "";
            String transactionId_payment = "";
            String amount = "0.0";
            String amount_init = "0.0";
            String message = "";
            String error_code = result.get("errorCode").getAsString();
            if (paymentMethod.equalsIgnoreCase("LUMICASH")) {
                // reg vas by lumicash
                if (result.get("data").isJsonNull() || result.get("data") == null) {
                    reg_vas_result.addProperty("success", success);
                    reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
                    reg_vas_result.addProperty("errorCode", error_code);
                    reg_vas_result.add("data", new JsonObject());
                    long proc = System.currentTimeMillis();
                    // logkpi register
                    String transactionId = UUID.randomUUID().toString();
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_Data response null", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "Request", created_at, amount_init);
                    logKpiService.pushLogRegVas(vasReg);
                    return reg_vas_result;
                }
                JsonObject data = result.get("data").getAsJsonObject();
                String transactionId = data.get("transactionId").getAsString();
                if (success.equals("true")) {
                    // logkpi register
                    long proc_request = System.currentTimeMillis();
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc_request, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc_request - start), "Lumicash_RequestBCCS_OK", transactionId);
                    amount = data.get("totalAmount").getAsString();
                    amount_init = data.get("amount").getAsString();
                    // payment 1 step
                    String transType = "2";
                    if (msisdn.equals(msisdn_receiver)) {
                        transType = "1";
                    }
                    String desc = "reg_" + packageCode;
                    JsonObject payment_1_step = lumicashService.paymentOneStepV3(tx, transactionId, msisdn, msisdn_receiver, amount, transType, desc, otp, lang);
                    String payment_responseCode = payment_1_step.get("ResponseCode").getAsString();
                    message = payment_1_step.get("ResponseMessage").getAsString();
                    if (payment_responseCode.equals("01")) {
                        // payment success
                        transactionId_lumicash = payment_1_step.get("TransactionId").getAsString();
                        paymentCode = payment_1_step.get("PaymentCode").getAsString();
                        transactionId_payment = payment_1_step.get("TransactionId").getAsString();
                        // bccs confirm
                        JsonObject regVasConfirm = regVasConfirmOTPV3(tx, transactionId, msisdn, lang, "");
                        String confirm_success = regVasConfirm.get("success").getAsString();
                        error_code = regVasConfirm.get("errorCode").getAsString();
                        if (confirm_success.equals("true")) {
                            // confirm success
                            long proc = System.currentTimeMillis();
                            logger.info("tx: {}, Finish success!", tx);
                            regVasConfirm.addProperty("message", errorUtils.getErrorDesc("success.reg.vas.lumicash", lang));
                            // logkpi register
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), error_code, transactionId);
                            // log register vas
                            VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "", created_at, amount_init);
                            logKpiService.pushLogRegVas(vasReg);
                            logKpiService.pushLogRegVasMission(vasReg);
                            return regVasConfirm;
                        } else {
                            // confirm fail
                            // refund
                            desc = desc + "_refund";
                            if (error_code.equals("DELIVERY_ERROR")) {
                                logger.info("tx: {}, Begin refund ...", tx);
                                JsonObject refund = lumicashService.refundPaymentOneStepV3(tx, msisdn, amount, transType, desc, otp, 2, paymentCode, transactionId_payment, lang, transactionId);
                                error_code  = refund.get("ResponseCode").getAsString();
                                message = refund.get("ResponseMessage").getAsString();
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVL", lang));
                                reg_vas_result.addProperty("errorCode", error_code);
                                long proc = System.currentTimeMillis();
                                logger.info("tx: {}, End refund with result: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                                // logkpi register
                                if ("500|504|".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Refund_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            } else {
                                reg_vas_result = new JsonObject();
                                reg_vas_result.addProperty("success", false);
                                reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", error_code + "_RVT", lang));
                                reg_vas_result.addProperty("errorCode", error_code);
                                long proc = System.currentTimeMillis();
                                logger.info("tx: {}, no refund with code: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                                // logkpi register
                                if ("INTERNAL_ERROR|TIME_OUT".contains(error_code)) {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                } else {
                                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Confirm_" + error_code, transactionId);
                                }
                                // log register vas
                                VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "confirm", created_at, amount_init);
                                logKpiService.pushLogRegVas(vasReg);
                                return reg_vas_result;
                            }
                        }
                    } else {
                        // payment fail
//                        error_code = payment_1_step.get("errorCode").getAsString();
                        message = payment_1_step.get("ResponseMessage").getAsString();
                        reg_vas_result = new JsonObject();
                        reg_vas_result.addProperty("success", false);
                        reg_vas_result.addProperty("message", errorUtils.getErrorDesc("C", payment_responseCode + "_W", lang));
                        reg_vas_result.addProperty("errorCode", error_code);
                        long proc = System.currentTimeMillis();
                        logger.warn("tx: {}, code: {}, payment fail: {}", tx, payment_responseCode, message);
                        // logkpi register
                        if ("|500|504|".contains("|" + payment_responseCode + "|")) {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        } else {
                            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, proc_request, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - proc_request), "Lumicash_Payment_" + error_code, transactionId);
                        }                   // log register vas
                        VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, payment_responseCode, transactionId_lumicash, amount, "payment", created_at, amount_init);
                        logKpiService.pushLogRegVas(vasReg);
                        return reg_vas_result;
                    }

                } else {
                    // request fail
                    long proc = System.currentTimeMillis();
                    logger.warn("tx: {}, request fail: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    if ("|INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Lumicash_RequestBCCS_" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, transactionId_lumicash, amount, "request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                    return result;
                }
            } else {
                // reg vas by telco
                message = result.get("message").getAsString();
                error_code = result.get("errorCode").getAsString();
                String transactionId = "";
                if (success.equals("true")) {
                    // log register vas
                    JsonObject data = result.get("data").getAsJsonObject();
                    amount = data.get("totalAmount").getAsString();
                    amount_init = data.get("amount").getAsString();
                    transactionId = data.get("transactionId").getAsString();
                    long proc = System.currentTimeMillis();
                    logger.info("tx: {}, request success: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS_OK", transactionId);
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "", created_at, amount_init);
                    logKpiService.pushLogRegVas(vasReg);
                } else {
                    long proc = System.currentTimeMillis();
                    logger.warn("tx: {}, request fail: {}, ExecuteTime: {}", tx, error_code, (proc - start));
                    // logkpi register
                    if ("|INTERNAL_ERROR|TIME_OUT|".contains(error_code)) {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), "Telco_RequestBCCS" + error_code, transactionId);
                    } else {
                        logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_SUCCESS, (int) (proc - start), "Telco_RequestBCCS" + error_code, transactionId);
                    }
                    // log register vas
                    VasRegEntity vasReg = new VasRegEntity(msisdn, msisdn_receiver, serviceCode, packageCode, paymentMethod, transactionId, success, message, error_code, "", amount, "Request", created_at, amount);
                    logKpiService.pushLogRegVas(vasReg);
                }
                return result;
            }
        } catch (Exception e) {
            logger.error("tx: {}, Exception: {}", tx, e.getMessage(), e);
            reg_vas_result.addProperty("success", false);
            reg_vas_result.addProperty("code", 400);
            reg_vas_result.addProperty("desc", "Register package fail");
            long proc = System.currentTimeMillis();
            // logkpi register
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), paymentMethod + "_R999_" + message, UUID.randomUUID().toString());
        }
        return null;
    }
    public JsonObject callApiRegisterPackageV2(String tx, String msisdn, String serviceType, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver) {
        long start = System.currentTimeMillis();

        HttpEntity<String> entity = null;
        ResponseEntity<String> response = null;

        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("receiverIsdn", msisdn_receiver);
            if(serviceType == null || serviceType.isEmpty()) {
                if (serviceCode.equalsIgnoreCase("VAS")) {
                    // serviceCode = packageCode
                    jsonObject.addProperty("serviceCode", packageCode);
                    jsonObject.addProperty("packageCode", packageCode);
                } else {
                    jsonObject.addProperty("serviceCode", serviceCode);
                    jsonObject.addProperty("packageCode", packageCode);
                }
                jsonObject.addProperty("serviceType", serviceCode);
            } else if (serviceType.equalsIgnoreCase("data")) {
                packageCode = serviceCode;
                serviceCode = serviceType;
                jsonObject.addProperty("serviceCode", serviceCode);
                jsonObject.addProperty("packageCode", packageCode);
                jsonObject.addProperty("serviceType", serviceType);
            } else {
                jsonObject.addProperty("serviceCode", serviceCode);
                jsonObject.addProperty("packageCode", packageCode);
                jsonObject.addProperty("serviceType", serviceType);
            }
            jsonObject.addProperty("paymentMethod", paymentMethod);
            jsonObject.addProperty("autoRenew", Integer.valueOf(autoRenew));
            entity = new HttpEntity<String>(jsonObject.toString(), headers);

            logger.info("tx: {}, request: {}", tx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));
            response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_uri_v2(), entity, String.class);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            logger.info("tx: {}, response: {}, execute-time: {}", tx, response, (System.currentTimeMillis() - start));
            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());

            logger.error("tx: {}, error: {}",tx, e.getMessage(), e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());

            logger.error("tx: {}, error: {}",tx, e.getMessage(), e);            return jsonObject;
        } catch (Exception e) {
            logger.error("tx: {}, error: {}",tx, e.getMessage(), e);            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            String type = "Telco";
            if (paymentMethod.equalsIgnoreCase("Lumicash")) {
                type = "Lumicash";
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), type + "_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
            return jsonObject;
        }
    }
    public JsonObject callApiRegisterPackageV3(String tx, String msisdn, String serviceCode, String packageCode, String
            paymentMethod, String lang, String autoRenew, String msisdn_receiver) {
        long start = System.currentTimeMillis();
        try {
            msisdn = formatMsisdn(msisdn);
            msisdn_receiver = formatMsisdn(msisdn_receiver);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("receiverIsdn", msisdn_receiver);
            if (serviceCode.equalsIgnoreCase("VAS")) {
                // serviceCode = packageCode
                jsonObject.addProperty("serviceCode", packageCode);
                jsonObject.addProperty("packageCode", packageCode);
            } else {
                jsonObject.addProperty("serviceCode", serviceCode);
                jsonObject.addProperty("packageCode", packageCode);
            }
            jsonObject.addProperty("serviceType", serviceCode);
            jsonObject.addProperty("paymentMethod", paymentMethod);
            jsonObject.addProperty("autoRenew", Integer.valueOf(autoRenew));
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("tx: {} --> Request Entity: {}", tx, entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_register_uri_v2(), entity, String.class);
            logger.info("tx: {}, Response: {}, ExecuteTime: {}", tx, response, (System.currentTimeMillis() - start));
            return JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {} Internal error", tx, e);
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.error("tx: {} Timeout error", tx, e);
            return jsonObject;
        } catch (Exception e) {
            logger.error("tx: {} Error: {}", tx, e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
            jsonObject.add("data", new JsonObject());
            long proc = System.currentTimeMillis();
            String message = e.getMessage();
            if (message.length() > 255) {
                message = message.substring(0, 255);
            }
            String type = "Telco";
            if (paymentMethod.equalsIgnoreCase("Lumicash")) {
                type = "Lumicash";
            }
            logKpiService.pushLogKpi(LogKpiService.LOG_REGISTERMI_TIME, start, proc, LogKpiService.LOG_STATUS_FAIL, (int) (proc - start), type + "_RequestBCCS_R999_" + message, UUID.randomUUID().toString());
            return jsonObject;
        }
    }

    public JsonObject onOffAutorenew(String msisdn, String serviceCode, String packageCode, String serviceType, int autoRenew, String lang) {
        try {
            long start = System.currentTimeMillis();
            msisdn = formatMsisdn(msisdn);
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|packageCode|" + packageCode + "|serviceCode|"
                    + serviceCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "|Lang|" + lang + "|START|");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("Accept", "application/json");
            headers.add("language", lang);
            headers.set("x-isdn", msisdn);
            headers.set("apikey", configuration4Burundi.getBccs_api_key());
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("isdn", msisdn);
            jsonObject.addProperty("serviceCode", serviceCode);
            jsonObject.addProperty("packageCode", packageCode);
            jsonObject.addProperty("serviceType", serviceType);
            jsonObject.addProperty("autoRenew", autoRenew);
            HttpEntity<String> entity = new HttpEntity<String>(jsonObject.toString(), headers);
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|Package|" + packageCode + "|Request|" + entity.toString().replace(configuration4Burundi.getBccs_api_key(), "*****"));

            ResponseEntity<String> response = restTemplate.postForEntity(configuration4Burundi.getApi_tel_service_on_off_auto_renew(), entity, String.class);
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|Package|" + packageCode + "|Response|" + response);
            JsonObject result = JsonParser.parseString(response.getBody().toString()).getAsJsonObject();
            long proc = System.currentTimeMillis() - start;
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|packageCode|" + packageCode + "|serviceCode|"
                    + serviceCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "|Lang|" + lang + "|ExecuteTime|" + proc);

            String message = "";
            if (result != null && result.has("message") && !result.get("message").isJsonNull())
                message = result.get("message").getAsString();

            if (message.equalsIgnoreCase("success"))
                result.addProperty("message", errorUtils.getErrorDesc("success", lang));

            return result;
        } catch (HttpServerErrorException.InternalServerError e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "INTERNAL_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "500_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|Package|" + packageCode + "|Internal error");
            return jsonObject;
        } catch (ResourceAccessException e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "TIME_OUT");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("C", "504_S", lang));
            jsonObject.add("data", new JsonObject());
            logger.info("onOffAutorenew|Msisdn|" + msisdn + "|Package|" + packageCode + "|Timeout");
            return jsonObject;
        } catch (Exception e) {
            logger.error("onOffAutorenew|Msisdn|" + msisdn + "|packageCode|" + packageCode + "|serviceCode|"
                    + serviceCode + "|serviceType|" + serviceType + "|autoRenew|" + autoRenew + "|Lang|" + lang + "|Exception|" + e.getMessage(), e);
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("success", false);
            jsonObject.addProperty("errorCode", "UNDEFINED_ERROR");
            jsonObject.addProperty("message", errorUtils.getErrorDesc("R", "999", lang));
            jsonObject.add("data", new JsonObject());
            return jsonObject;
        }
    }
}
