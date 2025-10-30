/**
 * @author hungnq00
 *
 * 2:36:04 PM
 */
package com.ringme.superapp.api.task;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Date;
import java.util.concurrent.Callable;

/**
 * @author hungnq00
 *
 */
public class PushMessageAliasTask implements Callable<Boolean>{
	private static final Logger logger = LogManager.getLogger(PushMessageAliasTask.class);
	private static final String LOG_PREFIX = "[PushMessageAliasTask] ";
	
	private String msisdn;
	private String message;
	private RabbitTemplate rabbitTemplate;
	/**
	 * @author hungnq00
	 *
	 * 2:36:21 PM
	 * @param msg
	 */
	public PushMessageAliasTask(String msisdn, String msg, RabbitTemplate rabbitTemplate) {
		// TODO Auto-generated constructor stub
		this.message = msg;
		this.rabbitTemplate = rabbitTemplate;
		this.msisdn = msisdn;
	}
	/* (non-Javadoc)
	 * @see java.util.concurrent.Callable#call()
	 */
	@Override
	public Boolean call(){
		// TODO Auto-generated method stub
		try {
			pushMessageQueue(message, msisdn);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			logger.error(LOG_PREFIX + " ERROR Push message to msisdn= " + msisdn + ", message= " + message 
					+ ", time push= " + new Date() + " | ERROR " + e.getMessage(), e);
			return false;
		}
		return true;
	}
	
	public boolean pushMessageQueue(String xmlContent, String msisdn) {
		org.springframework.amqp.core.MessageProperties prop = MessagePropertiesBuilder.newInstance()
				.setContentType(org.springframework.amqp.core.MessageProperties.CONTENT_TYPE_XML).build();

		String queueName = "backend2client";
		try {
			rabbitTemplate.send(queueName, new Message(xmlContent.getBytes("UTF-8"), prop));
			logger.info(LOG_PREFIX + " pushMessageQueueAcceptHelp sendMessage2Queue to: " + xmlContent);
			return true;
		} catch (Exception e) {
			logger.error(LOG_PREFIX + " msisdn=" + msisdn + " Send Chat " + " " + xmlContent, e);
		}
		return false;
	}


}
