package com.ringme.superapp.api.service;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.AuthenResult;
import com.ringme.superapp.api.dto.AuthenResult.Authen;
import com.ringme.superapp.api.dto.JSecurityObj;
import com.ringme.superapp.api.exception.ReengNotAuthorizedException;
import com.ringme.superapp.api.utils.ReengUtils;
import com.ringme.superapp.api.utils.SecurityUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;

@Service
public class AuthenticationService implements UserDetailsService {
    private static final Logger logger = LogManager.getLogger(AuthenticationService.class);
    @Autowired
    private RSAService rsaService;
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    private AppConfig config;

//    public User authenticate(String msisdn, String token) throws ReengNotAuthorizedException {
//        // check msisdn, token
//        if (!ReengUtils.isPhoneNumberNational(msisdn) || !ReengUtils.isNotEmpty(token)) {
//            throw new ReengNotAuthorizedException("msisdn khong hop le hoac token ronng");
//        }
//        msisdn = ReengUtils.formatTel2AccountId(msisdn);
//        // querydb
//
//        User user = userDao.getNotDeactiveUser(msisdn);
//
//        if (user == null) {
//            logger.warn("[AUTH]: user not found " + msisdn);
//            throw new ReengNotAuthorizedException("user not found");
//        }
//
//        if (!checkTokenValid(token, user)) {// check token invalid
//            logger.error("Authentication fail|msisdn=" + msisdn + "|S_token=" + user.getToken() + "|C_token=" + token);
//            throw new ReengNotAuthorizedException("token khong hop le");
//        }
//
//        return user;
//    }

//    private boolean checkTokenValid(String tokenRequest, User user) {
//
//        if (user.getToken() != null && tokenRequest.equalsIgnoreCase(user.getToken())) {
//            return true;
//        } else {
//            return false;
//        }
//    }

    public void authen(String msisdn, String token) throws ReengNotAuthorizedException {

        // check msisdn, token
//        if (!ReengUtils.isPhoneNumberNational(msisdn) || !ReengUtils.isNotEmpty(token)) {
//            throw new ReengNotAuthorizedException("msisdn khong hop le hoac token rong");
//        }
//        // normalize msisdn
//        msisdn = ReengUtils.formatTel2AccountId(msisdn);
//        // querydb
//        String userInfo = getUserToken(msisdn);
//
//        if (StringUtils.isEmpty(userInfo)) {
//            logger.error("[AUTH]: user not found " + msisdn);
//            throw new ReengNotAuthorizedException("user not found");
//        } else {
//            if (!checkTokenValid(token, userInfo)) {
//                logger.error("Authentication fail|msisdn=" + msisdn + "|S_token=" + userInfo + "|C_token=" + token);
//                throw new ReengNotAuthorizedException("xac thuc khong thanh cong");
//            }
//        }

    }

//    public String getUserToken(String username) {
//        User user = userInfoService.getUserInfo(username);
//        if (user != null) {
//            return user.getToken();
//        }
//        logger.error("NOT FOUND USER: {}", username);
//        return "user-not-found";
//    }

    public AuthenResult checkAuthorizationV2(String logKey, HttpServletRequest httpServletRequest, long timestamp, String security, String msisdn,
                                             Object... args) throws com.ringme.superapp.api.exception.ReengNotAuthorizedException {
        String sToken;
        AuthenResult ret = new AuthenResult();
        String msisdn_plus = msisdn;
        if (msisdn.startsWith("670") || msisdn.startsWith("257") || msisdn.startsWith("25")) {
            msisdn_plus = "+" + msisdn;
        }
        // valid RSA
        JSecurityObj secObj = rsaService.getObj(security);
        //logger.info("ringme -> secobj -> {} - {} - {}", secObj.getToken(), secObj.getMd5(), secObj.getMd5Str());
        if (secObj == null) {
            logger.warn(logKey + "|" + msisdn + "|not decry with security: " + security);
            ret.setResult(Authen.ERROR);
            throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("not decry with security");
        }
        ret.setClientMd5(secObj.getMd5());
        ret.setClientToken(secObj.getToken());

        //
//        if (StringUtils.isEmpty(secApi)) {
//            // authen V1
//            sToken = getUserToken(msisdn_plus);
//        } else {
//            sToken = secObj.getToken();
//            // authen V2
//            // valid SHA
//            String[] a = secApi.split("\\.");
//
//            String sha = ReengUtils.encryptSHA256(msisdn_plus + sToken + a[0] + config.getSecSHAKey());
//            if (!sha.equals(a[1])) {
//                // dont trust secApi
//                String tmp = sToken + "|" + a[0] + "|" + config.getSecSHAKey();
//                logger.warn(logKey + "|SHA don't match|" + msisdn_plus + "|" + tmp + "|S_SHA:" + sha + "|C_SHA:" + secApi);
//                ret.setResult(Authen.FAILURE);
//                throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("sha don't match");
//            }
//
//        }
        sToken = SecurityUtil.getTokenFromHttpRequest(httpServletRequest, config.getJwtSecretKey());
        ret.setServerToken(sToken);

        // /////

        StringBuilder sb = new StringBuilder(msisdn);
        //logger.info("ringme -> sb1 = {}", sb.toString());
        String clientMD5;

        if (secObj.getMd5() != null) {
            // authen V2
            for (Object o : args) {
                sb.append(String.valueOf(o));
                //logger.info("ringme -> sb2 = {}", sb.toString());
            }
            sb.append(sToken).append(timestamp);
            //logger.info("ringme -> sb3 = {}", sb.toString());
            clientMD5 = secObj.getMd5();
        } else {
            // authen V1
            sb.append(sToken);
            //logger.info("ringme -> sb2.1 = {}", sb.toString());
            for (Object o : args) {
                sb.append(String.valueOf(o));
                //logger.info("ringme -> sb3.1 = {}", sb.toString());
            }
            sb.append(timestamp);
            //logger.info("ringme -> sb4.1 = {}", sb.toString());
            clientMD5 = secObj.getMd5Str();
        }

        String md5String = ReengUtils.encryptMD5(sb.toString());
        ret.setServerMd5(md5String);
        //
        if (md5String.equalsIgnoreCase(clientMD5) && secObj.getToken().equals(sToken)) {
            ret.setResult(Authen.SUCCESS);
            return ret;
        } else {
            String l_ = logKey + "|Authentication|msisdn=" + msisdn + "|FAILED";
            l_ += "\n  SERVER|S_MD5:" + md5String + "|S_Token:" + sToken;
            l_ += "\n  CLIENT|C_MD5:" + clientMD5 + "|C_Token:" + secObj.getToken() + "|S_INPUT_MD5:" + sb.toString();
//            l_ += "\n  SecAPI: " + secApi;
            logger.warn(l_);
            ret.setResult(Authen.FAILURE);
            throw new com.ringme.superapp.api.exception.ReengNotAuthorizedException("md5 don't match");
        }
//		ret.setResult(Authen.SUCCESS);
//		return ret;
    }

    public JSecurityObj getObject(String security) {
        return rsaService.getObj(security);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User userInDB = userInfoService.getUserInfo(username);
        if(userInDB == null || StringUtils.isEmpty(userInDB.getToken())) {
            return null;
        }
        return new org.springframework.security.core.userdetails.User(userInDB.getUsername(), userInDB.getToken(), new ArrayList<>());
    }

    public String getUserNameFromPaymentHttpRequest(HttpServletRequest httpServletRequest, String partnerToken) {
        try {
            return SecurityUtil.getUserNameFromHttpRequest(httpServletRequest, partnerToken + config.getSecPaymentKey());
        } catch (Exception e) {
            logger.error("ERROR|{}", e.getMessage(), e);
        }
        return null;
    }

    public String getUserNameFromHttpRequest(HttpServletRequest httpServletRequest) {
        return ((UserDetails)SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getUsername();
        //return SecurityUtil.getUserNameFromHttpRequest(httpServletRequest, config.getJwtSecretKey());
    }

    public String getTokenFromHttpRequest(HttpServletRequest httpServletRequest) {
        return SecurityUtil.getTokenFromHttpRequest(httpServletRequest, config.getJwtSecretKey());
    }
}
