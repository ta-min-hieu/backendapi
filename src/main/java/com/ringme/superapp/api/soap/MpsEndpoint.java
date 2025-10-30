package com.ringme.superapp.api.soap;

import com.ringme.superapp.api.dao.mysql.entity.MiniApp;
import com.ringme.superapp.api.dao.mysql.entity.payment.MpsPackage;
import com.ringme.superapp.api.dao.mysql.entity.payment.Partner;
import com.ringme.superapp.api.dao.mysql.entity.payment.PaymentLog;
import com.ringme.superapp.api.dao.mysql.entity.payment.UserMpsSubscription;
import com.ringme.superapp.api.service.payment.MiniAppService;
import com.ringme.superapp.api.service.payment.MpsPackageService;
import com.ringme.superapp.api.service.payment.PaymentLogService;
import com.ringme.superapp.api.soap.mps.CancelFee;
import com.ringme.superapp.api.soap.mps.ChargeFee;
import com.ringme.superapp.api.soap.mps.Respone;
import com.ringme.superapp.web.service.PaymentRequestService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint(value = "MpsEndpoint")
@Log4j2
public class MpsEndpoint {
    @Autowired
    PaymentRequestService paymentRequestService;
    @Autowired
    MpsPackageService mpsPackageService;
    @Autowired
    MiniAppService miniAppService;
    @Autowired
    PaymentLogService paymentLogService;

    @PayloadRoot(namespace = WebServiceConfig.TARGET_NAMESPACE, localPart = "chargeFee")
    @ResponsePayload
    public Respone chargeFeeRequest(@RequestPayload ChargeFee request) {
        Respone response = new Respone();
        int res = chargeFeeHandler(request);
        response.setReturn(res);

        return response;
    }

    @PayloadRoot(namespace = WebServiceConfig.TARGET_NAMESPACE, localPart = "cancelFee")
    @ResponsePayload
    public Respone cancelFeeRequest(@RequestPayload CancelFee request) {
        Respone response = new Respone();
        int res = cancelFeeHandler(request);
        response.setReturn(res);

        return response;
    }

    public int chargeFeeHandler(ChargeFee request) {
        long startTime = System.currentTimeMillis();
        MpsPackage mpsPackage = null;
        Partner partner = null;
        PaymentLog paymentLog = null;
        MiniApp miniApp = null;

        try {
            log.info("SOAP-SERVICE|CHARGE-Fee|msisdn|{}|command|{}|params|{}|charge-time|{}|expire-time|{}|amount|{}|sub-new|{}|transaction-id|{}|username|{}|password|{}|serviceid|{}",
                    request.getMsisdn(), request.getCommand(), request.getParams(), request.getChargetime(), request.getExpireTime(),
                    request.getAmount(), request.getSubNew(), request.getTransactionId(), request.getUsername(), request.getPassword(), request.getServiceid());

            String command = request.getCommand();
            String cmd;
            if(command.equalsIgnoreCase("MONFEE") || command.equalsIgnoreCase("1"))
                cmd = "REGISTER";
            else
                cmd = "CHARGE";

            mpsPackage = mpsPackageService.getMiniAppPackageBySub(request.getServiceid(), cmd);
            partner = miniAppService.getPartnerById(mpsPackage.getPartnerId());
            paymentLog = new PaymentLog(request, mpsPackage);
            miniApp = miniAppService.getMiniAppById(mpsPackage.getAppId());

            paymentLogService.save(paymentLog);

            paymentRequestService.callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);

            String param = request.getParams();
            if(param != null && cmd.equals("REGISTER"))
                paymentLogService.store(new UserMpsSubscription(paymentLog, mpsPackage));

            log.info("SUCCESS execute: {}, msisdn: {}, transaction-id: {}, mpsPackage: {}, partner: {}, paymentLog: {}, miniApp: {}", System.currentTimeMillis() - startTime, request.getMsisdn(), request.getTransactionId(), mpsPackage, partner, paymentLog, miniApp);
            return 0;
        } catch (Exception e) {
            log.error("ERROR execute: {}, msisdn: {}, transaction-id: {}, mpsPackage: {}, partner: {}, paymentLog: {}, miniApp: {}|{}", System.currentTimeMillis() - startTime, request.getMsisdn(), request.getTransactionId(), mpsPackage, partner, paymentLog, miniApp, e.getMessage(), e);
        }

        return 1;
    }

    public int cancelFeeHandler(CancelFee request) {
        MpsPackage mpsPackage = null;
        Partner partner = null;
        PaymentLog paymentLog = null;
        MiniApp miniApp = null;

        try {
            log.info("SOAP-SERVICE|CANCEL-Fee|msisdn|{}|command|{}|params|{}|charge-time|{}|expire-time|{}|amount|{}|sub-new|{}|transaction-id|{}|username|{}|password|{}|serviceid|{}",
                    request.getMsisdn(), request.getCommand(), request.getParams(), request.getChargetime(), request.getExpireTime(),
                    request.getAmount(), request.getSubNew(), request.getTransactionId(), request.getUsername(), request.getPassword(), request.getServiceid());

            mpsPackage = mpsPackageService.getMiniAppPackageBySub(request.getServiceid(), "REGISTER");
            partner = miniAppService.getPartnerById(mpsPackage.getPartnerId());
            paymentLog = new PaymentLog(request, mpsPackage);
            miniApp = miniAppService.getMiniAppById(mpsPackage.getAppId());

            paymentLogService.save(paymentLog);
            paymentRequestService.callApiNotifyThePartnerOfTheTransactionResultsHandler(paymentLog, partner, miniApp);

            String param = request.getParams();
//            if(param != null && param.equals("1"))
            paymentLogService.store(new UserMpsSubscription(paymentLog, mpsPackage));

            log.info("SUCCESS msisdn: {}, transaction-id: {}, mpsPackage: {}, partner: {}, paymentLog: {}, miniApp: {}", request.getMsisdn(), request.getTransactionId(), mpsPackage, partner, paymentLog, miniApp);
            return 0;
        } catch (Exception e) {
            log.error("ERROR msisdn: {}, transaction-id: {}, mpsPackage: {}, partner: {}, paymentLog: {}, miniApp: {}|{}", request.getMsisdn(), request.getTransactionId(), mpsPackage, partner, paymentLog, miniApp, e.getMessage(), e);
        }

        return 1;
    }
}
