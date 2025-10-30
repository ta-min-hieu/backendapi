package com.ringme.superapp.api.utils;

public class ReengConstant {
	/************************
	 * CONTACT CONST
	 *************************************/
	public static final int CONTACT_ACTION_SET = 1;
	public static final int CONTACT_ACTION_ADD = 2;
	public static final int CONTACT_ACTION_GET = 3;
	public static final int CONTACT_ACTION_DEL = 4;
	public static final int CONTACT_ACTION_REM_MEM = 4;
	public static final String CONTACTS = "contacts";
	public static final String MSISDN = "msisdn";

	public static final String CONTACT_MSISDN = "cmsisdn";
	public static final String CONTACT_NAME = "cname";
	public static final String CONTACT_STATUS = "status";
	public static final String CONTACT_LAVATAR = "lavatar";
	public static final String CONTACT_LONLINE = "lastOnline";
	public static final String CONTACT_OFFLINE_DURATION = "offDuration";
	public static final String CONTACT_LOFFLINE = "lastOffline";
	public static final String CONTACT_STATE = "state";
	public static final String CONTACT_GENDER = "gender";
	public static final String CONTACT_OPERATOR = "currOperator";
	public static final String CONTACT_DESKTOP = "desktop";
	public static final String CONTACT_PREKEYS = "e2e_prekey";
	public static final String CONTACT_CNAME = "cname";

	/************************
	 * USER CONST
	 ****************************************/
	public static final int USER_ACTIVE = 1;
	public static final int USER_DEACTIVE = 2;
	public static final int USERS_NOT_INSTALL = 0;
	public static final String JSON_USERSUB_DOMAIN = "domain";
	public static final String JSON_USERSUB_DESC = "content";
	public static final String JSON_USERSUB_FILE_DOMAIN = "domain_file";
	public static final String JSON_USERSUB_CHAT_DOMAIN = "domain_msg";

	public static final String TABLE = "users";
	public static final String USER_NAME = "username";
	public static final String NAME = "name";
	public static final String PASS = "password";
	public static final String PASS_EXP = "password_expired";
	public static final String GENDER = "gender";
	public static final String TOKEN = "token";
	public static final String TOKEN_EXP = "token_expired";
	public static final String ACTIVE = "active";
	public static final String STATUS = "status";
	public static final String LAST_AVATAR = "last_avatar";
	public static final String LAST_ONLINE = "last_online";
	public static final String LAST_OFFLINE = "last_offline";
	public static final String BIRTHDAY = "birthday";
	public static final String LAST_SEEN = "last_seen";
	public static final String NOTIFICATION_VIEW = "notification_view";

	public static final String UPLOAD_FILE = "file";
	public static final String UPLOAD_VOICEMAIL = "voicemail";
	public static final String UPLOAD_IMAGE = "image";
	public static final String UPLOAD_SHAREVIDEO = "sharevideo";

	public static final String SMS_OUT_FROM = "from";
	public static final String SMS_OUT_TO = "to";
	public static final String SMS_OUT_CONTENT = "content";
	public static final String SMS_OUT_SRC = "src";

	public static final int USER_REGISTER = 0;

	public static final int USER_STATE_ONLINE = 1;
	public static final int USER_STATE_OFFLINE = 0;

	public static final String JSON_KEY_CODE = "errorCode";
	public static final String JSON_SUCESSFULL_DESC = "OK";

	// user-subscription table
	public static final String USER_SUB_TABLE = "user_subscription";
	public static final String USER_SUB_MSISDN = "users_username";
	public static final String USER_SUB_SUB_ID = "sub_id";
	public static final String USER_SUB_STATUS = "status";
	public static final String USER_SUB_REGISTER_DATE = "sub_register_date";
	public static final String USER_SUB_SUB_END_DATE = "sub_end_date";
	public static final String USER_SUB_FREE_SMS = "free_sms";
	public static final String USER_SUB_FREE_SMS_EXPIRED_DATE = "free_sms_expired_date";
	public static final String USER_SUB_CHARGE_DATE = "charge_date";
	public static final String USER_SUB_CHARGE_STATE = "charge_state";

	public static final int USER_SUB_CHARGE_STATE_SUCCESS = 1;
	public static final int USER_SUB_CHARGE_STATE_FAIL = 2;

	public static final int USER_SUB_STATUS_ON = 1;
	public static final int USER_SUB_STATUS_OFF = 2;
	public static final int USER_SUB_STATUS_PENDING = 3;

	// subscription table
	// sub table
	public static final String SUB_TABLE = "subscription_package";
	public static final String SUB_ID = "id";
	public static final String SUB_ALIAS = "alias";
	public static final String SUB_DESC = "description";
	public static final String SUB_GUIDE = "guide";
	public static final String SUB_FEE = "fee";
	public static final String SUB_DURATION = "duration";// day
	public static final String SUB_DOMAIN = "domain";
	public static final String SUB_FILE_DOMAIN = "file_domain";
	public static final String SUB_CHAT_DOMAIN = "chat_domain";
	public static final String SUB_FREE_SMS = "free_sms";
	public static final String SUB_FREE_SMS_DURATION = "free_sms_duration";
	public static final String SUB_CHARGE_TYPE = "charging_type";
	public static final String SUB_DISABLE_OLD_SUB = "disable_old_sub";
	public static final String SUB_REGISTER_SUCCESSFUL_CONTENT = "successful_content";
	public static final String SUB_REGISTER_FAIL_CONTENT = "fail_content";

	public static final int SCHEDULED_THREADPOOL_SIZE_DEFAULT = 1;

	public static final int GOOGLE_SERVICE_TIMEOUT = 120000;
	public static final int GOOGLE_SERVICE_RETRIES = 5;

	public static final String DATE_ISO_FORMAT = "yyyy-MM-dd'T'HH:mm:ssX";

	public static final String LUCKYWHEEL_PAUSED_MESSAGE = "luckywheel.paused.message";
	public static final String LUCKYWHEEL_USER_NOTFOUND = "luckywheel.user.not.found";
	public static final String LUCKYWHEEL_USER_INFO_SUCCESS = "luckywheel.user.info.success";

	public static final String LUCKYWHEEL_SPIN_SUCCESS = "luckywheel.spin.success";
	public static final String LUCKYWHEEL_SPIN_EXCEEDED = "luckywheel.spin.exceeded";

	public static final String VIETNAM_COUNTRY_CODE = "VN";
	public static final String VIETNAM_LANGUAGE_CODE = "vi";

}
