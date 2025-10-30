package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.config.Configuration4Kakoak;
import com.ringme.superapp.api.dao.mysql.WeatherDao;
import com.ringme.superapp.api.utils.ReengStringUtils;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

@Service
public class WeatherService {
    @Autowired
    AppConfig appConfig;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private WeatherDao dao;

    private static Logger logger = LogManager.getLogger(WeatherService.class);
    private HttpClient httpclient;
    private MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
    private static final String APIKEY = "344d129329634e05bb290508222103";
    private static final String DOMAIN = "http://api.weatherapi.com/v1";
    private static final String CURRENT = "/current.json";
    private static final String FORECAST = "/forecast.json";
    public static final String DILI = "-8.5667,125.5667";
    public static final String BAUCAU = "-8.35,126.30";
    public static final String ERMERA = "-8.50,125.23";

    private static final String city = "Dili %s.\n";
    private static final String title = "Good morning, This is daily forecast message from Kakoak.\n";
    private static final String titleTLS = "Dader Diak, Nee mak mensajen predisaun lor-loron husi Kakoak!";
    private static final String status = "- Weather status: %s.\n";
    private static final String statusTLS = "- Status Klima: %s.\n";
    private static final String sunriseTLS = "- Tempu loron matan sae: oras: %s, oras loron matan monu: %s.\n";
    private static final String sunrise = "- Sunrise time: %s, sunset time: %s.\n";
    private static final String temperature = "- Average temperature: %s°C, min: %s°C, max: %s°C.\n";
    private static final String temperatureTLS = "- Temperatura média: %s°C, min: %s°C, max: %s°C.\n";
    private static final String humidity = "- Humidity: %s%s.\n- UV index: %s.\n";
    private static final String humidityTLS = "- Umidade Interior: %s%s.\n- UV Index: %s.\n";
    private static final String changeofrain = "- Change of rain: %s%s, total precipitation: %s mm.\n";
    private static final String changeofrainTLS = "- Troka ba Udan: %s%s.\n";
    private static final String airqi = "Air quality index, particulate matter 2.5: %s - %s.\n";
    private static final String airqiTLS = "- Indise kualidade anin, asuntu partikuladu 2.5 : %s.\n";
    private static final String formore = "For more detail, please access: %s";
    private static final String formoreTLS = "Ba detailu, favor asesu: %s";
    private static final String LINK = "https://www.weatherapi.com/weather";
    @Autowired
    private Configuration4Kakoak configuration4Timor;

    @PostConstruct
    public void init() {
        HttpConnectionManagerParams params = connectionManager.getParams();
        params.setConnectionTimeout(10000);
        params.setMaxTotalConnections(200);
        params.setDefaultMaxConnectionsPerHost(100);
        connectionManager.setParams(params);
        httpclient = new HttpClient(this.connectionManager);
    }

    public String getStatusPm25(double index) {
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

    public String getStatusPm10(double index) {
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

    public void sendOAMessage() {
        long start = System.currentTimeMillis();
        int limit = 1000;
        int total = dao.getCountUser();
        int count = (total / limit);
        if (total % limit != 0) count++;
        List<String> forecast = getMessage("tl");
        logger.info("sendOAMessage|Forecasrt|Message|" + forecast.get(1));
        logger.info("sendOAMessage|Forecasrt|Alert|" + forecast.get(0));
        try {
            for (int i = 0; i < count; i++) {
                int offset = i * limit;
                List<String> list = dao.getListUser(offset, limit);
                for (String s : list) {
                    sendOA(s, forecast.get(1));
                    if (StringUtils.isNotEmpty(forecast.get(0))) {
                        sendOA(s, forecast.get(0));
                    }
                }
                logger.info("sendOAMessage|ListMsisdn|Page|" + i);
            }
            long proc = System.currentTimeMillis() - start;
            logger.info("sendOAMessage|WeatherForecast|TotalUser|" + total + "|ExecuteTime|" + proc);
        } catch (Exception e) {
            logger.error("getForecastWeather|Exception|" + e.getMessage(), e);
        }
    }

    private void send2Queue(String s, int offset, int limit) {
//        JsonObject jsonObject = new JsonObject();
//        jsonObject.addProperty("data", s);
//        jsonObject.addProperty("offset", offset);
//        jsonObject.addProperty("limit", limit);
        String message = s + "|" + offset + "|" + limit;
        rabbitTemplate.convertAndSend(configuration4Timor.queue_balance_weather, message);
    }

    public Message makeOAWithoutDeepLink(String to, String content) {
        String oa_template = "<message id=\"__MESSAGE_ID__\" from=\"PredisaunKlima@offical.reeng/reeng\" " +
                "to=\"__TO__@reeng/reeng\" type=\"offical\" " +
                "subtype=\"__SUBTYPE__\"  expired=\"__EXPIRED__\">" +
                "<body><![CDATA[__CONTENT__]]></body>" +
                "<name>Predisaun Klima</name><officalname>Predisaun Klima</officalname></message>";
        Calendar now = Calendar.getInstance();
        now.add(Calendar.DATE, 15);
        oa_template = oa_template.replace("__MESSAGE_ID__", ReengStringUtils.randomString(10));
        oa_template = oa_template.replace("__TO__", to);
        oa_template = oa_template.replace("__SUBTYPE__", "text");
        oa_template = oa_template.replace("__EXPIRED__", now.getTimeInMillis() + "");
        oa_template = oa_template.replace("__CONTENT__", content);
        logger.info("makeOAMessage|" + oa_template);
        return new Message(oa_template.getBytes(), new MessageProperties());
    }

    public void sendOA(String sender, String kakoakMsg) {
        // check oa setup
//        OASetupEntity oaSetupEntity = oaSetupCollection.getOaSetup(sender, "PredisaunKlima");
//        if (oaSetupEntity.getStatus().equals("1")) {
        Message oaMessage = makeOAWithoutDeepLink(sender, kakoakMsg);
        logger.info("sendOAMessage|" + oaMessage);
        rabbitTemplate.send(appConfig.getBackEnd2ClientQueue(), oaMessage);
//        } else {
//            logger.warn("sendOAMessage|Msisdn|" + sender + "|Turn off oa");
//        }
    }

    public String getForecastJson(String q, String lang, String aqi, int day, String alerts) {
        String result = "";
        String logName = "getForecastWeather";
        String url = DOMAIN + FORECAST;
        PostMethod postMethod = null;
        try {
            String datauri = "?key=" + APIKEY + "&q=" + q + "&aqi=" + aqi + "&day=" + day + "&alerts=" + alerts + "&lang=" + lang;
            logger.info("URL|" + url + datauri);
            postMethod = new PostMethod(url + datauri);
            postMethod.setRequestHeader("Connection", "close");
            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
            httpclient.executeMethod(postMethod);
            logger.info("postMethod|Link|" + postMethod.getURI());
            logger.info("postMethod|StatusCode|" + postMethod.getStatusCode());
            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
            String tmp = "";
            while ((tmp = reader.readLine()) != null) {
                result += tmp;
            }
        } catch (Exception e) {
            logger.error(logName + "|Exception|" + e.getMessage(), e);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        return result;
    }

    public String getForecastWeather(String q, String lang, String aqi, int day, String alerts) {
        String result = "";
        String logName = "getForecastWeather";
        String url = DOMAIN + FORECAST;
        PostMethod postMethod = null;
        JsonObject object = new JsonObject();
        //WeatherEntity weather = new WeatherEntity();
        long start = System.currentTimeMillis();
        try {
//            String datauri = "?key=" + APIKEY + "&q=" + q + "&aqi=" + aqi + "&day=" + day + "&alerts=" + alerts + "&lang=" + lang;
//            postMethod = new PostMethod(url + datauri);
//            postMethod.setRequestHeader("Connection", "close");
//            postMethod.setRequestHeader("Content-type", "application/json; charset=UTF-8");
//            httpclient.executeMethod(postMethod);
//            logger.info("postMethod|Link|" + postMethod.getURI());
//            logger.info("postMethod|StatusCode|" + postMethod.getStatusCode());
//            BufferedReader reader = new BufferedReader(new InputStreamReader(postMethod.getResponseBodyAsStream()));
//            String tmp = "";
//            while ((tmp = reader.readLine()) != null) {
//                result += tmp;
//            }
            if (postMethod.getStatusCode() == 400) {
                object = new Gson().fromJson(result, JsonObject.class);
                JsonObject object1 = object.get("error").getAsJsonObject();
                object1.addProperty("code", 400);
                result = object1.toString();
            } else {
                object = new Gson().fromJson(result, JsonObject.class);
                List<String> list = getMessage(lang);
                String alert = list.get(0);
                String messageToSend = list.get(1);
                JsonObject mess = new JsonObject();
                mess.addProperty("alert", alert);
                mess.addProperty("mess", messageToSend);
                JsonElement dailyMess = new Gson().fromJson(mess.toString(), JsonObject.class);
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("code", 200);
                jsonObject.add("mess", dailyMess);
                result = jsonObject.toString();
            }
        } catch (Exception e) {
            logger.error(logName + "|Exception|" + e.getMessage(), e);
        } finally {
            if (postMethod != null) {
                postMethod.releaseConnection();
            }
        }
        long proc = System.currentTimeMillis() - start;
        return result;
    }

    public List<String> getMessage(String lang) {
        List<String> result = new ArrayList<>();

        JSONObject object = new JSONObject(getForecastJson(DILI, lang, "yes", 1, "yes"));
        JSONObject location = object.getJSONObject("location");
        JSONObject current = object.getJSONObject("current");
        JSONObject forecast = object.getJSONObject("forecast");
        JSONArray forecastday = forecast.getJSONArray("forecastday");
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < forecastday.length(); i++) {
            list.add(forecastday.getJSONObject(i));
        }
        JSONObject weather = list.get(0);
        //JSONObject astro = list.get(1);
        JSONObject astro = weather.getJSONObject("astro");
        JSONObject day = weather.getJSONObject("day");
        JSONObject condition = day.getJSONObject("condition");
        JSONObject air_quality = current.getJSONObject("air_quality");
        List<String> strings = new ArrayList<>();
        String alerMess = "";
        if (!object.isNull("alerts")) {
            JSONObject alerts = object.getJSONObject("alerts");
            JSONArray alert = alerts.getJSONArray("alert");
            for (int i = 0; i < alert.length(); i++) {
                JSONObject al = alert.getJSONObject(i);
                alerMess += al.getString("headline") + "\n";
            }
            result.add(alerMess);
        }
        String datenow = new SimpleDateFormat("dd-MM-yyyy").format(Calendar.getInstance().getTime());
        String dailyMess = "";
        if (lang.equalsIgnoreCase("tl")) {

            dailyMess += String.format(city, datenow) + titleTLS
                    + String.format(statusTLS, condition.getString("text"))
                    + String.format(sunriseTLS, astro.getString("sunrise"), astro.getString("sunset"))
                    + String.format(temperatureTLS, day.getDouble("avgtemp_c"), day.getDouble("mintemp_c"), day.getDouble("maxtemp_c"))
                    + String.format(humidityTLS, day.getDouble("avghumidity"), "%", day.getDouble("uv"))
                    + String.format(changeofrainTLS, day.getDouble("daily_chance_of_rain"), "%")
                    + String.format(airqiTLS, String.format("%.2f", air_quality.getDouble("pm2_5")))
                    + String.format(formoreTLS, LINK);
        } else {
            dailyMess += String.format(city, datenow) + title
                    + String.format(status, condition.getString("text"))
                    + String.format(sunrise, astro.getString("sunrise"), astro.getString("sunset"))
                    + String.format(temperature, day.getDouble("avgtemp_c"), day.getDouble("mintemp_c"), day.getDouble("maxtemp_c"))
                    + String.format(humidity, day.getDouble("avghumidity"), "%", day.getDouble("uv"))
                    + String.format(changeofrain, day.getDouble("daily_chance_of_rain"), "%", day.getDouble("totalprecip_mm"))
                    + String.format(airqi, String.format("%.2f", air_quality.getDouble("pm2_5")), getStatusPm25(air_quality.getDouble("pm2_5")))
                    + String.format(formore, LINK);
        }
        result.add(dailyMess);
        return result;
    }

    public String getCityName(String q) {
        switch (q) {
            case DILI:
                return "Dili";
            case BAUCAU:
                return "Baucau";
            case ERMERA:
                return "Ermera";
            default:
                return "Your Area";
        }
    }


}
