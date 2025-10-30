package com.ringme.superapp.api.dto.mps;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MpsRequest {
    private String cate;
    private String sub;
    private String price;
    private String nationalNumber;
    private String CMD;
    private String privateKeyCP;
    private String publicKeyCP;
    private String publicKeyVT;
    private String mpsDomain;
    private String mpsCP;
    private String mpsService;
    private String otp;
    private Integer otpType;
    private long timestamp;

    private String transaction;

    public String getCate() {
        if(CMD != null && !CMD.equals("CHARGE"))
            return "BLANK";
        return cate;
    }

    public void setNationalPhone(String userPhone) throws NumberParseException {
        Phonenumber.PhoneNumber phoneNumber = PhoneNumberUtil.getInstance().parse(userPhone, "BI");
        nationalNumber = "" + phoneNumber.getNationalNumber();
    }
}
