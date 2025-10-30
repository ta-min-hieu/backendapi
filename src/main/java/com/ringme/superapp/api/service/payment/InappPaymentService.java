package com.ringme.superapp.api.service.payment;

import com.ringme.superapp.api.dto.Page;
import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.payment.PackageInfo;
import com.ringme.superapp.web.dto.payment.ConfirmOtpDto;
import com.ringme.superapp.web.dto.payment.PlainDto;

import javax.servlet.http.HttpServletRequest;

public interface InappPaymentService {
    ResponseDto requestPaymentHandler(PlainDto plain, HttpServletRequest httpServletRequest);

    ResponseDto submitPaymentHandler(ConfirmOtpDto dataForm, HttpServletRequest httpServletRequest);

    Page<PackageInfo> getPackagesByMsisdn(int page, int size, String msisdn);
}
