package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dao.mysql.entity.payment.MpsKey;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.payment.MpsPackageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class MpsPackageServiceImpl implements MpsPackageService {
    @Autowired
    MpsPackageDao mpsPackageDao;

    @Autowired
    @Qualifier("redisTemplate")
    RedisTemplate<String, Object> redisTemplate;

    @Override
    public MpsPackage getMiniAppPackageByCode(String packageCode, int partnerId) {
        return mpsPackageDao.getMPSPackageByCode(packageCode, partnerId);
    }

    @Override
    public void deleteCacheMiniAppPackageByCode(String packageCode, int partnerId) {
        mpsPackageDao.deleteCacheMPSPackageByCode(packageCode, partnerId);
    }

    @Override
    public void deleteAllCacheMiniAppPackage() {
        String pattern = "rc24h::mpsPackage:pkgCode:*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }

        String patternSub = "rc24h::mpsPackage:sub:*";
        Set<String> keySubs = redisTemplate.keys(patternSub);
        if (keySubs != null && !keySubs.isEmpty()) {
            redisTemplate.delete(keySubs);
        }
    }

    @Override
    public MpsKey getMpsKeyBySub(String sub) {
        return mpsPackageDao.getMpsKeyBySub(sub);
    }

    @Override
    public void deleteCacheMpsKeyBySub(String sub) {
        mpsPackageDao.deleteCacheMpsKeyBySub(sub);
    }

    @Override
    public void deleteAllCacheMpsKey() {
        String pattern = "rc24h::mpsKey:sub:*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty())
            redisTemplate.delete(keys);
    }

    @Override
    public MpsPackage getMiniAppPackageBySub(String sub, String command) {
        return mpsPackageDao.getMPSPackageBySub(sub, command);
    }


    @Override
    public void deleteCacheMpsPackageBySub(String sub, String command) {
        mpsPackageDao.deleteCacheMPSPackageBySub(sub, command);
    }

    @Override
    public String actionHandler(String action) {
        if (action == null || action.isEmpty() || action.equalsIgnoreCase("charge"))
            return "CHARGE";

        return "CANCEL";
    }

    @Override
    public MpsPackage getMiniAppPackageByCode(String packageCode, String language) {
        return mpsPackageDao.getPackageByCode(packageCode, language);
    }
}
