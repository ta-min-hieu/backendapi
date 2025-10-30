package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.dao.mysql.LoginDao;
import com.ringme.superapp.api.dao.mysql.entity.Users_Login;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
@Log4j2
public class LoginService {
    @Autowired
    private LoginDao loginDao;

    public void registerPassword(String username, String password) {
        try {
            loginDao.savePassword(username, password);
        } catch (Exception e) {
            log.error("registerPassword|Username|" + username + "|Password|" + password + "|Exception|" + e.getMessage(), e);
        }
    }

    public boolean isPhoneNumberExist(String username) {
        try {
            return loginDao.isPhoneNumberExist(username);
        } catch (Exception e) {
            log.error("isPhoneNumberExist|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public Users_Login getUser(String username) {
        try {
            return loginDao.getUser(username);
        } catch (Exception e) {
            log.error("getUser|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int is_Signin(Users_Login usersLogin, String token, Date date) {
        long timestamp = date.getTime();
        try {
            return loginDao.is_Sigin(usersLogin, token, timestamp);
        } catch (Exception e) {
            log.error("is_Signin|Username|" + usersLogin.getUsername() + "|Token|" + token + "|Token Expire|" + timestamp + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int updatePassword(Users_Login usersLogin, String newPassword) {
        try {
            return loginDao.updatePassword(usersLogin, newPassword);
        } catch (Exception e) {
            log.error("is_Signin|Username|" + usersLogin.getUsername() + "|New password|" + newPassword + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int is_Signin(Users_Login usersLogin, String code) {
        try {
            return loginDao.is_Sigin(usersLogin, code);
        } catch (Exception e) {
            log.error("is_Signin|Username|" + usersLogin.getUsername() + "|Code|" + code + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public Users_Login getUserOTP(String username) {
        try {
            return loginDao.getUserOTP(username);
        } catch (Exception e) {
            log.error("getUser|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public Users_Login getBiometryUser(String username, String deviceId) {
        try {
            Users_Login usersLogin = loginDao.getBiometryUser(username, deviceId);
            return usersLogin;
        } catch (Exception e) {
            log.error("getBiometryUser|Username|" + username + "|Device_id|" + deviceId + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public Users_Login getBiometryRegister(String username, String device_id) {
        try {
            Users_Login usersLogin = loginDao.getBiometryRegister(username, device_id);
            return usersLogin;
        } catch (Exception e) {
            log.error("getBiometryRegister|Username|" + username + "|Device_id|" + device_id + "Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int saveBiometryUser(Users_Login usersLogin) {
        try {
            return loginDao.saveBiometryUser(usersLogin);
        } catch (Exception e) {
            log.error("saveBiometryUser|" + new Gson().toJson(usersLogin) + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }
}
