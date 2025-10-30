/**
 * @author hungnq00
 *
 * 2:47:08 PM
 */
package com.ringme.superapp.api.service;

//@Service
public class ScratchcardService {

//	private static final Logger logger = LogManager.getLogger(ScratchcardService.class);
//
//	@Autowired
//	private Configuration config;
//
//	public static CloseableHttpClient INSTANCE;
//	private static boolean useProxy = false;
//	private static String proxyHost = "";
//	private static int proxyPort = 0;
//
//	@Autowired
//	private RSAService rsaService;
//	@Autowired
//	private WebApplicationContext context;
//	private static final String partnerID = "1000000114";
//	private static final String password = "KeengVT092017";
//	public static final String url = "https://203.190.162.241:443/ScratchCardAPI/ScratchCardAPI?wsdl"; // todo:
//
//	@Autowired
//	private UsersBalanceCollection userBalanceCollection;
//
//	private final String PUBLIC_KEY = "MIGeMA0GCSqGSIb3DQEBAQUAA4GMADCBiAKBgF3g82nB1ImzAwSN7JXeOC7wChDA4Nbzun/2B60sB04LCxBt88yRQTK734ugqAJ9cnYYNjwYfzcoTmubiMygsdtoNf1HTmezAL+ppsJxZ/TlfomXz6zUS2HxNUdNcgX0NdHpq5OR9713p6tiq5Z4TdYjja9P7FEG8p4xf8snDEjhAgMBAAE=";
//
//	public static final ThreadLocal<SimpleDateFormat> getFormatYyyyMMddHHmmss = new ThreadLocal<SimpleDateFormat>() {
//		@Override
//		protected SimpleDateFormat initialValue() {
//			return new SimpleDateFormat("yyyyMMddHHmmss");
//		}
//	};
//
//	private static MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
//
//	static {
//		HttpConnectionManagerParams params = connectionManager.getParams();
//		params.setConnectionTimeout(30000);
//		params.setMaxTotalConnections(200);
//		params.setDefaultMaxConnectionsPerHost(100);
//		connectionManager.setParams(params);
//	}
//	@Autowired
//	private RedisService redisService;
//
//	public static void installMyPolicy() throws Exception {
//		// Create a trust manager that does not validate certificate chains
//		TrustManager[] trustAllCerts = new TrustManager[] { new X509TrustManager() {
//			public X509Certificate[] getAcceptedIssuers() {
//				return null;
//			}
//
//			public void checkClientTrusted(X509Certificate[] certs, String authType) {
//				// Trust always
//			}
//
//			public void checkServerTrusted(X509Certificate[] certs, String authType) {
//				// Trust always
//			}
//		} };
//
//		// Install the all-trusting trust manager
//		SSLContext sc = SSLContext.getInstance("SSL");
//		// Create empty HostnameVerifier
//		HostnameVerifier hv = new HostnameVerifier() {
//			public boolean verify(String arg0, SSLSession arg1) {
//				return true;
//			}
//		};
//		sc.init(null, trustAllCerts, new java.security.SecureRandom());
//		HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
//		HttpsURLConnection.setDefaultHostnameVerifier(hv);
//	}
//
//	public ScratchCardRespone scratchcard(String msisdn, String card_serial, String pinCard, String transID,
//			String provider, String serviceName) {
//		String request = getDefaultRequestTemplate(partnerID, password, card_serial, pinCard, transID, provider,
//				serviceName);
//		JsonObject json = new JsonObject();
//		ScratchCardRespone scRespone = new ScratchCardRespone();
//		CloseableHttpResponse response = null;
//		String amount = "";
//		try {
//			logger.info("[SCRATCHCARD_CALL_API_REQUEST]msisdn|" + msisdn + "|card_serial|" + card_serial + "|pinCard|"
//					+ pinCard + "|transID|" + transID + "|provider|" + provider + "|serviceName|" + serviceName);
//			scRespone.setCardSerial(card_serial);
//			scRespone.setPincode(pinCard);
//			scRespone.setTransId(transID);
//
//			HttpPost httpPost = new HttpPost(config.getUrlScratchcard());
//			RequestConfig requestConfig = RequestConfig.custom().setSocketTimeout(120000).build();
//			httpPost.addHeader("Content-Type", "text/xml;charset=UTF-8");
//			httpPost.setConfig(requestConfig);
//			StringEntity requestEntity = new StringEntity(request, "UTF-8");
//			httpPost.setEntity(requestEntity);
//			response = getHttpClient().execute(httpPost);
//
//			String out = EntityUtils.toString(response.getEntity(), "UTF-8");
//			String errorCode = StringUtils.substringsBetween(out, "<errorCode>", "</errorCode>")[0];
//			String errorMessage = StringUtils.substringsBetween(out, "<errorMessage>", "</errorMessage>")[0];
//			if ("00".equals(errorCode)) {
//				amount = StringUtils.substringsBetween(out, "<amount>", "</amount>")[0];
//			}
//			scRespone.setAmount(amount);
//			scRespone.setErrorCode(errorCode);
//			scRespone.setErrorMessage(errorMessage);
//			logger.info("[SCRATCHCARD_CALL_API_RESPONE]msisdn|" + msisdn + "|card_serial|" + card_serial + "|pinCard|"
//					+ pinCard + "|transID|" + transID + "|provider|" + provider + "|serviceName|" + serviceName
//					+ "|out|" + out);
//			return scRespone;
//		} catch (Exception e) {
//			logger.error("[SCRATCHCARD_CALL_API_ERROR]msisdn|" + msisdn + "|card_serial|" + card_serial + "|pinCard|"
//					+ pinCard + "|transID|" + transID + "|provider|" + provider + "|serviceName|" + serviceName
//					+ "|Exception|", e);
//			scRespone.setErrorCode("201");
//			scRespone.setErrorMessage("Có lỗi xảy ra!. Vui lòng thử lại");
//		} finally {
//			if (response != null) {
//				try {
//					response.close();
//				} catch (Exception e) {
//				}
//			}
//		}
//		return scRespone;
//
//	}
//
//	private static String parseData(String out) {
//		try {
//			return StringEscapeUtils.unescapeXml(StringUtils.substringsBetween(out, "<return>", "</return>")[0]);
//		} catch (Exception e) {
//			logger.info("parseData have Exception ", e);
//			return null;
//		}
//	}
//
//	private static String getDefaultRequestTemplate(String partnerID, String password, String card_serial,
//			String pinCard, String transID, String provider, String serviceName) {
//		String sql = "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:api=\"http://api.scratchcard.viettel.com/\">\n"
//				+ "   <soapenv:Header/>\n" + "   <soapenv:Body>\n" + "      <api:topupCard>\n" + "         <parnerID>"
//				+ partnerID + "</parnerID>\n" + "         <passphase>" + password + "</passphase>\n"
//				+ "         <cardSerial>" + card_serial + "</cardSerial>\n" + "         <pinCard>" + pinCard
//				+ "</pinCard>\n" + "         <transId>" + transID + "</transId>\n" + "         <provider>" + provider
//				+ "</provider>\n" + "         <serviceName>" + serviceName + "</serviceName>\n"
//				+ "      </api:topupCard>\n" + "   </soapenv:Body>\n" + "</soapenv:Envelope>";
//		return sql;
//	}
//
//	// todo khong su dung tren moi truong production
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
//	private static CloseableHttpClient getHttpClient() {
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

}
