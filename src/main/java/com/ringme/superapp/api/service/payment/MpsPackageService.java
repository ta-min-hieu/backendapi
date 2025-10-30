package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dao.mysql.entity.payment.MpsKey;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;

public interface MpsPackageService {
    MpsPackage getMiniAppPackageByCode(String packageCode, int partnerId);

    void deleteCacheMiniAppPackageByCode(String packageCode, int partnerId);

    void deleteAllCacheMiniAppPackage();

    MpsKey getMpsKeyBySub(String sub);

    void deleteCacheMpsKeyBySub(String sub);

    void deleteAllCacheMpsKey();

    String actionHandler(String action);

    MpsPackage getMiniAppPackageBySub(String sub, String command);

    void deleteCacheMpsPackageBySub(String sub, String command);

    MpsPackage getMiniAppPackageByCode(String packageCode, String language);
}
