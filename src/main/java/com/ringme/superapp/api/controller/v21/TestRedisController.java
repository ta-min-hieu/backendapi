//package com.ringme.superapp.api.controller.v21;
//
//import com.ringme.superapp.api.service.RedisService;
//import org.apache.commons.lang.StringUtils;
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Controller;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestMethod;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.ResponseBody;
//
//import java.util.concurrent.TimeUnit;
//
//@Controller
//@RequestMapping("/redis")
//public class TestRedisController {
//    @Autowired
//    private RedisService redisService;
//    private static final Logger logger = LogManager.getLogger(TestRedisController.class);
//
//    @RequestMapping(value = "/cluster1", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
//    @ResponseBody
//    public String testRedisCluster1(@RequestParam("msisdn") String msisdn) {
//        String result = "";
//        try {
//            String key = "RedisTest:" + msisdn;
//            String redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//            if (StringUtils.isEmpty(redisResult)) {
//                result = "This is test redis!";
//                redisService.getRedisUICluster().opsForHash().put(key, "data", result);
//                redisService.getRedisUICluster().expire(key, 5, TimeUnit.SECONDS);
//            } else {
//                result = redisResult;
//            }
//        } catch (Exception e) {
//
//        }
//        return result;
//    }
//
//    @RequestMapping(value = "/cluster2", method = RequestMethod.GET, produces = "application/json;charset=UTF-8")
//    @ResponseBody
//    public String testRedisCluster2(@RequestParam("msisdn") String msisdn) {
//        String result = "";
//        try {
//            String key = "RedisTest:" + msisdn;
//            String redisResult = (String) redisService.getRedisUICluster().opsForHash().get(key, "data");
//            if (StringUtils.isEmpty(redisResult)) {
//                result = "This is test redis!";
//                redisService.getRedisUICluster().opsForHash().put(key, "data", result);
//                redisService.getRedisUICluster().expire(key, 5, TimeUnit.SECONDS);
//            } else {
//                result = redisResult;
//            }
//        } catch (Exception e) {
//
//        }
//        return result;
//    }
//}
