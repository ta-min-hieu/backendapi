package com.ringme.superapp.api.service.lumicare;

import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.dto.response.Response;
import com.ringme.superapp.api.dto.response.ResponseV2;

public interface LumicareService {
    ResponseV2 loginLumicareByLumitelAcc(String msisdn, long timestamp, String security);

    ResponseV2 loginMyLumitelByLumicareAcc(String msisdn, long timestamp, String security, String client_type, String os_version,
                                         String device_name, String revision, String app_version, String countryCode);

    UsersLumicare storeUserLumicareHandler(User user);

    String generateJwtToken(String msisdn, String token, String appName) throws Exception;

    UsersLumicare getUserInfoLumicare(String msisdn);

    void clearCacheUserLumicare(String msisdn);
}
