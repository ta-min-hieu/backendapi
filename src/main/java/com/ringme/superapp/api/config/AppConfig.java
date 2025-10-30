package com.ringme.superapp.api.config;

import lombok.Data;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import javax.servlet.http.HttpServletRequest;
import java.util.Locale;

@Configuration
@Data
@Log4j2
public class AppConfig extends AcceptHeaderLocaleResolver {

    @Value("${superapp.kafka.broker}")
    private String kafkaBrokers;

    @Value("${rabbitmq.queue.backend2client}")
    private String backEnd2ClientQueue;

    @Value("${superapp.content.sms.otp}")
    private String tmOtpSMSContent;

    @Value("${rabbitmq.queue.sms-otp}")
    private String OTPQueue;
    @Value("${rabbitmq.queue.invite-sms}")
    private String inviteSMSQueue;
    @Value("${rabbitmq.queue.change-info}")
    private String changeInfoQueue;
    @Value("${rabbitmq.queue.log-last-seen}")
    private String logLastSeenQueue;
    @Value("${rabbitmq.queue.add-balance-call}")
    private String addCallBalanceQueue;
    @Value("$rabbitmq.queue.bc-update-cache}")
    private String bcUpdateQueue;
    @Value("${rabbitmq.queue.lw_add_turn}")
    private String lwAddTurnQueue;
    @Value("${rabbitmq.queue.lucky-wheel}")
    private String luckyWheelQueue;
    @Value("${rabbitmq.queue.lucky-wheel-log}")
    private String luckyWheelLogQueue;
    @Value("${rabbitmq.queue.invite}")
    private String inviteQueue;
    @Value("${OTP_TIMEOUT}")
    private String _OTP_TIMEOUT;
    @Value("${OTP_REMAIN}")
    private String _OTP_REMAIN;
    @Value(("${list.msisdn.4test}"))
    private String lstMsisdn4Test;

    @Value("${API_AUTHEN_KEY}")
    public String getAPI_KEY;
    @Value("${CHECK_ADD_TURN}")
    public String getCHECK_ADD_TURN;
    @Value("${delete.videos.url}")
    public String delete_videos_url;
    @Value("${queue.remove.account}")
    public String queue_remove_account;
    @Value("${api.remove.file.message}")
    public String api_remove_file_message;
    @Value("${remove.file.message.source}")
    public String remove_file_message_source;
    @Value("${domain.game.html5}")
    public String domain_game_html5;
    @Value("${domain.game.html5.media}")
    public String domain_game_html5_media;

    @Value("${domain.cdn.service}")
    public String cdnDomainUrl;

    @Value("${domain.storage.service}")
    public String storageDomainUrl;

    @Value("${domain.routing.service}")
    public String domain_routing;
    @Value("${media.root.path}")
    private String mediaRootPath;
    @Value("${user.upload.relative.path}")
    private String userUploadRelativePath;
    @Value("${group-avatar.relative.path}")
    private String groupAvatarRelativePath;
//    @Value("${cdn.domain.url}")
//    private String cdnDomainUrl;
//    @Value("${app.file.upload.domain.group}")
//    private String fileUploadDomainGroup;

    @Value("${sec.sha.key}")
    private String secSHAKey;
    @Value("${sec.payment.key}")
    private String secPaymentKey;
    @Value("${avatar.relative.path}")
    private String userAvatarRelativePath;
//    @Value("${avatar.uri.path}")
//    private String avatarUriPath;
    @Value("${avatar-cache.relative.path}")
    private String userCachedAvatarRelativePath;

    @Value("${story.media.relative.path}")
    private String storyFileRelativePath;

    @Value("${ringme.microservices.recall-msg}")
    private String recallServiceUrl;

    @Value("${server.name}")
    private String serverName;

    // BEGIN STORY SECTION CONFIG
    @Value("${ftp.server}")
    private String ftpServer;
    @Value("${ftp.port}")
    private String ftpPort;
    @Value("${ftp.username}")
    private String ftpUsername;
    @Value("${ftp.password}")
    private String ftpPassword;
    @Value("${ftp.local-dir-path}")
    private String localDirPath;
    @Value("${ftp.remote-dir-path}")
    private String remoteDirPath;
    @Value("${server.name.number}")
    private String serverNameNumber;
    // END STORY SECTION CONFIG

    @Value("${maxSizeFile}")
    private String maxSizeFile;

    @Value("${message-backup.relative.path}")
    private String messageBackupRelativePath;


    @Value("${hbase.zookeeper.znode.parent}")
    private String hbaseZNodeName;
    @Value("${hbase.zookeeper.quorum}")
    private String hbaseQuorum;
    @Value("${hbase.namespace}")
    private String hbaseNamespace;
    @Value("${hbase.table.contacts}")
    private String hbaseContactTableName;
    @Value("${smsout.privatekey.filepath}")
    private String smsPrivateKeyPath;

    @Value("${config.support.language}")
    private String supportLanguage;

    @Value("${config.support.contryCode}")
    private String supportContryCode;

    @Value("${sticker.support.countryCode}")
    private String stickerCountryCode;

    @Value("${statusDefault}")
    private String statusDefault;

    @Value("${mnp.enable}")
    private String enableMNP;

    @Value("${rabbitmq.queue.sms-out}")
    private String smsoutQueueName;

    @Value("${rabbitmq.queue.new-user}")
    private String queueNewUser;

    @Value("${startTimeCommunication}")
    private String startTimeCommunication;

    @Value("${endTimeCommunication}")
    private String endTimeCommunication;

    @Value("${sticker.root-path}")
    private String stickerRootPath;
    @Value("${sticker.prefix-relative-path}")
    private String stickerPrefixRelativePath;
    @Value("${sticker.store.name}")
    private String stickerStoreName;

    @Value("${sticker.store.avatar}")
    private String stickerStoreAvatar;

    @Value("${sticker.store.icon}")
    private String stickerStoreIcon;

    @Value("${geolite2.country.path}")
    private String geolite2CountryPath;

    @Value("${superapp.queue.App2SMS}")
    private String kakoak2SMS;

    @Value("${domain.xmpp}")
    private String domainXMPP;

    @Value("${domain.api}")
    private String domainAPI;

    @Value("${ringme.microservices.user-info}")
    private String userInfoServiceUrl;

    @Value("${ringme.microservices.user-info.update-active-token}")
    private String userInfoServiceUrlUpdateActiveToken;

    @Value("${ringme.microservices.user-info.update-increase-active-count}")
    private String userInfoServiceUrlUpdateIncreaseActiveCount;

    @Value("${ringme.microservices.user-info-lumicare}")
    private String userInfoLumicareServiceUrl;

    @Value("${ringme.microservices.clear-cache.user-info}")
    private String clearCacheUserInfoServiceUrl;

    @Value("${ringme.microservices.clear-cache.user-info-lumicare}")
    private String clearCacheUserInfoLumicareServiceUrl;

    @Value("${ringme.microservices.update-name-birthday-gender.user-info}")
    private String updateNameBirthdayGenderServiceUrl;
    @Value("${ringme.microservices.user-update-avatar}")
    private String updateAvatarInfoServiceUrl;
    @Value("${superapp.jwt.secret.key}")
    private String jwtSecretKey;

    @Value("${superapp.jwt.expire.duration}")
    public int jwtExpireDuration;


    @Value("${lucky.spin.icon}")
    private String luckySpinIcon;
    @Value("${default.birthday}")
    private String defaultBirthday;
    @Value("${log.kpi.queue}")
    private String logKpiQueue;
    @Value("${log.kpi.reg.vas.telco}")
    private String logRegVasTelco;
    @Value("${log.register.package.exchange}")
    private String logRegisterPackageExchange;
    @Value("${log.register.package.queue}")
    private String logRegisterPackageQueue;
    @Value("${log.register.package.mission}")
    private String logRegisterPackageMission;

    @Value("${domain.context-path}")
    private String domainAndContextPath;

    public boolean isEnableMNP() {
        return Boolean.parseBoolean(enableMNP);
    }

    @Bean("messageSource")
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages/message");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }
    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getHeader("Accept-Language");
        if ("vn".equalsIgnoreCase(lang)) {
            return new Locale("vn");
        }
        return new Locale("en");
    }
    @Value("${lumitel.partner.token}")
    private String lumitelPartnerToken;
    @Value("${lumitel.partner.id}")
    private String lumitelPartnerId;
    @Value("${ringme.partner.token}")
    private String ringmePartnerToken;
    @Value("${ringme.partner.id}")
    private String ringmePartnerId;
    @Value("${lucky.spin.miniapp.id.app}")
    private String luckySpinMiniAppIdApp;
    @Value("${lucky.spin.miniapp.id.web}")
    private String luckySpinMiniAppIdWeb;
    @Value("${superapp.get-payment-url}")
    private String superappGetPaymentUrl;
    @Value("${superapp.endpoint.pay-reward-lumicash}")
    private String superappEndpointPayRewardLumicash;

    @Value("${config.domain-msg}")
    private String domainMsg;
    @Value("${config.call}")
    private int call;
    @Value("${config.callout}")
    private int callout;
    @Value("${config.ssl}")
    private int ssl;
}
