package com.ringme.superapp.api.service;

import com.ringme.superapp.api.common.Helper;
import com.ringme.superapp.api.enums.OTPKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class OtpService {
    @Autowired
    @Qualifier("redisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    public int countNumberOfOtp(OTPKey otpKey) {
        int quantity = 0;

        Object value = redisTemplate.opsForValue().get(getCountOTPRedisKey(otpKey));
        if(value != null)
            quantity = Integer.parseInt(value.toString());

        redisTemplate.opsForValue().set(getCountOTPRedisKey(otpKey), ++quantity, 1, TimeUnit.MINUTES);

        return quantity;
    }

    public int countNumberOfOtp(OTPKey otpKey, String msisdn) {
        int quantity = 0;

        Object value = redisTemplate.opsForValue().get(getCountOTPRedisKey(otpKey, msisdn));
        if(value != null)
            quantity = Integer.parseInt(value.toString());

        redisTemplate.opsForValue().set(getCountOTPRedisKey(otpKey, msisdn), ++quantity, 1, TimeUnit.MINUTES);

        return quantity;
    }

    private String getCountOTPRedisKey(OTPKey otpKey) {
        return "count:" + getOTPRedisKey(otpKey);
    }

    private String getCountOTPRedisKey(OTPKey otpKey, String msisdn) {
        return "count:" + getOTPRedisKey(otpKey, msisdn);
    }

    private String getOTPRedisKey(OTPKey otpKey) {
        return otpKey.getType() + ":" + Helper.getCurrentUsername();
    }

    private String getOTPRedisKey(OTPKey otpKey, String msisdn) {
        return otpKey.getType() + ":" + msisdn;
    }
}
