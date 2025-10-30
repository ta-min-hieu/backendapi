package com.ringme.superapp.api.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.dto.LoyaltyDto;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.LumitelLoyaltyService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.DecimalFormat;

@RestController
@RequestMapping("/loyalty")
@Log4j2
public class LumitelLoyaltyController {
    @Autowired
    private LumitelLoyaltyService loyaltyService;
    @Autowired
    private Configuration4Burundi appConfig;
    @Autowired
    AuthenticationService authService;

    @GetMapping("/get-customer-info")
    @ResponseBody
    public ResponseEntity<?> getCustomerInfo(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.getCustomerInfo(msisdn);
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/get/tier")
    @ResponseBody
    public ResponseEntity<?> getRanks(HttpServletRequest request) {
        JsonObject jsonObject = new JsonObject();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            long start = System.currentTimeMillis();
            String result = loyaltyService.getLoyaltyRanks();
            jsonObject = JsonParser.parseString(result).getAsJsonObject();
            if (jsonObject != null) {
                return ResponseEntity.ok(jsonObject);
            } else {
                jsonObject = new JsonObject();
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("desc", "server error");
                jsonObject.add("data", null);
            }
            long proc = System.currentTimeMillis() - start;
            log.info("getRanks|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("getRanks|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @PostMapping("/get/tier/v2")
    @ResponseBody
    public ResponseEntity<?> getRanksV2(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = new JsonObject();
        try {
            long start = System.currentTimeMillis();
            jsonObject = loyaltyService.getRanks();
            if (jsonObject != null) {
                return ResponseEntity.ok(jsonObject);
            } else {
                jsonObject = new JsonObject();
                jsonObject.addProperty("code", 400);
                jsonObject.addProperty("desc", "server error");
                jsonObject.add("data", null);
            }
            long proc = System.currentTimeMillis() - start;
            log.info("getRanks|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            log.error("getRanks|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
        }
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/get-customer-rank")
    @ResponseBody
    public ResponseEntity<?> getCustomerRank(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.getCustomerRank(msisdn);
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @GetMapping("/get-gifts")
    @ResponseBody
    public ResponseEntity<?> getGifts() {
        JsonObject jsonObject =
                JsonParser.parseString(loyaltyService.getLoyaltyGifts()).getAsJsonObject();
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @GetMapping("/getProductConfig")
    @ResponseBody
    public ResponseEntity<?> getProductConfig(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            JsonObject gifts =
                    JsonParser.parseString(loyaltyService.getLoyaltyGifts()).getAsJsonObject();
            JsonArray listGift = gifts.get("listGift").getAsJsonArray();
            JsonObject exchange = new JsonObject();
            for (int i = 0; i < listGift.size(); i++) {
                JsonObject gift = listGift.get(i).getAsJsonObject();
                String type = gift.get("description").getAsString();
                String content = "Change " + gift.get("giftCost").getAsString() + " "
                        + gift.get("giftUnit").getAsString() + " = "
                        + gift.get("point").getAsString() + " Point";
                int point = gift.get("point").getAsInt();
                int giftCost = gift.get("giftCost").getAsInt();
                double result = (double) point / giftCost;
                exchange.addProperty(type, result);
                exchange.addProperty(type + "Type", content);
            }
            jsonObject.addProperty("code", 200);
            jsonObject.addProperty("desc", "getProductConfig success");
            jsonObject.add("exchange", exchange);
            jsonObject.add("data", new JsonArray());
        } catch (Exception e) {
            log.error("getProductConfig|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "getProductConfig fail");
            jsonObject.add("data", null);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getProductConfig|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        return ResponseEntity.ok(jsonObject);
    }

    @GetMapping("/get-customer-point")
    @ResponseBody
    public ResponseEntity<?> getCustomerPoint(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.getCustomerPoint(msisdn);
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/getConfig")
    @ResponseBody
    public ResponseEntity<?> getConfig(HttpServletRequest request,
                                       @RequestParam(required = false, value = "language", defaultValue = "rn") String language,
                                       @RequestParam(required = false, value = "timestamp") Long timestamp,
                                       @RequestParam(required = false, value = "security") String security,
                                       @RequestParam(required = false, value = "clientType") String clientType,
                                       @RequestParam(required = false, value = "revision") String revision) {
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        String msisdn = authService.getUserNameFromHttpRequest(request);
        try {
            JsonObject jsonObject = loyaltyService.getCustomerPoint(msisdn);
            if (jsonObject != null) {
                if (jsonObject.get("listAccountPoint").isJsonNull()) {
                    log.info("getConfig|Msisdn|" + msisdn + "|Data not found");
                    result.addProperty("code", 400);
                    result.addProperty("desc", "Data not found");
                    result.add("data", jsonObject);
                    return ResponseEntity.ok(result);
                }
                JsonArray listAccountPoint = jsonObject.get("listAccountPoint").getAsJsonArray();
                double use_point = 0.0;
                double rank_point = 0.0;
                for (int i = 0; i < listAccountPoint.size(); i++) {
                    int pointId = listAccountPoint.get(i).getAsJsonObject().get("pointId").getAsInt();
                    double point = listAccountPoint.get(i).getAsJsonObject().get("pointValue").getAsInt();
                    if (pointId == 1000001) {
                        use_point += point;
                    } else if (pointId == 1000000) {
                        rank_point += point;
                    }
                }
                JsonObject data = new JsonObject();
                data.addProperty("consumerPoint", use_point);
                data.addProperty("accumulatePoint", rank_point);
                JsonObject cusomerRank = loyaltyService.getCustomerRank(msisdn);
                String rankName = appConfig.getLoyalty_default_rank();
                if (cusomerRank != null) {
                    if (cusomerRank.get("accountRankDTO") != null && !cusomerRank.get("accountRankDTO").isJsonNull()) {
                        rankName = cusomerRank.get("accountRankDTO").getAsJsonObject().get("rankName").getAsString();
                    }
                }
                data.addProperty("rankName", rankName);
                data.addProperty("maxPoint", loyaltyService.getMaxpoint(rankName));
                result.addProperty("code", 200);
                result.addProperty("desc", "success");
                result.add("data", data);
            }
        } catch (Exception e) {
            log.error("getConfig|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            result.addProperty("code", 400);
            result.addProperty("desc", "server error");
            result.add("data", null);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getConfig|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/get-transfer-history")
    @ResponseBody
    public ResponseEntity<?> getTransferHistory(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.getTransferHistory(msisdn);
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @GetMapping("/getPointTransferHistory")
    @ResponseBody
    public ResponseEntity<?> getPointTransferHistory(HttpServletRequest request) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject result = new JsonObject();
        long start = System.currentTimeMillis();
        try {
            JsonObject jsonObject = loyaltyService.getTransferHistory(msisdn);
            if (jsonObject != null) {
                JsonArray data = jsonObject.get("data").getAsJsonArray();
                JsonArray data_new = new JsonArray();
                for (int i = 0; i < data.size(); i++) {
                    JsonObject d = data.get(i).getAsJsonObject();
                    JsonObject object = new JsonObject();
                    object.addProperty("hisId", d.get("hisId").getAsInt());
                    object.addProperty("vtAccId", d.get("vtAccId").getAsInt());
                    object.addProperty("createDate", d.get("createDate").getAsString());
                    object.addProperty("amount", d.get("amount").getAsDouble());
                    object.addProperty("userTransfer", d.get("userTransfer").getAsString());
                    object.addProperty("transferType", d.get("transferType").getAsInt());
                    object.addProperty("status", d.get("status").getAsInt());
                    object.addProperty("productName", "");
                    object.addProperty("productId", "");
                    object.addProperty("transferTypeName", d.get("transferTypeName").getAsString());
                    object.addProperty("pointId", d.get("pointId").getAsInt());
                    object.addProperty("pointName", d.get("pointName").getAsString());
                    object.addProperty("pointExpireDate", "");
                    object.addProperty("beforeTransferPoint", 0.0);
                    object.addProperty("afterTransferPoint", 0.0);
                    data_new.add(object);
                }
                result.addProperty("code", 200);
                result.addProperty("desc", "success");
                result.add("data", data_new);
            }

        } catch (Exception e) {
            log.error("getPointTransferHistory|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            result.addProperty("code", 400);
            result.addProperty("desc", "server error");
            result.add("data", null);
        }
        long proc = System.currentTimeMillis() - start;
        log.info("getPointTransferHistory|Msisdn|" + msisdn + "|ExecuteTime|" + proc);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/redeemPoint")
    @ResponseBody
    public ResponseEntity<?> redeemPoint(HttpServletRequest request, @ModelAttribute LoyaltyDto.RedeemPoint req) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.redeemPoint(msisdn, req.getPointAmount(), req.getTransferType());
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }

    @PostMapping("/redeemPoint-all")
    @ResponseBody
    public ResponseEntity<?> redeemPointAll(HttpServletRequest request,
                                            @RequestParam("amount") int amount,
                                            @RequestParam("type") String type) {
        String msisdn = authService.getUserNameFromHttpRequest(request);
        JsonObject jsonObject = loyaltyService.redeemPointAll(msisdn, amount, type);
        if (jsonObject != null) {
            return ResponseEntity.ok().body(jsonObject);
        } else {
            jsonObject = new JsonObject();
            jsonObject.addProperty("code", 400);
            jsonObject.addProperty("desc", "server error");
            jsonObject.add("data", null);
            return ResponseEntity.ok().body(jsonObject);
        }
    }
}
