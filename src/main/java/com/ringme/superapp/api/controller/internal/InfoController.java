package com.ringme.superapp.api.controller.internal;

import com.google.gson.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/i/v1/info")
@Validated
public class InfoController {
    private static Logger logger = LoggerFactory.getLogger(InfoController.class);


    @GetMapping(value = "/check")
    @ResponseBody
    public ResponseEntity<?> check(
    ) {
        logger.info("request get check");
        JsonObject obj = new JsonObject();
        return ResponseEntity.ok().body(obj.toString());
    }

}

