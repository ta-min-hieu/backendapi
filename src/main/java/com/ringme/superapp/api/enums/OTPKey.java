package com.ringme.superapp.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
@AllArgsConstructor
public enum OTPKey implements CodeEnum {
    MY_LUMITEL_GET_OTP("my-lumitel-get-otp"),
    MY_LUMITEL_VALIDATE_OTP("my-lumitel-validate-otp"),
    LUMICARE_GET_OTP("lumicare-get-otp"),
    LUMICARE_VALIDATE_OTP("lumicare-validate-otp"),
    LUMICASH_GET_OTP("lumicash-get-otp"),
    LUMICASH_lINK_ACCOUNT("lumicash-link-account"),
    ;

    private final String type;

    private static final Map<String, OTPKey> CODE_MAP = new HashMap<>();

    static {
        for (OTPKey value : OTPKey.values())
            CODE_MAP.put(value.type, value);
    }

    @JsonCreator
    public static OTPKey fromCode(String type) {
        OTPKey result = CODE_MAP.get(type);
        if (result == null)
            throw new IllegalArgumentException("Invalid code: " + type);

        return result;
    }

    @JsonValue
    public String getType() {
        return type;
    }
}
