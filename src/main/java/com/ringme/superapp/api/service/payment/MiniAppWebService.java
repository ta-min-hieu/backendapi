package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dto.ResponseDto;

public interface MiniAppWebService {
    ResponseDto login(String username, String password);

    ResponseDto forgotPassword(String username, String password, String otp);

    ResponseDto store(User user, String avatarUpload, String otp);

    ResponseDto openMiniApp(String msisdn, Integer miniappId, Integer partnerId);
}
