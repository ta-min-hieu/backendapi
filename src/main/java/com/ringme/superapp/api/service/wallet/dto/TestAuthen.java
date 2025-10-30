package com.ringme.superapp.api.service.wallet.dto;

import com.google.gson.Gson;
import com.ringme.superapp.api.dto.AuthenResult;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import com.ringme.superapp.api.utils.ReengUtils;
import org.springframework.util.StringUtils;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class TestAuthen {
    static final String TOKEN = "abc";
    static final String MSISDN = "67075666668";
    static final String MSISDN_PLUS = "+67075666668";
    static final String SEC_SHA_KEY = "0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgF3g82nB1ImzAwSN7JXeOC7wChDA4Nbzun";
    static final long timestamp = new Date().getTime();
    static final String PARAM_GET_HISTORY = "42021-12-01 00:422021-12-31 13:211";
    static final String PARAM_GET_HISTORY_2 = "12021-10-20 10:502021-10-23 10:501-1021000";
    static final String PARAM_GET_ACCOUNT_INFO = "4";//6707682520114
    static final String PARAM_SEND_OTP = "4";
    static final String PARAM_TOP_UP = "4100123456782893";
    static final String PARAM_PAYMENT = "6707682520114test1123456155730"; // amount = 1
    static final String STR_PUBLIC_KEY = "MIGeMA0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgF3g82nB1ImzAwSN7JXeOC7wChDA4Nbzun/2B60sB04LCxBt88yRQTK734ugqAJ9cnYYNjwYfzcoTmubiMygsdtoNf1HTmezAL+ppsJxZ/TlfomXz6zUS2HxNUdNcgX0NdHpq5OR9713p6tiq5Z4TdYjja9P7FEG8p4xf8snDEjhAgMBAAE=";
    static PrivateKey privateKey = null;
    static PublicKey publicKey = null;
    public static void main(String[] args) throws Exception {
//        System.out.println("==============================================");
//        System.out.println(getObj("FvYmN4aL4lusCYS0P82ZgevS2lpmSDpMbVamlg9bs%2FYuLx4xFczQ0RSUN2s5E3SfxbiwUCu3%2Fy1yXsc59OyFtS6MjrhVXi5DpbZHhNdj8cebwsviMqCLpNwNCayg5Zy9OJMlbMTChWGcOZVyFH%2BbJAHfB%2BESepcenw1ULOcYsw8%3D"));
//        String StrPrivateKey = RSAEncryptUtil.readFileAsString("C:\\Users\\Hieu\\IdeaProjects\\kakoak\\apibackendbiz\\src\\main\\resources\\private.txt");
//
//        PrivateKey getPrivateKey = RSAEncryptUtil.getPrivateKeyFromString(StrPrivateKey);
//        RSAPrivateCrtKey privk = (RSAPrivateCrtKey) getPrivateKey;
//
//        RSAPublicKeySpec publicKeySpec = new java.security.spec.RSAPublicKeySpec(privk.getModulus(), privk.getPublicExponent());
//
//        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
//        PublicKey myPublicKey = keyFactory.generatePublic(publicKeySpec);
//
//        System.out.println(RSAEncryptUtil.getKeyAsString(myPublicKey));
//        publicKey = RSAEncryptUtil.getPublicKeyFromString(STR_PUBLIC_KEY);
//        Map<String , String> map = generate();
//        System.out.println("Timestamp = " + timestamp);
//        //System.out.println("SecObj"+getObj("UDQEQ7QovFb7U9nvKlJtCdCkT+iNxkZWfPkM7cbV25p9SJ6Dow28thoS2RhhxBVvMvHPurymZkL/OI4yiIGwLm6+6Ys0BfNSLHhYJ+Y+HMNGa4PE+55kgr1sUG7l5W3OxIVGohSiQgxigOq5n4kEYHUMOgoYoNLZu7Yus5zp/Kc="));
//        String secApi = map.get("secApi");
//        String security = map.get("security");
//        System.out.println(checkAuthenV2("getCurrentWallet", secApi, timestamp, security, MSISDN));
    }

    public static Map<String , String> generate() throws Exception {

        StringBuilder sb = new StringBuilder(MSISDN);
        sb.append(PARAM_GET_HISTORY).append(TOKEN).append(timestamp);
        String md5String = ReengUtils.encryptMD5(sb.toString());

        JSecurityObj secObj = new JSecurityObj();
        secObj.setToken(TOKEN);
        secObj.setMd5(md5String);
        secObj.setMd5Str(md5String);
//        System.out.println("SB = " +sb);
//        System.out.println("MD5 = " + secObj.getMd5());
//        System.out.println("MD5Str = " + secObj.getMd5Str());

        //secApi
        //a[0] = token key
        String a0 = "TOKEN_KEY";
        //a[1] = sha
        String sha = ReengUtils.encryptSHA256(MSISDN_PLUS + TOKEN + a0 + SEC_SHA_KEY);
        String a1 = sha;
//        System.out.println("A1 =======" + a1);
        String secApi = a0+"."+a1;
        // compare sha with a[1]


        // security
       /* KeyPair keyPair = RSAEncryptUtil.generateKey();
        publicKey = keyPair.getPublic();
        privateKey = keyPair.getPrivate();*/
//        System.out.println("Public key = " + publicKey);
//        System.out.println("Private key = " + privateKey);

        Gson gson = new Gson();
        String json = gson.toJson(secObj);
        // System.out.println("JSON = " + json );
        String security = RSAEncryptUtil.encrypt(json , publicKey);

        int t = 3;
        while(t-->0){
            System.out.println("==============================");
        }
        Map<String , String> map = new HashMap<>();
        map.put("security" , security);
        System.out.println(security);
        map.put("secApi" , secApi);
        System.out.println(secApi);
        t=3;
        while(t-->0){
            System.out.println("==============================");
        }
        return map;

    }


    public static AuthenResult checkAuthenV2(String logKey, String secApi, long timestamp, String security, String msisdn,
                                      Object... args) throws com.ringme.superapp.api.exception.ReengNotAuthorizedException {

        System.out.println("ARGS = " + Arrays.toString(args));
        String sToken = null;
        AuthenResult ret = new AuthenResult();
        String msisdn_plus = msisdn;
        if (msisdn.startsWith("670")) {
            msisdn_plus = "+" + msisdn;
        }
        // valid RSA
        JSecurityObj secObj = getObj(security);
        if (secObj == null) {
            System.out.println(logKey + "|" + msisdn + "|not decry with security: " + security);
            ret.setResult(AuthenResult.Authen.ERROR);
            throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("not decry with security");
        }
        ret.setClientMd5(secObj.getMd5());
        ret.setClientToken(secObj.getToken());

        //
        if (StringUtils.isEmpty(secApi)) {
            System.out.println("Authen v1 not exist");
        } else {
            sToken = secObj.getToken();
            // authen V2
            // valid SHA
            String[] a = secApi.split("\\.");

            String sha = ReengUtils.encryptSHA256(msisdn_plus + sToken + a[0] + SEC_SHA_KEY);
            if (!sha.equals(a[1])) {
                // dont trust secApi
                String tmp = sToken + "|" + a[0] + "|" + SEC_SHA_KEY;
                System.out.println(logKey + "|SHA don't match|" + msisdn_plus + "|" + tmp + "|S_SHA:" + sha + "|C_SHA:" + secApi);
                ret.setResult(AuthenResult.Authen.FAILURE);
                throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("sha don't match");
            }

        }
        ret.setServerToken(sToken);

        // /////

        StringBuilder sb = new StringBuilder(msisdn);

        String clientMD5 = null;

        if (secObj.getMd5() != null) {
            // authen V2
            for (Object o : args) {
                sb.append(String.valueOf(o));
                System.out.println("Param = " + o);
            }
            sb.append(sToken).append(timestamp);
            clientMD5 = secObj.getMd5();
        } else {
            System.out.println("Authen v1 not exist");
        }

        String md5String = ReengUtils.encryptMD5(sb.toString());
        ret.setServerMd5(md5String);
        //
        if (md5String.equalsIgnoreCase(clientMD5) && secObj.getToken().equals(sToken)) {
            ret.setResult(AuthenResult.Authen.SUCCESS);
            return ret;
        } else {
            String l_ = logKey + "|Authentication|msisdn=" + msisdn + "|FAILED\nSERVER|S_MD5:" + md5String + "|S_Token:"
                    + sToken + "|S_INPUT_MD5:" + sb.toString();
            l_ += "\nCLIENT|C_MD5:" + clientMD5 + "|C_Token:" + secObj.getToken() + "|C_INPUT_MD5:" + secObj.getMd5();
            System.out.println(l_);
            ret.setResult(AuthenResult.Authen.FAILURE);
            throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("md5 don't match");
        }
    }


    public static JSecurityObj getObj(String encryptedData) {
        try {
            String json_Value = decrypt(encryptedData);
            if (org.apache.commons.lang.StringUtils.isNotEmpty(json_Value)) {
                Gson gson = new Gson();
                JSecurityObj secObj = gson.fromJson(json_Value, JSecurityObj.class);
                return secObj;
            }
        } catch (Exception e) {
            System.out.println("[Exception ]"+ e);
        }
        return null;
    }


    private static String decrypt(String encryptedData) {
        try {
            return RSAEncryptUtil.decrypt(encryptedData.replaceAll(" ", ""), privateKey);
        } catch (Exception ex) {
            System.out.println("Decode data: [" + encryptedData + "] has error:" + ex);
            return "";
        }
    }
}
