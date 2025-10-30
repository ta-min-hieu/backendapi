package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dto.JsonStickerCollection;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Log4j2
public class StickerService {
    @Autowired
    private AppConfig config;

    public JsonElement getStickerStoreJObj(long storeNumber, List<Integer> listNew, List<Integer> listDeleted,
                                           List<Integer> listDisabled) {

        JsonStickerCollection json = new JsonStickerCollection();
        json.setStoreName(config.getStickerStoreName());
        json.setStoreNumber((int) storeNumber);
        json.setStoreAvatar(config.getStickerStoreAvatar());
        json.setStoreIcon(config.getStickerStoreIcon());
        json.setNewCollections(listNew);
        json.setDeletedCollections(listDeleted);
        json.setDisabledCollections(listDisabled);
        Gson gson = new Gson();
        return gson.toJsonTree(json, JsonStickerCollection.class);

    }
}
