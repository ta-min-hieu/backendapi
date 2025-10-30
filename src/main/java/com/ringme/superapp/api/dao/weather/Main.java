package com.ringme.superapp.api.dao.weather;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final String STRING = Ikey.STRINGDATA;
    private static final String STRING1 = Ikey.STRINGDATAHANOI;
    private static final String STRING2 = Ikey.STRINGNEW;
    private static final String mess1 = "Daily Forecast. ";
    private static final String mess2 = "Good morning, this is daily forecast message from Superapp. \n";
    private static final String mess22 = ", weather status today is ";
    private static final String mess3 = ", average temperature is ";
    private static final String mess4 = "°C, the highest temperature is ";
    private static final String mess5 = "°C, the lowest temperature is ";
    private static final String mess6 = "°C, change of rain is ";
    private static final String mess8 = "Air quality index, particulate matter 2.5 : ";
    private static final String mess9 = ", particulate matter 10 : ";
    private static final String mess7 = ".\nHave a nice day!";

    public static void main(String[] args) {
//        JsonObject object = new Gson().fromJson(STRING, JsonObject.class);
//        JsonObject location = object.get("location").getAsJsonObject();
//        JsonObject current = object.get("current").getAsJsonObject();
//        JsonObject forecast = object.get("forecast").getAsJsonObject();
//        JSONArray forecastday = forecast.getAsJSON("forecastday");
//        List<JsonObject> list = new ArrayList<>();
//
//        System.out.println("Name: " + location.get("name").getAsString());
//        System.out.println("Temperature: " + current.get("temp_c"));
        JSONObject object = new JSONObject(STRING);
        JSONObject location = object.getJSONObject("location");
        JSONObject current = object.getJSONObject("current");
        JSONObject forecast = object.getJSONObject("forecast");
        JSONArray forecastday = forecast.getJSONArray("forecastday");
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < forecastday.length(); i++) {
            list.add(forecastday.getJSONObject(i));
        }
        JSONObject weather = list.get(0);
        JSONObject day = weather.getJSONObject("day");
        JSONObject condition = day.getJSONObject("condition");
        List<String> strings = new ArrayList<>();
        if (!object.isNull("alerts")) {
            JSONObject alerts = object.getJSONObject("alerts");
            JSONArray alert = alerts.getJSONArray("alert");
            for (int i = 0; i < alert.length(); i++) {
                JSONObject al = alert.getJSONObject(i);
                strings.add(al.getString("headline"));
            }
        }

        String dailyMess = mess1 + mess2 + location.getString("name") + mess22 + condition.getString("text") + mess3 + day.getDouble("avgtemp_c")
                + mess4 + day.getDouble("maxtemp_c") + mess5 + day.getDouble("mintemp_c")
                + mess6 + day.getInt("daily_chance_of_rain") + "%.\n";

        if (!current.isNull("air_quality")) {
            JSONObject air_quality = current.getJSONObject("air_quality");
            String aqiMess = mess8 + String.format("%.2f", air_quality.getDouble("pm2_5")) + ", it's " + getStatusPm25(air_quality.getDouble("pm2_5"))
                    + mess9 + String.format("%.2f", air_quality.getDouble("pm10")) + ", it's " + getStatusPm25(air_quality.getDouble("pm10")) + mess7;
            dailyMess += aqiMess;
        }

        System.out.println(dailyMess);


    }

    public static String getStatusPm25(double index) {
        boolean good = index >= 0 && index <= 30;
        boolean atisfactory = index >= 31 && index <= 60;
        boolean moderately_polluted = index >= 61 && index <= 90;
        boolean poor = index >= 91 && index <= 120;
        boolean very_poor = index >= 121 && index <= 250;
        boolean severe = index > 250;
        if (good) return "Good";
        if (atisfactory) return "Atisfactory";
        if (moderately_polluted) return "Moderately polluted";
        if (poor) return "Poor";
        if (very_poor) return "Very poor";
        if (severe) return "Severe";
        return "";
    }

    public static String getStatusPm10(double index) {
        boolean good = index >= 0 && index <= 50;
        boolean atisfactory = index >= 51 && index <= 100;
        boolean moderately_polluted = index >= 101 && index <= 250;
        boolean poor = index >= 251 && index <= 350;
        boolean very_poor = index >= 351 && index <= 430;
        boolean severe = index > 430;
        if (good) return "Good";
        if (atisfactory) return "Atisfactory";
        if (moderately_polluted) return "Moderately polluted";
        if (poor) return "Poor";
        if (very_poor) return "Very poor";
        if (severe) return "Severe";
        return "";
    }
}
