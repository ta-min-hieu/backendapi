package com.ringme.superapp.api.controller;

import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.UserInfoCollection;
import com.ringme.superapp.api.dao.mongo.entity.UsersAvatar;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.apache.http.util.TextUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;

@RestController
@RequestMapping("/thumbnail")
@Log4j2
public class ThumbnailController {
    @Autowired
    private UserInfoCollection userInfoCollection;
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private RestTemplate restTemplate;

    @GetMapping("/test")
    @ResponseBody
    public ResponseEntity<?> test() {
        return ResponseEntity.ok("Test");
    }

    @GetMapping("/download")
    @ResponseBody
    public ResponseEntity<Resource> getThumbnail(@RequestParam(value = "v") String v,
                                                 @RequestParam(value = "ac") String ac,
                                                 @RequestParam(value = "t") String t,
                                                 @RequestParam(value = "u") String u, HttpServletResponse httpServletResponse) throws IOException {
        JsonObject jsonObject = new JsonObject();
        String result = "";
//        try {
            log.info("getThumbnail|V|" + v + "|Ac|" + ac + "|T|" + t + "|U|" + u + "|START");
            long start = System.currentTimeMillis();
//            String msisdn_own = DecoderUrl(ac);
//            if (!msisdn_own.equals(v)) {
//                long proc = System.currentTimeMillis() - start;
//                log.info("getAvatar|ClientEncode|" + v + "|ServerEncode|" + msisdn_own + "|Error Encode" + "|ExecuteTime|" + proc);
//                return ResponseEntity.status(500).build();
//            }
//            String msisdn_get = DecoderUrl(u);
            UsersAvatar avatar = userInfoCollection.getLastAvatarByUname(ac);
            String avatar_url = "";
            if (avatar != null) {
//                log.info("{} avatar {}", ac, avatar);
                avatar_url = appConfig.getCdnDomainUrl() + avatar.getPath();
            } else {
                log.info("{} not found avatar", ac);
                return ResponseEntity.notFound().build();
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "success");
            jsonObject.addProperty("data", avatar_url);
            result = avatar_url + "?lt=" + avatar.getLavatar();
            log.info("Avatar: {} ==> {}", ac, avatar_url);

            httpServletResponse.sendRedirect(result);

//            ResponseEntity<byte[]> response = restTemplate.exchange(
//                    avatar_url,
//                    HttpMethod.GET,
//                    null,
//                    byte[].class
//            );
//            byte[] imageBytes = response.getBody();
//
//            if (imageBytes != null && imageBytes.length > 0) {
//                // Tạo resource từ byte array
//                ByteArrayResource resource = new ByteArrayResource(imageBytes);
//
//                // Tạo headers
//                HttpHeaders headers = new HttpHeaders();
//                headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + ReengUtils.encryptMD5(ac) + "\"");
//                headers.setContentType(response.getHeaders().getContentType());
//
//                long proc = System.currentTimeMillis() - start;
//                //log.info("getThumbnail|Msisdn|" + u + "|Owner|" + msisdn_own + "|" + avatar_url + "|ExecuteTime|" + proc);
//
//                // Trả về ResponseEntity với headers
//                return ResponseEntity.ok()
//                        .headers(headers) // Đảm bảo headers được đặt đúng
//                        .body(resource);
//            } else {
//                return ResponseEntity.notFound().build();
//            }
//        } catch (Exception e) {
//            log.error("getThumbnail|Msisdn|" + u + "|Own|" + v + "|Exception|" + e.getMessage(), e);
//            jsonObject.addProperty("code", 400);
//            jsonObject.addProperty("desc", "fail");
//            jsonObject.addProperty("data", "avatar_url");
//        }
        return ResponseEntity.status(500).build();
    }

//    public static String DecoderUrl(String content) {
//        if (TextUtils.isEmpty(content)) return content;
//        try {
//            String url_decode = content;
//            if (content.startsWith("%2B")) {
//                url_decode = URLDecoder.decode(content, "UTF-8");
//            }
//            String md5String = "vt13579" + url_decode;
//            String md5 = ReengUtils.encryptMD5(md5String);
//            return md5;
//        } catch (UnsupportedEncodingException e) {
//            log.error("EncoderUrl|Content|" + content + "|Exception|" + e.getMessage(), e);
//        }
//        return content;
//    }
}
