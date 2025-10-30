package com.ringme.superapp.api.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Service;

@Service
@Getter
@Setter
@PropertySource({"classpath:burundi-${spring.profiles.active}.properties"})
public class Configuration4Burundi {

    @Value("${api.authenticate.uri}")
    private String api_authenticate_uri;
    @Value("${bccs.api.key}")
    private String bccs_api_key;
    @Value("${api.authenticate.user}")
    private String api_authenticate_user;
    @Value("${api.authenticate.pass}")
    private String api_authenticate_pass;
    @Value("${api.subs-info.uri}")
    private String api_subs_info_uri;
    @Value("${api.tel-account.uri}")
    private String api_tel_account_uri;
    @Value("${api.tel-account.recharge.uri}")
    private String api_tel_account_recharge_uri;
    @Value("${api.tel-account.recharge.lumicash}")
    private String api_tel_account_recharge_lumicash;
    @Value("${api.tel-account.recharge.lumicash.confirm}")
    private String api_tel_account_recharge_lumicash_confirm;
    @Value("${api.tel-service.register.uri}")
    private String api_tel_service_register_uri;
    @Value("${api.tel-service.register.uri.v2}")
    private String api_tel_service_register_uri_v2;
    @Value("${api.tel-service.unregister.uri}")
    private String api_tel_service_unregister_uri;
//    @Value("${api.tel-service.register.confirm}")
//    private String api_tel_service_register_confirm;
    @Value("${api.tel-service.register.confirm.v2}")
    private String api_tel_service_register_confirm_v2;
    @Value("${api.tel-service.onoff.autorenew}")
    private String api_tel_service_on_off_auto_renew;
    @Value("${api.tel-service.vas.uri}")
    private String api_tel_service_vas_uri;
    @Value("${api.tel-service.vas.detail.uri}")
    private String api_tel_service_vas_detail_uri;
    @Value("${api.tel-service.data.uri}")
    private String api_tel_service_data_uri;
    @Value("${api.tel-service.offer.uri}")
    private String api_tel_service_offer_uri;
    @Value("${api.tel-service.registered}")
    private String api_tel_service_registered;
    @Value("${api.tel-service.list.usage}")
    private String api_tel_service_list_usage;
    @Value("${api.tel-common.shop.uri}")
    private String api_tel_common_shop_uri;
    @Value("${api.tel-common.resend.otp}")
    private String api_tel_common_resend_otp;
    @Value("${lumicash.user}")
    private String lumicash_user;
    @Value("${lumicash.pass}")
    private String lumicash_pass;
    @Value("${lumicash.key}")
    private String lumicash_key;
    @Value("${lumicash.partner}")
    private String lumicash_partner;
    @Value("${lumicash.url.get.otp}")
    private String lumicash_url_get_otp;
    @Value("${lumicash.url.link.account}")
    private String lumicash_url_link_account;
    @Value("${lumicash.url.link.payment-1-step}")
    private String lumicash_url_link_payment_1_step;
    @Value("${lumicash.url.link.refund-payment-1-step}")
    private String lumicash_url_link_refund_payment_1_step;
    @Value("${lumicash.url.get.account}")
    private String lumicash_url_get_account;
    @Value("${lumicash.url.check.balance}")
    private String lumicash_url_check_balance;
    @Value("${lumicash.url.check.ministatement}")
    private String lumicash_url_check_ministatement;
    @Value("${lumicash.url.request.payment}")
    private String lumicash_url_request_payment;
    @Value("${lumicash.url.approve.payment}")
    private String lumicash_url_approve_payment;
    @Value("${lumicash.url.get.fee}")
    private String lumicash_url_get_fee;
    @Value("${lumicash.partner.ppp}")
    private String lumicash_partner_ppp;
    @Value("${lumicash.request.type}")
    private String lumicash_request_type;
    @Value("${lumicash.service.code.link}")
    private String lumicash_service_code_link;
    @Value("${lumicash.service.code.pay-1-step}")
    private String lumicash_service_code_pay_1_step;
    @Value("${redis.package.for.you}")
    private String redis_package_for_you;
    @Value("${api.loyalty.account.customer.info}")
    private String api_loyalty_account_customer_info;
    @Value("${api.loyalty.rank.get}")
    private String api_loyalty_rank_get;
    @Value("${api.loyalty.rank.account.rank}")
    private String api_loyalty_rank_account_rank;
    @Value("${api.loyalty.reward.gift}")
    private String api_loyalty_reward_gift;
    @Value("${api.loyalty.point.account.point}")
    private String api_loyalty_point_account_point;
    @Value("${api.loyalty.point.transfer.history}")
    private String api_loyalty_point_transfer_history;
    @Value("${api.loyalty.point.redeem}")
    private String api_loyalty_point_redeem;
    @Value("${api.loyalty.point.redeem.all}")
    private String api_loyalty_point_redeem_all;
    @Value("${loyalty.default.rank}")
    private String loyalty_default_rank;
    @Value("${loyalty.maxpoint.rank}")
    private String loyalty_maxpoint_rank;
    @Value("${api.loyalty.apikey}")
    private String api_loyalty_apikey;
    @Value("${vas.icon.domain}")
    private String vas_icon_domain;
    @Value("${prom.api.key}")
    private String prom_api_key;
    @Value("${prom.api.secret.code}")
    private String prom_api_secret_code;
    @Value("${prom.api.promotion.code}")
    private String prom_api_promotion_code;
    @Value("${prom.api.redeem}")
    private String prom_Api_Redeem;

    @Value("${payment.mps.PublicKeyVT}")
    private String publicKeyVT;
    @Value("${payment.mps.PrivateKeyCP}")
    private String privateKeyCP;
    @Value("${payment.mps.domain}")
    private String mpsDomain;
    @Value("${payment-otp.mps.domain}")
    private String mpsOtpDomain;
    @Value("${payment.mps.PublicKeyCP}")
    private String publicKeyCP;

    @Value("${mps.cp}")
    private String mpsCP;
    @Value("${mps.service}")
    private String mpsService;
    @Value("${mps.package}")
    private String mpsPackage;

    @Value("${lumicash.url.link.payonbehalf}")
    private String lumicashUrlLinkPayonbehalf;
}

