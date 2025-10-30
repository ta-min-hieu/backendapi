package com.ringme.superapp.api.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Service;

@Service
@Getter
@Setter
@PropertySource({"classpath:kakoak-dev.properties"})
public class Configuration4Kakoak {

    @Value("${MOSAN_API_TOPUP}")
    private String _MOSAN_API_TOPUP;
    @Value("${MOSAN_API_TRANSFER}")
    private String _MOSAN_API_TRANSFER;
    @Value("${MOSAN_API_SEND_OTP}")
    private String _MOSAN_API_SEND_OTP;
    @Value("${MOSAN_API_GET_HISTORY}")
    private String _MOSAN_API_GET_HISTORY;
    @Value("${MOSAN_API_GET_ACCOUNT_INFO}")
    private String _MOSAN_API_GET_ACCOUNT_INFO;
    @Value("${MOSAN_API_GET_TOKEN}")
    private String _MOSAN_API_GET_TOKEN;

    @Value("${VAS_API_GET_FREETALK}")
    private String _VAS_API_GET_FREETALK;
    @Value("${VAS_API_CHARGE_HIS}")
    private String _VAS_API_CHARGE_HIS;
    @Value("${VAS_API_GET_LIST_VAS}")
    private String _VAS_API_GET_LIST_VAS;
    @Value("${VAS_API_GET_BALANCE_INFO}")
    private String _VAS_API_GET_BALANCE_INFO;
    @Value("${VAS_API_GET_VAS_INFO}")
    private String _VAS_API_GET_VAS_INFO;
    @Value("${VAS_API_REGISTER_MPS}")
    private String _VAS_API_REGISTER_MPS;
    @Value("${VAS_API_GET_CAMPAIGN_INFO}")
    private String _VAS_API_GET_CAMPAIGN_INFO;
    @Value("${VAS_API_GET_PACKAGE_FOR_YOU}")
    private String _VAS_API_GET_PACKAGE_FOR_YOU;
    @Value("${VAS_API_ADD_DATA}")
    private String _VAS_API_ADD_DATA;

    @Value("${LOYALTY_GET_POINT_TRANSFER_HISTORY_API}")
    private String _LOYALTY_GET_POINT_TRANSFER_HISTORY_API;
    @Value("${LOYALTY_REDEEM_POINT_API}")
    private String _LOYALTY_REDEEM_POINT_API;


    @Value("${LOYALTY_CHANGE_PRODUCT_API}")
    private String _LOYALTY_CHANGE_PRODUCT_API;
    @Value("${LOYALTY_REVERT_POINT_API}")
    private String _LOYALTY_REVERT_POINT_API;
    @Value("${LOYALTY_GET_CONFIG_API}")
    private String _LOYALTY_GET_CONFIG_API;
    @Value("${LOYALTY_GET_CONFIG_DETAIL_API}")
    private String _LOYALTY_GET_CONFIG_DETAIL_API;
    @Value("${LOYALTY_GET_PRODUCT_CONFIG_API}")
    private String _LOYALTY_GET_PRODUCT_CONFIG_API;
    @Value("${LOYALTY_GET_VOUCHER_CONFIG_API}")
    private String _LOYALTY_GET_VOUCHER_CONFIG_API;
    @Value("${LOYALTY_BUY_VOUCHER_API}")
    private String _LOYALTY_BUY_VOUCHER_API;
    @Value("${LOYALTY_BUY_PACKAGE_API}")
    private String _LOYALTY_BUY_PACKAGE_API;
    @Value("${LOYALTY_BUY_PACKAGE_APIV2}")
    private String _LOYALTY_BUY_PACKAGE_APIV2;
    @Value("${LOYALTY_TOPUP_BUY_CARD_API}")
    private String _LOYALTY_TOPUP_BUY_CARD_API;
    @Value("${LOYALTY_BONUS_200MB_API}")
    private String _LOYALTY_BONUS_200MB_API;
    @Value("${LOYALTY_GET_VOUCHER_FOR_YOU}")
    private String _LOYALTY_GET_VOUCHER_FOR_YOU;
    @Value("${MERCHANT_API_TOKEN}")
    private String _MERCHANT_URL_TOKEN;
    @Value("${MERCHANT_API_PAY_TOPUP}")
    private String _MERCHANT_URL_PAY_TOPUP;
    @Value("${CHECK_4GD0}")
    private String _CHECK_4GD0;

    @Value(("${VAS_API_REGISTER_VAS}"))
    private String _VAS_API_REGISTER_VAS;


    @Value("${vas.data.wsdl}")
    private String wsdlVasData;
    @Value("${vas.data.user}")
    private String VasDataUser;
    @Value("${vas.data.pass}")
    private String VasDataPass;
    @Value("${vas.data.template}")
    private String VasDataTemplate;
    @Value("${LIST_PACKAGE_NAME_NEW_SELFCARE}")
    private String _LIST_PACKAGE_NAME_NEW_SELFCARE;
    @Value("${data.loyalty.template}")
    private String dataLoyaltyTemplate;
    @Value("${regis.loyalty.template}")
    private String regisLoyaltyTemplate;


    @Value("${MOVIE_HOME}")
    private String _MOVIE_HOME;
    @Value("${MOVIE_SEARCH}")
    private String _MOVIE_SEARCH;
    @Value("${MOVIE_CATEGORY}")
    private String _MOVIE_CATEGORY;
    @Value("${MOVIE_LIST_BY_CATE}")
    private String _MOVIE_LIST_BY_CATE;
    @Value("${MOVIE_DETAIL}")
    private String _MOVIE_DETAIL;
    @Value("${MOVIE_RELATED}")
    private String _MOVIE_RELATED;

    @Value("${CHECK_4GD0_Msisdn}")
    public String _CHECK_4GD0_Msisdn;
    @Value("${cancel.data.url}")
    public String cancel_data_url;
    @Value("${cancel.data.template}")
    public String cancel_data_template;
    @Value("${cancel.vas.url}")
    public String cancel_vas_url;
    @Value("${cancel.vas.template}")
    public String cancel_vas_template;
    @Value("${check.data.url}")
    public String check_data_url;
    @Value("${check.data.template}")
    public String check_data_template;
    @Value("${register.vas.template}")
    public String register_vas_template;
    @Value("${register.data.template}")
    public String register_data_template;
    @Value("${register.vtf.url}")
    public String register_vtf_url;
    @Value("${register.vtf.template}")
    public String register_vtf_template;
    @Value("${check.vtf.template}")
    public String check_vtf_template;
    @Value("${vas.data.template.reg}")
    public String vas_data_template_reg;
    @Value("${domain.payment.step.one}")
    public String domain_payment_step_one;
    @Value("${domain.payment.step.two}")
    public String domain_payment_step_two;
    @Value("${domain.payment.send.otp}")
    public String domain_payment_send_otp;
    @Value("${queue.balance.weather}")
    public String queue_balance_weather;
    @Value("${register.data.template.v1}")
    public String register_data_template_v1;

}
