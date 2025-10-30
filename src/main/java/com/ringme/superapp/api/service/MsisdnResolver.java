package com.ringme.superapp.api.service;

import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.conn.routing.HttpRoute;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;

public class MsisdnResolver {
	private static final Logger logger = LogManager.getLogger(MsisdnResolver.class);
	private String sUsername;
	private String sPassword;
	private String sUrl;
	private String sWsdl;

	private int connectTimeout = 30 * 1000;

	private CloseableHttpClient httpClient;
	private RequestConfig requestConfig;
	private DocumentBuilder db;

	static private String PARAM_PASSWORD = "@password@";
	static private String PARAM_USERNAME = "@username@";
	static private String PARAM_IP = "@ip@";

	public void init() {
		PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager();
		cm.setMaxTotal(200);
		cm.setDefaultMaxPerRoute(20);
		HttpHost host = new HttpHost(getServerHost(sUrl), 8080);
		cm.setMaxPerRoute(new HttpRoute(host), 5);

		httpClient = HttpClients.custom().setConnectionManager(cm).build();
		requestConfig = RequestConfig.custom().setConnectionRequestTimeout(connectTimeout).build();
		DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
		try {
			db = dbf.newDocumentBuilder();
		} catch (ParserConfigurationException ex) {
			logger.error(ex);
		}
		sWsdl = sWsdl.replace(PARAM_USERNAME, sUsername).replace(PARAM_PASSWORD, sPassword);
	}

	private static final ThreadLocal<DocumentBuilder> builderLocal = new ThreadLocal<DocumentBuilder>() {
		@Override
		protected DocumentBuilder initialValue() {
			try {
				return DocumentBuilderFactory.newInstance().newDocumentBuilder();
			} catch (ParserConfigurationException exc) {
				throw new IllegalArgumentException(exc);
			}
		}
	};

	public String getMsisdn(String ip) {
		CloseableHttpResponse httpResponse = null;
		String requestContent = sWsdl.replace(PARAM_IP, ip);
		StringBuilder sb = new StringBuilder();
		try {
			HttpPost post = new HttpPost(sUrl);
			post.setHeader("Content-Type", "text/xml; charset=utf-8");

			logger.info("[DETECT_MSISDN_SRV]|Request|" + ip);
			HttpEntity msg = new StringEntity(requestContent, ContentType.create("text/xml", "utf-8"));
			post.setConfig(requestConfig);
			post.setEntity(msg);
			httpResponse = httpClient.execute(post);
			if (httpResponse == null) {
				logger.info("[DETECT_MSISDN_SRV]|FAIL|" + ip + "|" + requestContent);
				return "";
			}

			HttpEntity entity = httpResponse.getEntity();

			if (httpResponse.getStatusLine().getStatusCode() >= 400
					&& httpResponse.getStatusLine().getStatusCode() <= 599) {
				BufferedReader br = new BufferedReader(new InputStreamReader(entity.getContent(), "UTF-8"));
				String line = null;
				while ((line = br.readLine()) != null) {
					sb.append(line);
				}
				br.close();
				logger.info("[DETECT_MSISDN_SRV]|FAIL|" + ip + "|HTTP_CODE="
						+ httpResponse.getStatusLine().getStatusCode() + "|" + sb.toString());
				return "";
			}

			if (entity != null) {
				BufferedReader br = new BufferedReader(new InputStreamReader(entity.getContent(), "UTF-8"));

				String line = null;
				while ((line = br.readLine()) != null) {
					sb.append(line);
				}
				br.close();

				InputSource inp = new InputSource(new StringReader(sb.toString()));
				inp.setEncoding("UTF-8");
				Document doc = builderLocal.get().parse(inp);
				logger.info("[DETECT_MSISDN_SRV]| - Response|" + ip + "|" + sb.toString() );
				NodeList node = doc.getElementsByTagName("code");
				String code = ((Element) node.item(0)).getTextContent();
				node = doc.getElementsByTagName("desc");
				String desc = ((Element) node.item(0)).getTextContent();

				if ("0".equals(code)) {
					desc = "+" + desc;
						logger.info("[DETECT_MSISDN_SRV]|SUCCESS|" + ip + "|desc=" + desc);
					return desc;
				}
				logger.info("[DETECT_MSISDN_SRV]|FAIL|" + ip + "|desc=" + desc);
			} else {
				logger.info("[DETECT_MSISDN_SRV]|FAIL|" + ip + "|HttpEntity empty");
				logger.error("[DETECT_MSISDN_SRV] No response from: " + sUrl + ", IP: " + ip,
						new NullPointerException());
			}
		} catch (Exception ex) {
			logger.info("[DETECT_MSISDN_SRV]|FAIL|" + ip + "|" + sUrl + "|" + requestContent + "|" + sb.toString());
			logger.error("[DETECT_MSISDN_SRV]|ERROR|" + ip, ex);

		} finally {
			try {
				if (httpResponse != null) {
					httpResponse.close();
				}
			} catch (IOException e) {
				logger.error("[DETECT_MSISDN_SRV]|ERROR|" + e.getMessage(), e);

			}
		}
		return "";
	}

	public String getsUsername() {
		return sUsername;
	}

	public void setsUsername(String sUsername) {
		this.sUsername = sUsername;
	}

	public String getsPassword() {
		return sPassword;
	}

	public void setsPassword(String sPassword) {
		this.sPassword = sPassword;
	}

	public String getsUrl() {
		return sUrl;
	}

	public void setsUrl(String sUrl) {
		this.sUrl = sUrl;
	}

	public String getsWsdl() {
		return sWsdl;
	}

	public void setsWsdl(String sWsdl) {
		this.sWsdl = sWsdl;
	}

	public int getConnectTimeout() {
		return connectTimeout;
	}

	public void setConnectTimeout(int connectTimeout) {
		this.connectTimeout = connectTimeout;
	}

	private String getServerHost(String url) {
		return url.split("/")[2];
	}
}