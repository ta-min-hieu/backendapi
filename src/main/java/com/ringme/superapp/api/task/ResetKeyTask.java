package com.ringme.superapp.api.task;

import com.ringme.superapp.api.service.ResetKeyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("ResetKeyTask")
public class ResetKeyTask {
    @Autowired
    private ResetKeyService resetKeyService;

    public void resetKeyLuckWheel() {
        resetKeyService.resetKeyLuckyWheel();
    }
}
