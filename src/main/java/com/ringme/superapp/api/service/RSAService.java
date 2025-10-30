package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.dto.JsonSms;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import com.ringme.superapp.api.utils.ReengCode;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.security.PrivateKey;
import java.security.PublicKey;

@Service
@Log4j2
public class RSAService {

    private static final Logger logger = LogManager.getLogger(RSAService.class);
    @Autowired
    private AppConfig config;
    private PrivateKey privateKey;
    static final String STR_PUBLIC_KEY = "MIGeMA0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgF3g82nB1ImzAwSN7JXeOC7wChDA4Nbzun/2B60sB04LCxBt88yRQTK734ugqAJ9cnYYNjwYfzcoTmubiMygsdtoNf1HTmezAL+ppsJxZ/TlfomXz6zUS2HxNUdNcgX0NdHpq5OR9713p6tiq5Z4TdYjja9P7FEG8p4xf8snDEjhAgMBAAE=";

    public PrivateKey getPrivateKey() {
        return privateKey;
    }

    public void setPrivateKey(PrivateKey privateKey) {
        this.privateKey = privateKey;
    }

    @PostConstruct
    public void init() {
        try {
            String privateString = config.getSmsPrivateKeyPath();
            log.info("privateString|" + privateString);
            String key = RSAEncryptUtil.readFileAsString(privateString);
            log.info("init|Key|" + key);
            key = key.replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("\n", "");
            log.info("init|Key1|" + key);
            // Remove the first and last lines
            key = key.replace("-----END PRIVATE KEY-----", "");
            log.info("init|Key2|" + key);
            privateKey = RSAEncryptUtil.getPrivateKeyFromString(key);
            log.info("init|Private Key|" + privateKey);
        } catch (Exception e) {
            log.error("init|Exception|" + e.getMessage(), e);
        }

    }

    public JsonSms validate(String dataEncrypt, String msisdn, String md5Key) throws ReengNotAuthorizedException {
        Gson gson = new Gson();
        if (StringUtils.isEmpty(dataEncrypt)) {
            // return error
            logger.error("Empty|DataEncrypt: " + dataEncrypt + ", msisdn: " + msisdn + ", md5key: " + md5Key);
            throw new ReengNotAuthorizedException("du lieu bao mat khong hop le");
        }
        String dataDecrypt;
        JsonSms jsonSms = null;
        try {
            dataDecrypt = RSAEncryptUtil.decrypt(dataEncrypt, getPrivateKey());
            jsonSms = gson.fromJson(dataDecrypt, JsonSms.class);
        } catch (Exception e) {
            logger.error("Exception|msisdn: " + msisdn + "|dataEncrypt: " + dataEncrypt + "|md5key: " + md5Key);
            throw new ReengNotAuthorizedException(e.getMessage());
        }

        String clientMd5 = jsonSms.getMd5Str();

        String keyMd5 = String.format(md5Key, jsonSms.getToken());

        String serverMd5 = ReengUtils.encryptMD5(keyMd5);

        if (!clientMd5.equals(serverMd5)) {
            logger.error("[RSAService] clientMd5 : " + clientMd5 + ", msisdn: " + msisdn);
            throw new ReengNotAuthorizedException("checksum fail");
        }
        return jsonSms;
    }

    public boolean validate2(String msisdn, String token, String md5String, String encryptedData) {
        String json_Value = decrypt(encryptedData);
        try {
            if (json_Value != null && json_Value.length() > 0) {

                Gson gson = new Gson();
                JSecurityObj secObj = gson.fromJson(json_Value, JSecurityObj.class);

                if (secObj.getMd5().equals(md5String) && secObj.getToken().equals(token)) {
                    return true;
                }
                logger.info("Md5 client: " + secObj.getMd5() + "|MD5 server: " + md5String);
                logger.info("token client: " + secObj.getToken() + "|token server: " + token);
                return false;
            }
        } catch (Exception ex) {
            logger.error("validate2 error: msisdn: " + msisdn + ",\n token: " + token + ",\n md5String = " + md5String
                    + ",\n encryptedData: " + encryptedData, ex);
        }
        return false;
    }

    public boolean validate2(String msisdn, String token, String md5String, JSecurityObj secObj) {
        try {
            if (secObj.getMd5().equals(md5String) && secObj.getToken().equals(token)) {
                return true;
            }
            logger.info("Md5 client: " + secObj.getMd5() + "|MD5 server: " + md5String);
            logger.info("token client: " + secObj.getToken() + "|token server: " + token);
            return false;
        } catch (Exception ex) {
            logger.error("validate2 error: msisdn: " + msisdn + ",\n token: " + token + ",\n md5String = " + md5String,
                    ex);
        }
        return false;
    }

    public JSecurityObj getObj(String encryptedData) {
        try {
            String json_Value = decrypt(encryptedData);
            //logger.info("getObj|Json Value|" + json_Value);
            if (StringUtils.isNotEmpty(json_Value)) {
                Gson gson = new Gson();
                JSecurityObj secObj = gson.fromJson(json_Value, JSecurityObj.class);
                return secObj;
            }
        } catch (Exception e) {
            logger.info("getObj|Security|" + encryptedData + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    private String decrypt(String encryptedData) {
        try {
            //logger.info("Private Key|" + getPrivateKey());
            String result = RSAEncryptUtil.decrypt(encryptedData.replaceAll(" ", ""), getPrivateKey());
            //logger.info("decrypt|Data|" + result);
            return result;
        } catch (Exception ex) {
            logger.error("Decode data: [" + encryptedData + "] has error:" + ex.getMessage(), ex);
            return "";
        }
    }

    public String enCrypt(String encryptedData) {
        try {
            PublicKey publicKey = RSAEncryptUtil.getPublicKeyFromString(STR_PUBLIC_KEY);
            String result = RSAEncryptUtil.encrypt(encryptedData, publicKey);
            return result;
        } catch (Exception ex) {
            logger.error("Encode data: [" + encryptedData + "] has error:" + ex);
            return "";
        }
    }

    public static void main(String[] args) {
        String key = "-----BEGIN PRIVATE KEY-----\n" +
                "MIICdQIBADANBgkqhkiG9w0BAQEFAASCAl8wggJbAgEAAoGAXeDzacHUibMDBI3s\n" +
                "ld44LvAKEMDg1vO6f/YHrSwHTgsLEG3zzJFBMrvfi6CoAn1ydhg2PBh/NyhOa5uI\n" +
                "zKCx22g1/UdOZ7MAv6mmwnFn9OV+iZfPrNRLYfE1R01yBfQ10emrk5H3vXenq2Kr\n" +
                "lnhN1iONr0/sUQbynjF/yycMSOECAwEAAQKBgA1IHigAPEmfAfZK/gXWAqzhWQs1\n" +
                "vpmqseAYts1RRVdNSKtyYuO2STscSWw/toVjqiX7FvE5pgXvteiTgK8yrPbpxu4P\n" +
                "JRSZrqq1/CUQMZh0fiPy+0hOXOeCBD7vRfEbVT5Zrmxpn5aqrZ9Dps0qTxp/yw2y\n" +
                "sdPCY3JLstNaHTqBAkEAogAC7qeeFesYU9KHyHi0LDyVfYUpFjnv6XsJOspZQxSZ\n" +
                "tWvOD+BINy2kIRaHUFHemq6akbBMsZ6GVEGsN1n51QJBAJRZ/GMqxTrsctu2xJcU\n" +
                "kEsTxwMesIkiSoW/E1iKEO+vMu7CzleSeu6h9DmvGbpPU6wPFM4mol32+S99UZoz\n" +
                "LN0CQEhT0PtUgtQuXnIuMMlkeqy1b9jWtv1haKfJctl4tlmovOeu9hVIgXWBPyI2\n" +
                "uLs3kjdldUVOfS9gI4FCwO0FkvECQQCHP+b27hZ0Wv94So++gZPvrq9Aq+kcjTPN\n" +
                "7d8QWIeKTXss7FO8ySHkj6ieMoJNNmc9NV6td9GNw015O1J7N+7NAkBTKPT64+VS\n" +
                "59QltNpmgILRmOn7gBQb4lzBNwADv2bZZwqGTBTuqawpnH25n2beHcb+6YGi/6Up\n" +
                "zsrAH2WpMjei\n" +
                "-----END PRIVATE KEY-----";
        System.out.println("init|Key|" + key);
        key = key.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("\n", "");
        System.out.println("init|Key1|" + key);
        // Remove the first and last lines
        key = key.replace("-----END PRIVATE KEY-----", "");
        System.out.println("init|Key2|" + key);
    }
}
