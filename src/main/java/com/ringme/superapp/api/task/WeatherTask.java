package com.ringme.superapp.api.task;

import com.ringme.superapp.api.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("WeatherTask")
public class WeatherTask {
    @Autowired
    private WeatherService weatherService;

    public void sendOAMessage() {
        weatherService.sendOAMessage();
    }
}
