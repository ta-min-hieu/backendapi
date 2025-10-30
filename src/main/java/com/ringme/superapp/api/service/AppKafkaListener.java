package com.ringme.superapp.api.service;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.log4j.Logger;

import java.util.Arrays;
import java.util.Properties;

/**
 * Created by ngocnk1 on 12/11/17.
 */
public abstract class AppKafkaListener implements Runnable{
    private int numberThreads = 1;
    private String brokers;
    private String topicName;
    private String groupId;
    private KafkaConsumer<String,String> kafkaConsumer;

    private static final Logger logger = Logger.getLogger(AppKafkaListener.class);

    public AppKafkaListener() {

    }

    public void init() {
        for(int i = 0; i < numberThreads; i++) {
            Thread t = new Thread(this);
            t.start();
        }
    }

    @Override
    public void run() {
        Properties configProperties = new Properties();
        configProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers);
        configProperties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        configProperties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        configProperties.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);

        kafkaConsumer = new KafkaConsumer<>(configProperties);

        kafkaConsumer.subscribe(Arrays.asList(topicName));

        try {
            while (true) {
                ConsumerRecords<String, String> records = kafkaConsumer.poll(100);
                for (ConsumerRecord<String, String> record : records)
                    onMessage(record.value());
            }
        }catch(WakeupException ex){
            logger.error(Thread.currentThread().getName()  + "Exception caught " + ex.getMessage(), ex);
        } finally{
            kafkaConsumer.close();
            logger.error(Thread.currentThread().getName()  + " ==> After closing KafkaConsumer ==> topic: " + topicName + ", groupId: " + groupId );
        }
    }

    public void shutdown() {
        kafkaConsumer.close();
    }

    abstract void onMessage(String message);

    public int getNumberThreads() {
        return numberThreads;
    }

    public void setNumberThreads(int numberThreads) {
        this.numberThreads = numberThreads;
    }

    public String getBrokers() {
        return brokers;
    }

    public void setBrokers(String brokers) {
        this.brokers = brokers;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }
}
