package com.ringme.superapp.api.controller.privateapi;

import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.service.RedisService;
import com.ringme.superapp.api.utils.ReengCode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;



@Controller
public class BlockUserController {
    private Logger logger = LogManager.getLogger(BlockUserController.class);

    @Autowired
    private UsersDao userDao;

    @Autowired
    public UserInfoCollection userInfoCollection;

    @Autowired
    public Configuration4Burundi timorCfg;

    @Autowired
    private RedisService redis;

    @RequestMapping(value = "privateapi/block", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
    @ResponseBody
    private ResponseEntity<?> blockUser(@RequestParam("username") String msisdn, @RequestParam("block") int isBlock) {

        logger.info("[PRIVATE_API]|Request|" + msisdn);
        if (userDao.setBlockUser(msisdn, isBlock)  > 0 ) {
            userInfoCollection.setBlockUser(msisdn, isBlock);
            redis.getRedisUICluster().delete("user:" + msisdn);
//            reengXMLRPC.kickUserBlocked(msisdn);

            logger.info("[PRIVATE_API]|block success|" + msisdn);
        } else {
            logger.info("[PRIVATE_API]|block not_found|" + msisdn);
            return ResponseEntity.ok(ReengCode.NOT_FOUND.getOtpJsonObj());
        }

        return ResponseEntity.ok(ReengCode.SUCCESSFUL.getOtpJsonObj());
    }
}
