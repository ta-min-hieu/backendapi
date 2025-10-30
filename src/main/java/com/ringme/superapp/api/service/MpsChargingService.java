/**
 * @author hungnq00
 *
 * 2:47:08 PM
 */
package com.ringme.superapp.api.service;

import com.ringme.superapp.api.dao.mongo.CallOutCollection;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.MultiThreadedHttpConnectionManager;
import org.apache.commons.httpclient.params.HttpConnectionManagerParams;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import java.text.SimpleDateFormat;

//@Service
public class MpsChargingService {

	private static final Logger logger = LogManager.getLogger(MpsChargingService.class);

	@Autowired
	private RedisService redisService;

	@Autowired
	private CallOutCollection callOutCollection;

	public static String MOCHA_TAILETRUYEN = "TAILETRUYEN";
	// test;
	private static String CHARGING_ACTION_REGISTER = "REGISTER";
	public static String CHARGING_DESCRIPTION = "MOCHA_REGISTER";
	public static String CHARGING_SALECODE = "MC";
	private static String CHARSET = "UTF-8";
	private static String TYPE = "text/xml";
	private static String CHARGER_SUCCES = "0";
	private static int mount_sub = 5000;

	private static int addDay = 7;
	private HttpClient httpTransport;
	private SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
	private static MultiThreadedHttpConnectionManager connectionManager = new MultiThreadedHttpConnectionManager();
	static {
		HttpConnectionManagerParams params = connectionManager.getParams();
		params.setConnectionTimeout(30000);
		params.setMaxTotalConnections(200);
		params.setDefaultMaxConnectionsPerHost(100);
		connectionManager.setParams(params);
	}

//	public String callChargingTaiLe(String msisdn, int mount_mule) {
//		String transId = "MOCHA_" + System.currentTimeMillis();
//		return callChargingTaiLe(msisdn, mount_mule, transId, MOCHA_TAILETRUYEN);
//
//	}

//	public List<String> callChargingSub(String msisdn) {
//		String transId = "MOCHA_" + System.currentTimeMillis();
//		int amount = 1;
//		return callChargingSub(msisdn, amount, addDay, "DT", CHARGING_ACTION_REGISTER, MOCHA_WEBTOONNGAY);
//	}
//
//	private String callChargingTaiLe(String msisdn, int amount, String transId, String sub_service) {
//		logger.info("[[[[  CALL CHARGE MSISDN_X:" + msisdn + ", AMOUNT: " + amount + "  ]]]]");
//		msisdn = ReengUtils.convertNumberold2new(msisdn);
//		List<String> chgRes = new ArrayList<String>();
//		String soapReq = "";
//		String soapRes = "";
//		String res = "-1";
//		httpTransport = new HttpClient(MpsChargingService.connectionManager);
//		String requestId = "" + System.currentTimeMillis();
//		String endDate = sdf.format(new Date());
//		String wsdl = config.getUrlVcgw();
//		PostMethod post = new PostMethod(wsdl);
//		String request = sdf.format(new Date());
//		try {
//			String soapAction = "ser:doChargeO";
//			soapReq = buildRequestOutTaiLe(msisdn, amount, transId, sub_service);
//			logger.info("Soap message_request_X:wsdl= " + wsdl + "|" + soapReq + "|" + wsdl);
//			RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//			post.setRequestEntity(entity);
//			post.setRequestHeader("SOAPAction", soapAction);
//			httpTransport.executeMethod(post);
//			String soapResponse = post.getResponseBodyAsString();
//			soapRes = soapResponse;
//			logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" + soapResponse);
//			String returnTag = "return";
//			res = "-1";
//			if (soapResponse != null && soapResponse.contains(returnTag)) {
//				int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//				int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//				soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//				res = soapResponse;
//			}
//		} catch (Exception ex) {
//			if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//				logger.info("CHARGE_TIMEOUT|" + msisdn + "|" + amount);
//
//			}
//			httpTransport = null;
//			logger.info("Exception_callCharging_MPS|" + msisdn, ex);
//			res = "-1";
//		} finally {
//			post.releaseConnection();
//
//		}
//
//		logger.info("CALL_CHARGING_MPS msisdn|" + msisdn + "|result=" + res + "|transId=" + transId);
//		return res;
//	}

//	private List<String> callChargingSub(String msisdn, int amount, int addDay, String cmd, String action,
//			String serviceid) {
//		logger.info("[[[[  CALL CHARGE MSISDN:" + msisdn + ", AMOUNT: " + amount + ", CMD:" + cmd + "  ]]]]");
//		msisdn = ReengUtils.convertNumberold2new(ReengUtils.formatTel2AccountId(msisdn));
//		List<String> chgRes = new ArrayList<String>();
//		String soapReq = "";
//		String soapRes = "";
//		String res = "-1";
//		// String res = "0";
//		SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
//		String requestTime = sdf.format(new Date());
//		String requestId = "" + System.currentTimeMillis();
//		String endDate = "0";
//
//		String wsdl = config.getUrlMpsReg();
//		PostMethod post = new PostMethod(wsdl);
//		try {
//			httpTransport = new HttpClient(MpsChargingService.connectionManager);
//			String soapAction = "";
//			soapReq = buildRequestOutSub(msisdn, amount, addDay, serviceid, action, cmd);
//
//			logger.info(wsdl + "|Soap message request: " + soapReq);
//			RequestEntity entity = new StringRequestEntity(soapReq, TYPE, CHARSET);
//			post.setRequestEntity(entity);
//			post.setRequestHeader("SOAPAction", soapAction);
//
//			httpTransport.executeMethod(post);
//			String soapResponse = post.getResponseBodyAsString();
//			soapRes = soapResponse;
//			logger.info("Soap message response msisdn=" + msisdn + "|soapResponse=" + soapResponse);
//			String returnTag = "return";
//			if (soapResponse != null && soapResponse.contains(returnTag)) {
//				int startReturn = soapResponse.indexOf("<" + returnTag + ">") + returnTag.length() + 2;
//				int endReturn = soapResponse.indexOf("</" + returnTag + ">");
//				soapResponse = soapResponse.substring(startReturn, endReturn).trim();
//				logger.info("Charge result for " + msisdn + " : " + soapResponse);
//				res = soapResponse;
//				String[] splip = soapResponse.split("\\|");
//				if (splip != null && splip.length > 1) {
//					res = splip[0];
//					endDate = splip[1];
//				} else {
//					res = soapResponse;
//				}
//
//			} else {
//				// do nothing here
//			}
//		} catch (Exception ex) {
//			logger.error(ex.getMessage(), ex);
//			if (ex instanceof NoHttpResponseException || ex instanceof SocketTimeoutException) {
//				logger.info("CHARGE_TIMEOUT|" + msisdn + "|" + amount + "|" + cmd + "|" + action + "|" + requestTime
//						+ "|" + requestId);
//				res = "-1";
//			}
//			httpTransport = null;
//		} finally {
//			post.releaseConnection();
//		}
//		String soapReqLog = msisdn + "|" + amount + "|" + cmd + "|" + action + "|" + requestTime;
//		logger.error("|soapReqLog|" + soapReqLog);
//		chgRes.add(res);
//		chgRes.add(endDate);
//		chgRes.add(res);
//		logger.error("|soapReqLog|RESPONT|" + soapReqLog + "|" + new Gson().toJson(chgRes));
//		return chgRes;
//	}
//
//	private String buildRequestOutTaiLe(String msisdn, int amount, String transid, String sub_service) {
//		String xml = "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:ser=\"http://service.viettel.com\">\n"
//				+ "   <soapenv:Header/>\n" + "   <soapenv:Body>\n" + "      <ser:doChargeO>\n"
//				+ "         <ser:transId>" + transid + "</ser:transId>\n"
//				+ "         <ser:sourceReq>MOCHA</ser:sourceReq>\n" + "         <ser:userName>"
//				+ config.getAccountVcgw() + "</ser:userName>\n" + "         <ser:passWord>" + config.getPasswordVcgw()
//				+ "</ser:passWord>\n" + "         <ser:msisdn>" + formatChargeMsisdn(msisdn) + "</ser:msisdn>\n"
//				+ "         <ser:amount>" + amount + "</ser:amount>\n"
//				+ "         <ser:serviceName>DVMEDIA</ser:serviceName>\n"
//				+ "         <ser:providerName>MEDIANOIBO</ser:providerName>\n"
//				+ "         <ser:subCpName></ser:subCpName>\n" + "         <ser:category></ser:category>\n"
//				+ "         <ser:item></ser:item>\n" + "         <ser:requestTime></ser:requestTime>\n"
//				+ "         <ser:command>DOWNLOAD</ser:command>\n" + "         <ser:subService>" + sub_service
//				+ "</ser:subService>\n" + "         <ser:chargeType></ser:chargeType>\n"
//				+ "         <ser:info8></ser:info8>\n" + "         <ser:info9></ser:info9>\n"
//				+ "         <ser:info10></ser:info10>\n" + "         <ser:info11></ser:info11>\n"
//				+ "         <ser:info12></ser:info12>\n" + "      </ser:doChargeO>\n" + "   </soapenv:Body>\n"
//				+ "</soapenv:Envelope>";
//		return xml;
//	}

	// Cut the prefix. ex: 84, 32, 33, 51
//	public String formatChargeMsisdn(String msisdn) {
//		String msisdnPref = "84";
//		if (msisdn.startsWith(msisdnPref)) {
//			return msisdn.substring(msisdnPref.length());
//		} else if (msisdn.startsWith("0")) {
//			return msisdn.substring(1);
//		}
//		return msisdn;
//	}
}
