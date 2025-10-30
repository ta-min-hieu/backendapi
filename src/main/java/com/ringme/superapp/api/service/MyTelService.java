
package com.ringme.superapp.api.service;

//@Service
public class MyTelService {
//	private static final Logger logger = LogManager.getLogger(MyTelService.class);
//
//	@Autowired
//	private RedisService redisService;
//
//	@Autowired
//	private Configuration config;
//	public static CloseableHttpClient INSTANCE;
//	private static boolean useProxy = false;
//	private static String proxyHost = "";
//	private static int proxyPort = 0;
//
//	private static String MERCHANT_CODE = "test2";
//	private static String CLIENT_NAME = "super-app-service";
//	private static String CLIENT_SECRETKEY = "8a5b50ca-1897-4dd7-8016-98fffb205ac0";
//	private static final String HMAC_SHA1_ALGORITHM = "HmacSHA1";
//
//	private static String api_gettocken = "https://id.mytel.com.mm/auth/realms/cim/protocol/openid-connect/token";
//	private static String api_check_userinfo = "https://id.mytel.com.mm/auth/realms/cim/protocol/openid-connect/userinfo";
//	private static String api_register = "/api/data-packs/action/register";
//	private static String api_subscription_postage = "/api/subscription/postage";
//	private static String api_subscription_postage_detail = "/api/subscription/postage-detail";
//	private static String api_subscription_action_recharge = "subscription/action/recharge";
//	private static String api_packs_search = "/api/data-packs/search";
//	private static String api_province_districts = "/api/province/%s/districts";
//	private static String api_store = "/api/provinces/%s/districts/%s/stores";
//	private static String api_provinces = "/api/provinces";
//	private static String api_submit_sms = "/api/sms/action/submit";
//	private static String api_subscription_search = "/api/subscription/search";
//	private static String mytel_domain = "http://103.85.106.197:8000/self-care/v1.0";
//	private static String api_get_subscription = "/api/individual/subscription";
//
//	private static String mytel_apis_domain = "https://apis.mytel.com.mm/csm/v1.0";
//
//	private static int ERROR_CODE_SUCCESS = 200;
//	private static int ERROR_CODE_UNAUTHORIZED = 401;
//	private static int ERROR_CODE_FORBIDDEN = 403;
//	private static int ERROR_CODE_NOT_FOUND = 404;
//
//	private static final String OTP_ERROR_FLAG = "ERR";
//
//	private MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
//	private HttpClient httpclient;
//
//	@Autowired
//	private UserInfoService userInfoService;
//
//	@Autowired
//	private UsersDao userDao;
//
//	@Autowired
//	public UserInfoCollection userInfoCollection;
//
//	@Autowired
//	private ResourceService resource;
//
//	@Autowired
//	private RabbitMqUtils rabbitMqUtils;
//
//	private static final String SALT_KEY = "viettel123";
//	private static final String OTP_KEY = "OTP:";
//	private static final int OTP_EXPIRED = 10;
//
//	@PostConstruct
//	public void init() {
//		HttpConnectionManagerParams params = connectionManager.getParams();
//		params.setConnectionTimeout(10000);
//		params.setMaxTotalConnections(200);
//		params.setDefaultMaxConnectionsPerHost(100);
//		connectionManager.setParams(params);
//		httpclient = new HttpClient(this.connectionManager);
//	}
//
//	/**
//	 * api lay thong tin tai khoan mytel
//	 *
//	 * @param isdn
//	 * @param langugage
//	 * @param subType
//	 * @return
//	 */
//	public String apiSubscriptionSearch(String isdn, String langugage, Integer subType) {
//		String resultString = null;
//		String url = mytel_domain + api_subscription_search;
//		GetMethod getMethod = null;
//		try {
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			java.net.URI uri = new URIBuilder(url)//
//					.addParameter("isdn", formatMsisdnMytel(isdn))//
//					.addParameter("langugage", langugage)//
//					.addParameter("subType", String.valueOf(subType))//
//					.build();
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiSubscriptionSearch(isdn, langugage, subType);
//			}
//			logger.info("[apiSubscriptionSearch ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	/**
//	 * API lấy danh sách cửa hàng
//	 *
//	 * @param isdn
//	 * @return
//	 */
//
//	public String apiProvincesDistrictsStores(String isdn, String provinceId, String districtId) {
//		String resultString = null;
//		String url = mytel_domain + api_store;
//		GetMethod getMethod = null;
//		try {
//			url = String.format(url, provinceId, districtId);
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			java.net.URI uri = new URIBuilder(url)//
//					.addParameter("districtId", districtId)//
//					.addParameter("provinceId", provinceId)//
//					.build();
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiProvincesDistrictsStores(isdn, provinceId, districtId);
//			}
//
//			logger.info("[apiProvincesDistricts ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	/**
//	 * api lay danh sach tinh
//	 *
//	 * @param isdn
//	 * @return
//	 */
//
//	public String apiProvinces(String isdn) {
//		String resultString = null;
//		String url = mytel_domain + api_provinces;
//		GetMethod getMethod = null;
//		try {
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			java.net.URI uri = new URIBuilder(url).build();
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiProvinces(isdn);
//			}
//			logger.info("[provinces ]  Response: " + response + "|response=" + response);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	public String apiProvinceDistricts(String isdn, String provinceId) {
//		String resultString = null;
//		GetMethod getMethod = null;
//		String url = mytel_domain + api_province_districts;
//		try {
//			url = String.format(url, provinceId);
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			java.net.URI uri = new URIBuilder(url).addParameter("provinceId", provinceId).build();
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiProvinceDistricts(isdn, provinceId);
//			}
//
//			logger.info("[apiProvinceDistricts ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	public String apiDataPacksSearch(String msisdn, String language) {
//		String resultString = null;
//		GetMethod getMethod = null;
//		String url = mytel_domain + api_province_districts;
//		try {
//			java.net.URI uri = new URIBuilder(url).addParameter("isdn", formatMsisdnMytel(msisdn))//
//					.addParameter("language", language)//
//					.build();
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiDataPacksSearch(msisdn, language);
//			}
//			logger.info("[apiDataPacksSearch ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	public String dataPacksActionRegister(String isdn, String actionType, String language, String serviceCode) {
//		String resultString = null;
//		BufferedInputStream bis = null;
//		DataInputStream dis = null;
//		String url = mytel_domain + api_register;
//		try {
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			PostMethod postMethod = new PostMethod(url);
//			postMethod.setRequestHeader("Content-Type", "application/json");
//			postMethod.setRequestHeader("Authorization", authHeader);
//			postMethod.setRequestHeader("cache-control", "no-cache");
//			postMethod.addParameter("isdn", formatMsisdnMytel(isdn));
//			postMethod.addParameter("actionType", actionType);
//			postMethod.addParameter("language", language);
//			postMethod.addParameter("serviceCode", serviceCode);
//			httpclient.executeMethod(postMethod);
//			bis = new BufferedInputStream(postMethod.getResponseBodyAsStream());
//			dis = new DataInputStream(bis);
//			StringBuffer res = new StringBuffer();
//			while (dis.available() != 0) {
//				res.append(dis.readLine());
//			}
//			String response = res.toString();
//			int statusCode = postMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				dataPacksActionRegister(isdn, actionType, language, serviceCode);
//			}
//			logger.info("[dataPacksActionRegister ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		} finally {
//			try {
//				if (dis != null) {
//					dis.close();
//				}
//				if (bis != null) {
//					bis.close();
//				}
//			} catch (Exception e) {
//				logger.info(e);
//			}
//		}
//		return resultString;
//	}
//
//	public String apiSubscriptionPostage(String isdn, String language, Long endDate, Long startDate, Integer subType,
//			String type) {
//
//		String resultString = null;
//		GetMethod getMethod = null;
//		String url = mytel_domain + api_subscription_postage;
//		try {
//			java.net.URI uri = new URIBuilder(url).addParameter("isdn", formatMsisdnMytel(isdn))//
//					.addParameter("language", language).addParameter("endDate", String.valueOf(endDate))
//					.addParameter("startDate", String.valueOf(endDate)).addParameter("subType", String.valueOf(subType))
//					.addParameter("type", type).build();
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiSubscriptionPostage(isdn, language, endDate, startDate, subType, type);
//			}
//			logger.info("[apiSubscriptionPostage ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	public String apiSubscriptioPostageDetail(String isdn, String language, Long endDate, Long startDate,
//			Integer subType, Integer limit, Integer offset, Integer postType, String sort) {
//
//		String resultString = null;
//		GetMethod getMethod = null;
//		String url = mytel_domain + api_subscription_postage_detail;
//		try {
//			java.net.URI uri = new URIBuilder(url).addParameter("isdn", formatMsisdnMytel(isdn))//
//					.addParameter("language", language).addParameter("endDate", String.valueOf(endDate))
//					.addParameter("startDate", String.valueOf(endDate)).addParameter("subType", String.valueOf(subType))
//					.addParameter("limit", String.valueOf(limit)).addParameter("offset", String.valueOf(offset))
//					.addParameter("sort", String.valueOf(offset)).addParameter("postType", String.valueOf(postType))
//					.build();
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			getMethod = new GetMethod(uri.toString());
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			String response = getMethod.getResponseBodyAsString();
//			int statusCode = getMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				apiSubscriptioPostageDetail(isdn, language, endDate, startDate, subType, limit, offset, postType, sort);
//			}
//			logger.info("[apiSubscriptioPostageDetail ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		}
//		return resultString;
//	}
//
//	public String subscriptionActionRecharge(String isdn, String desIsdn, String language, String serial) {
//		String resultString = null;
//		BufferedInputStream bis = null;
//		DataInputStream dis = null;
//		String url = mytel_domain + api_subscription_action_recharge;
//		try {
//			String tocken = getAccessToken();
//			byte[] encodedAuth = Base64.encodeBase64(tocken.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "bearer " + new String(encodedAuth);
//			PostMethod postMethod = new PostMethod(url);
//			postMethod.setRequestHeader("Content-Type", "application/json");
//			postMethod.setRequestHeader("Authorization", authHeader);
//			postMethod.setRequestHeader("cache-control", "no-cache");
//			postMethod.addParameter("isdn", formatMsisdnMytel(isdn));
//			postMethod.addParameter("desIsdn", desIsdn);
//			postMethod.addParameter("language", language);
//			postMethod.addParameter("serial", serial);
//			httpclient.executeMethod(postMethod);
//			bis = new BufferedInputStream(postMethod.getResponseBodyAsStream());
//			dis = new DataInputStream(bis);
//			StringBuffer res = new StringBuffer();
//			while (dis.available() != 0) {
//				res.append(dis.readLine());
//			}
//			String response = res.toString();
//			int statusCode = postMethod.getStatusCode();
//			if (statusCode == ERROR_CODE_UNAUTHORIZED) { // gap 404 thi call lai
//				deleteAccessToken();
//				subscriptionActionRecharge(isdn, desIsdn, language, serial);
//			}
//			logger.info("[subscriptionActionRecharge ]  Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		} finally {
//			try {
//				if (dis != null) {
//					dis.close();
//				}
//				if (bis != null) {
//					bis.close();
//				}
//			} catch (Exception e) {
//				logger.info(e);
//			}
//		}
//		return resultString;
//	}
//
//	private String formatMsisdnMytel(String msisdn) {
//		if (msisdn.startsWith("+95")) {
//			return msisdn.substring(3);
//		}
//		return msisdn;
//	}
//
//	private void deleteAccessToken() {
//		String key = "mytel:acc:token";
//		redisService.getRedisUICluster().delete(key);
//	}
//
//	private String getAccessToken() {
//		String key = "mytel:acc:token";
//		String access_token = null;
//		try {
//			access_token = (String) redisService.getRedisUICluster().opsForHash().get(key, "access_token");
//			if (StringUtils.isEmpty(access_token)) {
//				String mes = getToken();
//				ObjectMapper mapper = new ObjectMapper();
//				Map<String, Object> mapObject = mapper.readValue(mes, new TypeReference<Map<String, Object>>() {
//				});
//				access_token = (String) mapObject.get("access_token");
//				if (!StringUtils.isEmpty(access_token)) {
//					redisService.getRedisUICluster().opsForHash().put(key, "access_token", access_token);
//					redisService.getRedisUICluster().expire(key, 1, TimeUnit.HOURS);
//				}
//			}
//		} catch (Exception e) {
//			logger.error(e);
//		}
//		return access_token;
//	}
//
//	public String getToken() {
//		String resultString = null;
//		BufferedInputStream bis = null;
//		DataInputStream dis = null;
//		try {
//			String auth = CLIENT_NAME + ":" + CLIENT_SECRETKEY;
//			byte[] encodedAuth = Base64.encodeBase64(auth.getBytes(StandardCharsets.ISO_8859_1));
//			String authHeader = "Basic " + new String(encodedAuth);
//			logger.info("[getToken ]   authHeader: " + authHeader);
//			PostMethod postMethod = new PostMethod(api_gettocken);
//			postMethod.setRequestHeader("Content-Type", "application/x-www-form-urlencoded");
//			postMethod.setRequestHeader("Authorization", authHeader);
//			postMethod.setRequestHeader("cache-control", "no-cache");
//			postMethod.setParameter("grant_type", "client_credentials");
//			httpclient.executeMethod(postMethod);
//			bis = new BufferedInputStream(postMethod.getResponseBodyAsStream());
//			dis = new DataInputStream(bis);
//			StringBuffer res = new StringBuffer();
//			while (dis.available() != 0) {
//				res.append(dis.readLine());
//			}
//
//			String response = res.toString();
//			int statusCode = postMethod.getStatusCode();
//			logger.info("[getToken ]   Response: " + response + "|statusCode=" + statusCode);
//			resultString = response;
//		} catch (Exception ex) {
//			logger.info(ex);
//			resultString = ReengCode.ERROR_INTERNAL.getJsonObj().toString();
//		} finally {
//			try {
//				if (dis != null) {
//					dis.close();
//				}
//				if (bis != null) {
//					bis.close();
//				}
//			} catch (Exception e) {
//				logger.info(e);
//			}
//		}
//		return resultString;
//	}
//
//	static SSLContext getSslContextAll() {
//		try {
//			TrustManager[] trustAllCerts = new TrustManager[] { new X509TrustManager() {
//				public X509Certificate[] getAcceptedIssuers() {
//					return null;
//				}
//
//				public void checkClientTrusted(X509Certificate[] certs, String authType) {
//				}
//
//				public void checkServerTrusted(X509Certificate[] certs, String authType) {
//				}
//			} };
//			SSLContext sc = SSLContext.getInstance("SSL");
//			// no keystore
//			sc.init(null, trustAllCerts, new java.security.SecureRandom());
//			return sc;
//		} catch (Exception e) {
//			logger.info("getSslContextAll have Exception ", e);
//			return null;
//		}
//	}
//
//	private static CloseableHttpClient getHttpClient(String url) {
//		try {
//			if (INSTANCE == null) {
//				// host
//				HttpHost host = new HttpHost(url, 443);
//				Registry<ConnectionSocketFactory> socketFactoryRegistry = RegistryBuilder
//						.<ConnectionSocketFactory>create()
//						.register("https", new SSLConnectionSocketFactory(getSslContextAll(), getHostNameVerifierAll()))
//						.build();
//				PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager(socketFactoryRegistry);
//				cm.setMaxTotal(200);
//				cm.setDefaultMaxPerRoute(20);
//				cm.setMaxPerRoute(new HttpRoute(host), 50);
//				HttpClientBuilder builder = HttpClients.custom().setConnectionManager(cm);
//				if (useProxy) {
//					builder.setProxy(new HttpHost(proxyHost, proxyPort));
//				}
//				return builder.build();
//			} else {
//				return INSTANCE;
//			}
//		} catch (Exception e) {
//			logger.info("getHttpClient have Exception ", e);
//			return null;
//		}
//	}
//
//	// todo khong su dung tren moi truong production
//	private static X509HostnameVerifier getHostNameVerifierAll() {
//		return new X509HostnameVerifier() {
//			public boolean verify(String s, SSLSession sslSession) {
//				return true;
//			}
//
//			public void verify(String s, SSLSocket sslSocket) throws IOException {
//			}
//
//			public void verify(String s, X509Certificate x509Certificate) throws SSLException {
//			}
//
//			public void verify(String s, String[] strings, String[] strings1) throws SSLException {
//			}
//		};
//	}
//
//	public String checkTokenAuth(String msisdn, String token, String clientType, String revision, String deviceName,
//			String appVersion, String osVersion, String countryCode) {
//		boolean isMyanmarNumber = ReengUtils.isMyanmarNumber(msisdn);
//		if (!isMyanmarNumber) {
//			logger.warn("Myanmar number invalidate: " + msisdn);
//			return ReengCode.BAD_REQUEST_ERROR.getOtpJsonObj().toString();
//		}
//		boolean tokenValid = getSubscription(msisdn, token);
//		if (!tokenValid) {
//			return ReengCode.NOT_AUTHORIZED.getOtpJsonObj().toString();
//		} else {
//			return createOTPIfLoginByOpenID(msisdn, clientType, revision, deviceName, appVersion, osVersion,
//					countryCode);
//		}
//	}
//
//	private boolean checkTokenValid(String msisdn, String token) {
//		try {
//			String authHeader = "Bearer " + new String(token);
//			GetMethod getMethod = new GetMethod(api_check_userinfo);
//			getMethod.getParams().setContentCharset("UTF-8");
//			getMethod.setRequestHeader("Connection", "close");
//			getMethod.setRequestHeader("Authorization", authHeader);
//			httpclient.executeMethod(getMethod);
//			int statusCode = getMethod.getStatusCode();
//			return (statusCode == ERROR_CODE_SUCCESS);
//		} catch (Exception e) {
//			logger.error("checkTokenValid error: " + msisdn + ", token: " + token, e);
//		}
//		return false;
//	}
//
//	/**
//	 * @param msisdn
//	 * @param token
//	 * @return
//	 */
//	/**
//	 * @param msisdn
//	 * @param token
//	 * @return
//	 */
//	// private boolean getSubscription(String msisdn, String token) {
//	// try {
//	// String url = mytel_apis_domain + api_get_subscription;
//	// java.net.URI uri = new URIBuilder(url)//
//	// .addParameter("limit", String.valueOf(10))//
//	// .addParameter("offset", String.valueOf(0))//
//	// .build();
//	// String authHeader = "Bearer " + new String(token);
//	// GetMethod getMethod = new GetMethod(uri.toString());
//	// getMethod.getParams().setContentCharset("UTF-8");
//	// getMethod.setRequestHeader("Connection", "close");
//	// getMethod.setRequestHeader("Authorization", authHeader);
//	// getHttpClient(uri.toString()).execute(getMethod);
//	// int statusCode = getMethod.getStatusCode();
//	// if (statusCode == ERROR_CODE_SUCCESS) {
//	// String json = getMethod.getResponseBodyAsString();
//	// return verifyIsdn(msisdn, json);
//	// } else {
//	// logger.warn("verify token failed, code: " + statusCode + ", msisdn: " +
//	// msisdn + ", token: " + token);
//	// }
//	// logger.info("getSubscription msisdn=" + msisdn + "|url=" +
//	// uri.toString());
//	// } catch (Exception e) {
//	// logger.error("getSubscription error: " + msisdn + ", token: " + token,
//	// e);
//	// }
//	// return false;
//	// }
//
//	private boolean getSubscription(String msisdn, String token) {
//		CloseableHttpResponse response = null;
//		try {
//
//			String url = mytel_apis_domain + api_get_subscription;
//			java.net.URI uri = new URIBuilder(url)//
//					.addParameter("limit", String.valueOf(10))//
//					.addParameter("offset", String.valueOf(0))//
//					.build();
//			String authHeader = "Bearer " + new String(token);
//			HttpGet post = new HttpGet(uri.toString());
//			post.setHeader("Content-Type", "application/json");
//			post.setHeader("Connection", "close");
//			post.setHeader("Authorization", authHeader);
//			System.setProperty("https.protocols", "TLSv1,TLSv1.1,TLSv1.2");
//
//			response = getHttpClient(uri.toString()).execute(post);
//			String json = EntityUtils.toString(response.getEntity(), "UTF-8");
//			/// logger.info("getSubscription msisdn=" + msisdn + "|url=" +
//			/// uri.toString() + "|=" + json);
//			if (json != null) {
//				return verifyIsdn(msisdn, json);
//			} else {
//				logger.warn("verify token failed, code: " + json + ", msisdn: " + msisdn + ", token: " + token);
//			}
//
//		} catch (Exception e) {
//			logger.error("getSubscription error: " + msisdn + ", token: " + token, e);
//		}
//		return false;
//	}
//
//	private boolean verifyIsdn(String msisdn, String json) {
//		String inputIsdn = msisdn.replaceFirst("^\\+", "");
//		JsonObject jsonObject = new JsonParser().parse(json).getAsJsonObject();
//		JsonObject resultObj = jsonObject.getAsJsonObject("result");
//		String failedReason = "";
//		if (resultObj != null) {
//			JsonArray contentArr = resultObj.getAsJsonArray("content");
//			if (contentArr != null) {
//				int size = contentArr.size();
//				JsonObject elm = null;
//				for (int i = 0; i < size; i++) {
//					elm = (JsonObject) contentArr.get(i);
//					if (elm != null) {
//						String isdn = elm.get("isdn").getAsString();
//						if (StringUtils.isNotEmpty(isdn) && inputIsdn.equals(isdn)) {
//							logger.warn("verify token success, msisdn: " + msisdn + ", json: " + json);
//							return true;
//						}
//					}
//				}
//
//				failedReason = "compare isdn diff";
//
//			} else {
//				failedReason = "json element (content) not found";
//			}
//		} else {
//			failedReason = "json element (result) not found";
//		}
//		logger.warn("verify token success, but phone number failed: " + msisdn + ", json: " + json + ", reason: "
//				+ failedReason);
//		return false;
//	}
//
//	private String createOTPIfLoginByOpenID(String username, String clientType, String revision, String deviceName,
//			String appVersion, String osVersion, String countryCode) {
//		try {
//			/* STEP 1: CHECK BLOCK */
//			if (isBlackList(username)) {
//				logger.warn("[createOTPIfLoginByOpenID] msisdn " + username + " is block");
//				return ReengCode.ERROR_BLOCKED_ACCESS.getOtpJsonObj().toString();
//			}
//
//			String code = ReengUtils.genCode(100000, 999999);
//			Date codeExp = new Date(System.currentTimeMillis() + 1000 * ReengConfig.CODE_EXP_TIME_S);
//
//			/* STEP 2: CHECK EXISTS */
//			boolean existed = userDao.checkExistedUser(username);
//			// update DB
//			String uuid = ReengUtils.encryptMD5(username + ReengUtils.encryptMD5(SALT_KEY));
//			String otpKey = OTP_KEY + username;
//			if (existed) {
//				String otpCached = (String) redisService.getRedis69_114_6379_db3().opsForHash().get(otpKey, "code");
//				if (StringUtils.isNotEmpty(otpCached)) {
//					code = otpCached;
//				}
//
//				if (!userDao.updateOTP4User(username, code, codeExp, false)) {
//					return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//				}
//				userInfoCollection.updateOtpOfUser(username, code, codeExp, false);
//				redisService.getRedis69_114_6379_db3().opsForHash().put(otpKey, "code", code);
//				redisService.getRedis69_114_6379_db3().expire(otpKey, OTP_EXPIRED, TimeUnit.MINUTES);
//			} else {
//				Date now = new Date();
//				User user = new User(username);
//				user.setActive(ReengConstant.USER_REGISTER);// 0
//				user.setPassword(code);
//				user.setPassword_expired(codeExp);
//				user.setClient_type(clientType);
//				user.setRevision(revision);
//				user.setDeviceName(deviceName);
//				user.setApp_version(appVersion);
//				user.setOs_version(osVersion);
//				user.setStatus(createDefaultStatus(countryCode));
//				user.setGender(0);
//
//				user.setCountryCode(countryCode);
//				user.setUuid(uuid);
//				user.setLast_login(now);
//				user.setCreated_at(now);
//
//				if (!userDao.insertNewUserV23(user)) {
//					return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//				}
//
//				userInfoCollection.save(user);
//				redisService.getRedis69_114_6379_db3().opsForHash().put(otpKey, "code", code);
//				redisService.getRedis69_114_6379_db3().expire(otpKey, OTP_EXPIRED, TimeUnit.MINUTES);
//			}
//
//			JsonArray subArray = userDao.getJsonUserSubscription_v22(username, countryCode, clientType,
//					ReengUtils.stringToInt(revision, 0));
//			sendOaHelpToMobiXiaomi(username, deviceName, "my", countryCode);
//
//			JsonObject obj = ReengCode.SUCCESSFUL.getOtpJsonObj();
//			obj.addProperty("msisdn", username);
//			obj.add("subscription_package", subArray);
//			obj.addProperty("uuid", uuid);
//			obj.addProperty("ssl", "1");
//			obj.addProperty("mocha_install", existed);
//			obj.addProperty("otp", code);
//			return obj.toString();
//		} catch (Exception e) {
//			logger.error("|createOTPIfLoginByOpenID|Exception|" + username, e);
//			return ReengCode.ERROR_INTERNAL.getOtpJsonString();
//		}
//
//	}
//
//	private void sendOaHelpToMobiXiaomi(String msisdn, String deviceName, String language, String countryCode) {
//		if ("MM".equalsIgnoreCase(countryCode)) {
//			if (checkMobiXiaomi(deviceName)) {
//				sendOA(msisdn, language);
//			}
//		}
//	}
//
//	// check dt Xiaomi ban OA help
//	private boolean checkMobiXiaomi(String deviceName) {
//		try {
//			if (StringUtils.isEmpty(deviceName)) {
//				return false;
//			}
//			return deviceName.toLowerCase().contains("xiaomi".toLowerCase());
//		} catch (Exception e) {
//			logger.error(e);
//		}
//		return false;
//	}
//
//	private void sendOA(String msisdn, String language) {
//		String content = resource.getMessage("xiaomi.guide.text", language);
//		String label = resource.getMessage("xiaomi.guide.label", language);
//		String deeplink = resource.getMessage("xiaomi.guide.deeplink", language);
//		String message = buildDeepLinkMyId(msisdn, content, label, deeplink);
//		rabbitMqUtils.sendMessage2Queue139(config.getOfficalQueueName(), message);
//	}
//
//	public static String buildDeepLinkMyId(String user, String body, String label, String deepLink) {
//		DeeplinkXmppMessage deeplinkXmpp = new DeeplinkXmppMessage();
//		deeplinkXmpp.setFrom("MyID", "offical.reeng", "reeng");
//		deeplinkXmpp.setTo(user, "reeng", "reeng");
//		deeplinkXmpp.setType("offical");
//		deeplinkXmpp.setSubtype("deeplink");
//		deeplinkXmpp.setNoStore(false);
//		deeplinkXmpp.setNotifiable(false);
//		deeplinkXmpp.setName("MyID");
//		deeplinkXmpp.setOfficalName("MyID");
//		deeplinkXmpp.setAvatar("http://hlvip2.kakoak.tls.tl/glfsmedia/tailieupdt/2019/mytelplus.jpg");
//		deeplinkXmpp.setBody(body);
//		deeplinkXmpp.setDeeplinkLeftButton(new ActionButton(label, deepLink));
//		return deeplinkXmpp.toString();
//	}
//
//	private boolean isBlackList(String msisdn) {
//		// bo key BLSYSTEM chuyen sang check active=4 blocksystem;
//		User user = userInfoService.getUserProfile(msisdn);
//		if (user == null) {
//			return false;
//		}
//		if (user.getActive() == null) {
//			return false;
//		}
//		logger.info("checkBlackList msisdn=" + msisdn + "|active=" + user.getActive());
//		return 4 == user.getActive().intValue();
//	}
//
//	private String createDefaultStatus(String countryCode) {
//		if ("vn".equalsIgnoreCase(countryCode)) {
//			return randomStatus("vi", "VN"); // viet nam
//		} else {
//			// default quoc te: english
//			if ("fr".equalsIgnoreCase(countryCode) || "ht".equalsIgnoreCase(countryCode)) {
//				return randomStatus("fr", "VN"); // viet nam
//			} else if ("tl".equalsIgnoreCase(countryCode) || "tls".equalsIgnoreCase(countryCode)) {
//				return randomStatus("tl", "VN"); // viet nam
//			} else if ("mm".equalsIgnoreCase(countryCode)) {
//				return randomStatus("my", "VN"); // mytel
//			} else {
//				return randomStatus("en", "VN"); // viet nam
//			}
//		}
//
//	}
//
//	private String randomStatus(String language, String countryCode) {
//		int size = config.getStatusNum();
//		Random number = new Random();
//		int random = number.nextInt(size);
//		String status = resource.getMessage(IKey.status + random, language, countryCode);
//		return status;
//	}
}
