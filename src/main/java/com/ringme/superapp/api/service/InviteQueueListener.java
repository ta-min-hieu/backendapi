package com.ringme.superapp.api.service;

import com.ringme.superapp.api.dao.mongo.InvitationSmsCollection;
import com.ringme.superapp.api.dao.mongo.entity.Invitationsms;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class InviteQueueListener {
    @Autowired
    private InvitationSmsCollection invitationSmsCollection;

    @RabbitListener(queues = "${rabbitmq.queue.invite}")
    public void onMessage(Message message) {
        String messageBody = new String(message.getBody());
        log.info("Read Invite queue: " + messageBody);
        process(messageBody);
    }

    private void process(String message) {
        try {
            String[] strings = message.split("@@");
            Invitationsms invitationsms = invitationSmsCollection.getInvitation(strings[0], strings[1]);
            if (invitationsms != null) {
                log.info("InviteQueue|Inviter|" + invitationsms.getFrom() + "|Msisdn|" + invitationsms.getTo() + "|Invite Successfully");
                invitationSmsCollection.saveInviteGiftSuccess(invitationsms.getId());
                invitationSmsCollection.updateFailToOtherInvitation(invitationsms.getFrom(), invitationsms.getTo());
            }
        } catch (Exception e) {
            log.error("InviteQueue|Msisdn|" + message + "|Exception|" + e.getMessage(), e);
        }
    }
}