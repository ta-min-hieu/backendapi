package com.ringme.superapp.web.service;

import com.ringme.superapp.api.dto.ResponseDto;
import com.ringme.superapp.api.dto.lumicash.Request;
import com.ringme.superapp.api.dto.lumicash.Response;
import com.ringme.superapp.api.dto.payment.MiniappRewardDto;

public interface LumicashPaymentGatewayService {
    ResponseDto handlePayOnBehalfOfPartner(MiniappRewardDto reward);

    Response payOnBehalfOfPartner(Request request, String walletUser, String walletPassword, String wallerMacKey);
}
