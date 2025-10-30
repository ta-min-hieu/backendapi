package com.ringme.superapp.api.service;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import com.ringme.superapp.api.dao.mysql.OASetupDao;
import com.ringme.superapp.api.dao.mysql.entity.OASetupEntity;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.utils.ReengStringUtils;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.HttpConnectionManager;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.methods.RequestEntity;
import org.apache.commons.httpclient.methods.StringRequestEntity;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.XML;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

@Service
@Log4j2
public class RegisterPackageService {
    private HttpClient httpTransport;
    @Autowired
    private Configuration4Kakoak timorCfg;
    private static String CHARSET = "UTF-8";
    private static String TYPE = "text/xml";
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private OASetupDao oaSetupDao;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private MyTelemorService myTelemorService;

    private void instanceHttpTransport() {
        if (httpTransport == null) {
            httpTransport = new HttpClient(new MultiThreadedHttpConnectionManager());
            HttpConnectionManager conMgr = httpTransport.getHttpConnectionManager();
            HttpConnectionManagerParams conPars = conMgr.getParams();
            conPars.setConnectionTimeout(10000);
            conPars.setSoTimeout(120000);
        }
    }

    public JSONObject regVas(String msisdn, String serviceName, String action) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
        String soapResponse = "";
//        msisdn = getMsisdnLumitelV2(msisdn);
        try {
//            String soapAction = lumitelTopUP.getSoapAction();
            String url = timorCfg.getCancel_vas_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegister_vas_template();
            if (action.equals("1")) {
                soapReq = soapReq.replace("#ACTION", "0");
            } else if (action.equals("2")) { // huy
                soapReq = timorCfg.getCancel_vas_template();
                // 1 dang ky, 2 huy
                soapReq = soapReq.replace("#ACTION", "1");

            }
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn);
            // ten goi cuoc
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            log.info("URL|" + url + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regVas|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            response = jsonObject
                    .getJSONObject("S:Envelope")
                    .getJSONObject("S:Body")
                    .getJSONObject("subscriberResponse");

            long proc = System.currentTimeMillis() - start;
            log.info("regVas|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    public JSONObject regData(String msisdn, String serviceName, String action, String is_charge) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
        String soapResponse = "";
//        msisdn = getMsisdnLumitelV2(msisdn);
        try {
//            String soapAction = lumitelTopUP.getSoapAction();

            String url = timorCfg.getCancel_data_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegister_data_template();

            if (action.equals("2")) { // huy goi
                soapReq = timorCfg.getCancel_data_template();
//                soapReq = soapReq.replace("#PARAMS", "1");
            }
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#IS_CHARGE", is_charge);
            // ten goi cuoc
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            log.info("regData|Msisdn|" + msisdn + "|PakgName|" + serviceName + "|URL|" + url + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regData|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            if (action.equals("1")) {
                response = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:registerDataResponse")
                        .getJSONObject("return");
                if (response.has("errCode")) {
                    int code = response.getInt("errCode");
                    if (code == 0) {
//                        String message = resourceService.getMessage("reg.package.success", "en", "VN");
//                        message = String.format(message, serviceName, myTelemorService.getBonusBuyPackage(serviceName), myTelemorService.getExpireBonusBuyPackage(serviceName));
                        // new message oa
                        String message = myTelemorService.getPackageDesc("MESS");
                        message = message.replace("_PACKAGE_NAME_", serviceName) + myTelemorService.getPackageDesc(serviceName);
                        sendOA(msisdn, message);
                    }
                }
            } else if (action.equals("2")) {
                response = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:unregisterDataResponse")
                        .getJSONObject("return");
            }
            long proc = System.currentTimeMillis() - start;
            log.info("regData|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    public JSONObject checkData(String msisdn) {
        JSONObject response;
        long start = System.currentTimeMillis();
        String soapReq = "";
        instanceHttpTransport();
        String soapResponse = "";
        try {
            String url = timorCfg.getCheck_data_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getCheck_data_template();
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn);
            // command CHECK
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            log.info("URL|" + url + "|Template|" + soapReq);
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("checkData|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            response = jsonObject
                    .getJSONObject("SOAP-ENV:Envelope")
                    .getJSONObject("SOAP-ENV:Body")
                    .getJSONObject("ns2:GetPackageSubInfoResponse");
            long proc = System.currentTimeMillis() - start;
            log.info("checkData|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    private String getMsisdnLumitelV2(String number) {
        return number
                .replaceFirst("\\+", "")
//                .replaceFirst("670", "")
                ;
    }

    public static void main(String[] args) {
//        String soapResponse = "<?xml version=\"1.0\" ?><S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\"><S:Body><ns2:registerDataResponse xmlns:ns2=\"http://process.ws.call.viettel.com/\"><return><description>Ita rejista ona pakote DJ ho susesu. Folin $1, hetan pulsa promosaun $20 no hodi asesu ba facebook, youtube, Whatsapp, PUBG no Arena of Valor. Bonus uza Timor TV gratuita durante loron 7. Validade loron 7.Bonus 15% wainhira sosa pakote liu husi Kakoak, Download kakoak agora  (https://kakoak.tls.tl/) hodi hetan promosaun. Obrigada!</description><errCode>0</errCode></return></ns2:registerDataResponse></S:Body></S:Envelope>";
//        String soapResponse = "<?xml version=\"1.0\" ?><S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\"><S:Body><ns2:registerDataResponse xmlns:ns2=\"http://process.ws.call.viettel.com/\"><return><description>Ita boot nia assinante blokeado</description><errCode>5</errCode></return></ns2:registerDataResponse></S:Body></S:Envelope>";
//        String soapResponse = "<S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\">\n" +
//                "  <S:Body>\n" +
//                "  <ns2:checkDataResponse xmlns:ns2=\"http://process.ws.call.viettel.com/\">\n" +
//                "  <return>\n" +
//                "  <description>Ita uza pakote: DJ, USD=160000000USD, exp=14-08-2023 19:42; DU ho kapasidade laiha limitasaun no validade  24 oras; DU4G, , exp=15-06-2023 11:37; DU7, , exp=21-06-2023 11:32; DIAMOND, , exp=12-07-2023 08:42; 4GD0. Ba informasaun, bolu ba 188</description>\n" +
//                "  <errCode>0</errCode>\n" +
//                "  </return>\n" +
//                "  </ns2:checkDataResponse>\n" +
//                "  </S:Body>\n" +
//                "</S:Envelope>";
//        String soapResponse = "<?xml version=\"1.0\"?><S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\" ><S:Body><sqlResponse xmlns:ns=\"http://service.viettel.com\"><responseCode>440</responseCode></sqlResponse></S:Body></S:Envelope>";
//
//        JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
//        System.out.println("DATA|" + jsonObject);
//        JSONObject response = jsonObject
//                .getJSONObject("S:Envelope")
//                .getJSONObject("S:Body")
//                .getJSONObject("sqlResponse");
//        System.out.println("response|" + response);
        String msisdn = "67197391";
        System.out.println("-------" + fixTimorMsisdn(msisdn));
        String msid = "+67076797570";
        System.out.println("-------" + msid.replace("+", ""));
    }

    public JSONObject regVTFree(String msisdn, String serviceName, String is_charge) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
        String soapResponse = "";
        try {
            msisdn = getMsisdnLumitelV2(msisdn);
            String url = timorCfg.getRegister_vtf_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegister_vtf_template();
            // so thue bao
            soapReq = soapReq.replace("#USER", timorCfg.getVasDataUser());
            soapReq = soapReq.replace("#PASS", timorCfg.getVasDataPass());
            soapReq = soapReq.replace("#MSISDN", msisdn);
            // ten goi cuoc
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            soapReq = soapReq.replace("#IS_CHARGE", is_charge);
            soapReq = soapReq.replace("#SEND_SMS", "0");
            log.info("regVTFree|Msisdn|" + msisdn + "|PkgName|" + serviceName + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            httpTransport.executeMethod(post);
            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regVTFree|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            JSONObject jsonObject1 = new JSONObject();
            jsonObject1 = jsonObject
                    .getJSONObject("S:Envelope")
                    .getJSONObject("S:Body")
                    .getJSONObject("ns2:registerVTFreeResponse");

            if (jsonObject1.has("Result")) {
                JSONObject result = jsonObject1.getJSONObject("Result");
                if (result.has("errCode")) {
                    int code = result.getInt("errCode");
                    String description = result.getString("description");
                    if (code == 0) {
//                        String message = resourceService.getMessage("reg.package.success", "en", "VN");
//                        message = String.format(message, serviceName, myTelemorService.getBonusBuyPackage(serviceName), myTelemorService.getExpireBonusBuyPackage(serviceName));
                        // new message oa
                        String message = myTelemorService.getPackageDesc("MESS");
                        message = message.replace("_PACKAGE_NAME_", serviceName) + myTelemorService.getPackageDesc(serviceName);
                        sendOA(msisdn, message);
                        response.put("code", 200);
                    } else {
                        response.put("code", code);
                    }
                    response.put("desc", description);
                    response.put("message", description);
                }
            }
            long proc = System.currentTimeMillis() - start;
            log.info("regVTFree|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    public JSONObject checkVTFree(String msisdn, String actionType) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        instanceHttpTransport();
        String soapResponse = "";
        try {
            String url = timorCfg.getRegister_vtf_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getCheck_vtf_template();
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", actionType);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            log.info("checkVTFree|Url|" + url + "|soapRequest|" + soapReq);
            httpTransport.executeMethod(post);
            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("checkVTFree|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            response = jsonObject
                    .getJSONObject("S:Envelope")
                    .getJSONObject("S:Body")
                    .getJSONObject("ns2:checkVTFreeResponse")
                    .getJSONObject("result");
            long proc = System.currentTimeMillis() - start;
            log.info("checkVTFree|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }
        return response;
    }

    public void deletePackages(String msisdn) {
        try {
            msisdn = msisdn.replace("\\+", "");
            JSONObject jsonObject = checkData(msisdn);
            if (jsonObject.has("ns2:PackageSubInfo")) {
                JSONArray jsonArray = jsonObject.getJSONArray("ns2:PackageSubInfo");
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject object = jsonArray.getJSONObject(i);
                    if (object.has("ns2:system") && object.getString("ns2:system").equalsIgnoreCase("DATA")) {
                        String package_code = object.getString("ns2:packageCode");
                        regData(msisdn, package_code, "2", "");
                    }
                    if (object.has("ns2:system") && object.getString("ns2:system").equalsIgnoreCase("VAS")) {
                        String package_code = object.getString("ns2:packageCode");
                        regVas(msisdn, package_code, "2");
                    }
                }
            }
        } catch (Exception e) {
            log.error("deletePackages|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
    }

    public JSONObject regDataV1(String msisdn, String serviceName, String action, String is_charge) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
//        String wsdl = lumitelTopUP.getWsdlLocation();
//        PostMethod post = new PostMethod(wsdl);
        String soapResponse = "";
//        msisdn = getMsisdnLumitelV2(msisdn);
        try {
//            String soapAction = lumitelTopUP.getSoapAction();

            String url = timorCfg.getCancel_data_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegister_data_template_v1();

            if (action.equals("2")) { // huy goi
                soapReq = timorCfg.getCancel_data_template();
//                soapReq = soapReq.replace("#PARAMS", "1");
            }
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#IS_CHARGE", is_charge);
            // ten goi cuoc
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            log.info("regDataV1|URL|" + url + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            log.info("regDataV1|soapRequest|" + soapReq);
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regDataV1|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            if (action.equals("1")) {
                response = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:registerDataResponse")
                        .getJSONObject("return");
            } else if (action.equals("2")) {
                response = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:unregisterDataResponse")
                        .getJSONObject("return");
            }
            long proc = System.currentTimeMillis() - start;
            log.info("regDataV1|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error(e.getMessage() + "|" + msisdn + "|" + serviceName + "|", e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
        }

        return response;
    }

    public JSONObject regDataV2(String msisdn, String serviceName, String action, String is_charge) {
        JSONObject response = new JSONObject();
        long start = System.currentTimeMillis();
        String soapReq = "";
        String res = "-1";
        instanceHttpTransport();
        String soapResponse = "";
        msisdn = getMsisdnLumitelV2(msisdn);
        try {

            String url = timorCfg.getWsdlVasData();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getVas_data_template_reg();

            if (action.equals("2")) { // huy goi
                soapReq = timorCfg.getCancel_data_template();
//                soapReq = soapReq.replace("#PARAMS", "1");
            }
            // so thue bao
            soapReq = soapReq.replace("#USER", timorCfg.getVasDataUser());
            soapReq = soapReq.replace("#PASS", timorCfg.getVasDataPass());
            soapReq = soapReq.replace("#MSISDN", msisdn);
            soapReq = soapReq.replace("#IS_CHARGE", is_charge);
            // ten goi cuoc
            soapReq = soapReq.replace("#SUB_SERVICE_NAME", serviceName);
            log.info("regDataV2|Msisdn|" + msisdn + "|PkgName|" + serviceName + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regDataV2|Msisdn|" + msisdn + "|PkgName|" + serviceName + "|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            JSONObject jsonObject1 = new JSONObject();
            if (action.equals("1")) {
                jsonObject1 = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:registerDataResponse")
                        .getJSONObject("return");
            } else if (action.equals("2")) {
                jsonObject1 = jsonObject
                        .getJSONObject("S:Envelope")
                        .getJSONObject("S:Body")
                        .getJSONObject("ns2:unregisterDataResponse")
                        .getJSONObject("return");
            }
            if (jsonObject1.has("errCode")) {
                int code = jsonObject1.getInt("errCode");
                String description = jsonObject1.getString("description");
                if (code == 0) {
//                    String message = "";
//                    switch (serviceName) {
//                        case "DU":
//                            message = resourceService.getMessage("reg.package.success-unlimited.du.oa", "en", "VN");
//                            break;
//                        case "Kakoak25":
//                            message = resourceService.getMessage("reg.package.success.k25", "en", "VN");
//                            break;
//                        case "Kakoak50":
//                            message = resourceService.getMessage("reg.package.success.k50", "en", "VN");
//                            break;
//                        default:
//                            message = resourceService.getMessage("reg.package.success", "en", "VN");
//                            break;
//                    }
//                    message = String.format(message, serviceName, myTelemorService.getBonusBuyPackage(serviceName), myTelemorService.getExpireBonusBuyPackage(serviceName));
                    // new message oa
                    String message = myTelemorService.getPackageDesc("MESS");
                    message = message.replace("_PACKAGE_NAME_", serviceName) + myTelemorService.getPackageDesc(serviceName);
                    sendOA(msisdn, message);
                    response.put("code", 200);
                } else {
                    response.put("code", code);
                }
                response.put("desc", description);
                response.put("message", description);
            }
            long proc = System.currentTimeMillis() - start;
            log.info("regDataV2|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("regDataV2|msisdn|" + msisdn + "|" + response + "|Exception|" + e.getMessage(), e);
            response = new JSONObject(ReengCode.ERROR_INTERNAL.getOtpJsonObj());
            response.put("desc", "server error");
            response.put("message", "server error");
        }

        return response;
    }

    private String getBonusBuyPackage(String pkn) {
        Map<String, String> map = new HashMap<>();
        map.put("DF", "200MB");
        map.put("FB2", " and get bonus 15% free to Promotion account");
        map.put("D1", "200MB");
        map.put("4G1", "500MB");
        map.put("DJ", " and get bonus 3$ free to Promotion account");
        map.put("PJ", " and get bonus 3$ free to Promotion account");
        map.put("DU", "$0.90");
        map.put("DU4G7", "");
        map.put("GO", "$11.25");
        map.put("DI", "$22.5");
        map.put("KING", "$35");
        map.put("F10", "0,1$");
        map.put("F20", "0,2$");
        map.put("VJ", "1$");
        map.put("DY", " and get bonus 15% free to Promotion account");
        map.put("DIAMOND", "");
        map.put("GOLD", "");
        map.put("DU7", "$4.50");
        map.put("Kakoak25", "900MB");
        map.put("Kakoak50", "2GB");
        return map.get(pkn);
    }

    private String getExpireBonusBuyPackage(String pkn) {
        Map<String, String> map = new HashMap<>();
        map.put("DF", "24 hours");
        map.put("FB2", "15 days");
        map.put("D1", "24 hours");
        map.put("4G1", "24 hours");
        map.put("DJ", "7 days");
        map.put("DY", "7 days");
        map.put("PJ", "7 days");
        map.put("DU", "24 hours");
        map.put("DU4G7", "7 days");
        map.put("GO", "10 days");
        map.put("DI", "30 days");
        map.put("KING", "30 days");
        map.put("F10", "10 mu");
        map.put("F20", "0,2$");
        map.put("VJ", "1$");
        map.put("DIAMOND", "30 days");
        map.put("GOLD", "30 days");
        map.put("DU7", "7 days");
        map.put("Kakoak25", "7 days");
        map.put("Kakoak50", "7 days");
        return map.get(pkn);
    }

    public void sendOA(String sender, String kakoakMsg) {
        // check oa setup
        sender = fixTimorMsisdn(sender);
        OASetupEntity oaSetupEntity = oaSetupDao.getOaSetup(sender, "support_telemor");
        if (oaSetupEntity.getStatus().equals("1")) {
            Message oaMessage = makeOAWithoutDeepLink(sender, kakoakMsg);
            rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), oaMessage);
//            log.info("sendOA|" + sender + "|oaMessage|" + oaMessage.toString() + "|kakoakMsg|" + kakoakMsg);
        } else {
            log.warn("sendOA|Msisdn|" + sender + "|Turn off oa");
        }
    }

    private static String fixTimorMsisdn(String sender) {
        if (sender.startsWith("+670")) {
            return sender;
        } else if (sender.startsWith("670")) {
            sender = "+" + sender;
            return sender;
        } else {
            sender = "+670" + sender;
            return sender;
        }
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
        log.info("sendOA|Msisdn|" + to + "|Message|" + oa_template);
        return new Message(oa_template.getBytes(), new MessageProperties());
    }

    public int regVasDefault(String msisdn) {
        JSONObject response = new JSONObject();
        int result = 404;
        long start = System.currentTimeMillis();
        String soapReq = "";
        instanceHttpTransport();
        String soapResponse = "";
//        msisdn = getMsisdnLumitelV2(msisdn);
        try {
            String url = timorCfg.getCancel_data_url();
            PostMethod post = new PostMethod(url);
            soapReq = timorCfg.getRegister_data_template_v1();
            String msisdn_ = msisdn.replace("+", "");
            // so thue bao
            soapReq = soapReq.replace("#MSISDN", msisdn_);
            // ten goi cuoc
            log.info("regVasDefault|URL|" + url + "|Template|" + soapReq);
            RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
            post.setRequestEntity(entity);
            post.setRequestHeader("SOAPAction", "");
            log.info("regVasDefault|soapRequest|" + soapReq);
            httpTransport.executeMethod(post);

            BufferedReader reader = new BufferedReader(new InputStreamReader(post.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                soapResponse += tmp;
                log.info("regVasDefault|soapResponse|" + soapResponse);
            }
            JSONObject jsonObject = new JSONObject(XML.toJSONObject(soapResponse).toString());
            response = jsonObject
                    .getJSONObject("S:Envelope")
                    .getJSONObject("S:Body")
                    .getJSONObject("ns2:registerDataResponse")
                    .getJSONObject("return");
            if (response.has("errCode")) {
                int code = response.getInt("errCode");
                if (code == 0) {
                    String message = myTelemorService.getPackageDesc("MESS_DEFAULT");
                    sendOA(msisdn, message);
                    response.put("code", 200);
                } else {
                    response.put("code", code);
                }
                result = code;
            }
            long proc = System.currentTimeMillis() - start;
            log.info("regVasDefault|msisdn|" + msisdn + "|" + response + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("regVasDefault|msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }

        return result;
    }
}
