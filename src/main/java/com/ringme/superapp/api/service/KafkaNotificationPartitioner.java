package com.ringme.superapp.api.service;

import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;
import org.apache.log4j.Logger;

import java.util.Map;

/**
 * Created by ngocnk1 on 11/21/17.
 */
public class KafkaNotificationPartitioner implements Partitioner{
    Logger logger = Logger.getLogger(KafkaNotificationPartitioner.class);

    @Override
    public int partition(final String topic,
                         final Object objectKey,
                         final byte[] keyBytes,
                         final Object value,
                         final byte[] valueBytes,
                         final Cluster cluster) {
        int size = cluster.partitionCountForTopic(topic);
        String strKey = objectKey.toString();
        String[] parts = strKey.split(":");
        //if (parts.length > 1) {
        int p = Math.abs(parts[0].hashCode() % size);
        logger.info("[KAFKA_PARTITIONER] Key: " + parts[0] + "\tPartition: " + p + "\tSize: " + size);
        return p;
        //}
        //return 0;
    }

    @Override
    public void close() {

    }

    @Override
    public void configure(Map<String, ?> map) {

    }
}
