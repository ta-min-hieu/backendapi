package com.ringme.superapp.api.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.solr.entity.Game_Html5;
import com.ringme.superapp.api.service.GameHtmlService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/game")
@RestController
@Log4j2
public class GameSearchController {
    @Autowired
    private AppConfig appConfig;
    @Autowired
    private GameHtmlService gameHtmlService;

    @RequestMapping(value = "/search", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> seachGame(
            @RequestParam("msisdn") String msisdn,
            @RequestParam(value = "key") String key,
            @RequestParam(value = "page") int page,
            @RequestParam(value = "size") int size) {
        long start = System.currentTimeMillis();
        JsonObject jsonObject = new JsonObject();
        log.info("seachGame|Msisdn|" + msisdn + "|Key|" + key + "|Page|" + page + "|Size|" + size + "|START");
        try {

            List<Game_Html5> list = gameHtmlService.searchGame(key, page, size);
            if (list.isEmpty()) {
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "Success");
                jsonObject.add("data", new JsonArray());
                long proc = System.currentTimeMillis() - start;
                log.info("seachGame|Msisdn|" + msisdn + "|Key|" + key + "|Page|" + page + "|Size|" + size + "|DATA|Empty|ExecuteTime|" + proc);
            } else {
                for (Game_Html5 g : list) {
                    g.setLink(appConfig.getDomain_game_html5() + g.getLink());
                    g.setIcon(appConfig.getDomain_game_html5_media() + g.getIcon());
                    g.setFont(appConfig.getDomain_game_html5_media() + g.getFont());
                }
                JsonElement element = new Gson().toJsonTree(list, new TypeToken<List<Game_Html5>>() {
                }.getType());
                jsonObject.addProperty("code", 200);
                jsonObject.addProperty("message", "Success");
                jsonObject.add("data", element);
                long proc = System.currentTimeMillis() - start;
                log.info("seachGame|Msisdn|" + msisdn + "|Key|" + key + "|Page|" + page + "|Size|" + size + "|DATA|" + list.size() + "|ExecuteTime|" + proc);
            }
        } catch (Exception e) {
            log.error("SearchGame|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 404);
            jsonObject.addProperty("message", "Fail");
        }
        return ResponseEntity.ok(jsonObject);
    }
}
