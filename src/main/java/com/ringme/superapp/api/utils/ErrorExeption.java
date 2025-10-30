package com.ringme.superapp.api.utils;

import com.google.gson.JsonObject;

public class ErrorExeption extends Throwable {
    private final JsonObject jsonObject;
    private final String errorCode;
    private final String message;
    private final String success;
    private final JsonObject data;

    public String getErrorCode() {
        return errorCode;
    }

    @Override
    public String getMessage() {
        return message;
    }

    public String getSuccess() {
        return success;
    }

    public JsonObject getData() {
        return data;
    }

    public ErrorExeption(JsonObject jsonObject) {
        this.jsonObject = jsonObject;
        this.errorCode = jsonObject.get("errorCode").getAsString();
        this.message = jsonObject.get("message").getAsString();
        this.success = jsonObject.get("success").getAsString();
        this.data = jsonObject.get("data").getAsJsonObject();
    }

    public JsonObject getJsonObject() {
        return jsonObject;
    }
}
