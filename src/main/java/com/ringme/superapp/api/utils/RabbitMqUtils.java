package com.ringme.superapp.api.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

//import com.ringme.lumitel.api.model.StickerItem;

@Component
public class RabbitMqUtils {

	private Logger logger = LogManager.getLogger(RabbitMqUtils.class);
		@Autowired
	private RabbitTemplate rabbitTemplate;

	public void sendMessage2Queue(String queueName, String message) {
		try {
			MessageProperties prop = MessagePropertiesBuilder.newInstance()
					.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
			rabbitTemplate.send(queueName, new Message(message.getBytes(), prop));
			// logger.info("Push to queue: " + queueName + " - message: " +
			// message);
		} catch (Exception e) {
			logger.error("Push to queue fail: " + queueName + " - message: " + message, e);
		}

	}

	public void sendMessage2Queue139(String queueName, String message) {
		try {
			MessageProperties prop = MessagePropertiesBuilder.newInstance()
					.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();

			rabbitTemplate.send(queueName, new Message(message.getBytes(), prop));
			//logger.info("Push to queue139: " + queueName + " - message: " + message);
		} catch (Exception e) {
			logger.error("Push to queue fail: " + queueName + " - message: " + message, e);
		}

	}


}
