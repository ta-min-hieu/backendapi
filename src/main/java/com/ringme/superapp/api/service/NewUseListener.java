package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.hbase.ContactsHelper;
import com.ringme.superapp.api.dao.mongo.InvitationSmsCollection;
import com.ringme.superapp.api.dao.mongo.entity.Contact;
import com.ringme.superapp.api.dao.mongo.entity.ContactMember;
import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.ringme.superapp.api.dao.mysql.entity.User;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePropertiesBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
@Log4j2
public class NewUseListener {
    @Autowired
    private UsersDao userDAO;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ChangeManagerService changeManagerService;
    @Autowired
    private ContactsHelper contactHelper;
    @Autowired
    private InvitationSmsCollection invitationSmsCollection;
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired
    AppConfig appConfig;

    @Value("${kafka.topic.new-user}")
    private String newUserKafkaTopic;

    @RabbitListener(queues = "${rabbitmq.queue.new-user}")
    public void onMessage(Message message) throws Exception {
        String messageBody = new String(message.getBody());
        log.info("Read NewUser queue: " + messageBody);
        process(message);
    }

    public void process(Message msg) {
        String mes = new String(msg.getBody());
        mes = mes.replaceAll(">>", "");

        log.info("[QUEUE MESSAGE] [" + msg.getMessageProperties().getDeliveryTag() + "] " + mes);

        Gson gson = new Gson();
        try {
            MessageQueue messageQueue = (MessageQueue) gson.fromJson(mes, MessageQueue.class);
            String msisdn_from = messageQueue.getFrom();
            if (msisdn_from.indexOf("@") > 0) {
                msisdn_from = messageQueue.getFrom().substring(0, messageQueue.getFrom().indexOf("@"));
            }
            if ("newuser".equalsIgnoreCase(messageQueue.getType())) {
                invitationSmsCollection.updateInvitation(msisdn_from);
                String url = String.valueOf(System.currentTimeMillis());
                changeManagerService.addChangeInfo(msisdn_from, ChangeManagerService.state, "1", url);

                List<Contact> contacts = contactHelper.getListSubscriberOfContact(msisdn_from);
                List<String> listSub = new ArrayList<String>();
                if ((contacts != null) && (contacts.size() > 0)) {
                    List<ContactMember> contactMembers = new ArrayList<ContactMember>();
                    StringBuffer stringBuffer = new StringBuffer("LIST: ");
                    for (Contact ct : contacts) {
                        listSub.add(ct.getSubcriber());
                        contactMembers.add(ct.getContacts().get(0));
                        stringBuffer.append(ct.getSubcriber()).append(",");
                    }
                    log.info("[NEWUSER] list sub = " + listSub.size() + ", from: " + msisdn_from);

                } else {
                    log.warn("[NEWUSER]: contact list is null, from: " + msisdn_from);
                }
                User activeCount = userDAO.getExistedUser(msisdn_from);
                if (activeCount.getActive_count() == 0) {
                    // push queue invite
                    pushQueueInvite(msisdn_from);
                }
                userDAO.updateAcviteCount(msisdn_from);

                String key = msisdn_from + ":" + msisdn_from;

                kafkaTemplate.send(newUserKafkaTopic, key, mes);

                // buy free data package
//                int status = userDAO.checkIsRegistered(msisdn_from);
//                if (status != 0) {
//                    // reg vas
//                    int status_reg = registerPackageService.regVasDefault(msisdn_from);
//                    // insert log
//                    userDAO.insertLogRegVas(msisdn_from, status_reg);
//                    log.info("NEWUSER|Msisdn|" + msisdn_from + "|Status|" + status_reg);
//                }

            } else if ("deactive".equalsIgnoreCase(messageQueue.getType())) {
                String url = String.valueOf(System.currentTimeMillis());
                changeManagerService.addChangeInfo(msisdn_from, ChangeManagerService.state, "2", url);

                // lastDeactivate
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                updateLastDeactive(msisdn_from, sdf.format(new Date()));
            }

        } catch (Exception ex) {
            log.error("[NEWUSER]", ex);
        }
    }

    private void pushQueueInvite(String msisdnFrom) {
        Date now = new Date();
        String date_string = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now);
        String message = msisdnFrom + "@@" + date_string;
        MessageProperties prop = MessagePropertiesBuilder.newInstance().setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN).build();
        rabbitTemplate.send(appConfig.getInviteQueue(), new Message(message.getBytes(), prop));
        log.info("pushQueueInvite|Msisdn|" + msisdnFrom + "|Date|" + date_string + "|Push Invite");
    }

    private void updateLastDeactive(String msisdn, String datetime) {

        Map<String, Object> json = new HashMap<String, Object>();
        Map<String, Object> map = new HashMap<String, Object>();
        json.put("msisdn", msisdn);
        json.put("from", "NEWUSER_PROCESS");
        //
        map.put("lastDeactive", datetime);
        json.put("info", map);
        String content = toJson(json);

        Message message = new Message(content.getBytes(), new MessageProperties());
        rabbitTemplate.send(appConfig.getBcUpdateQueue(), message);
    }

    public String toJson(Map<String, Object> map) {
        String jsonStr = null;
        Gson gson = new GsonBuilder().create();
        jsonStr = gson.toJson(map);
        return jsonStr;
    }

}
