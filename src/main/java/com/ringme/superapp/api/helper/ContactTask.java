package com.ringme.superapp.api.helper;

import com.ringme.superapp.api.dao.hbase.ContactsHelper;
import com.ringme.superapp.api.dao.mongo.entity.Contact;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.utils.RabbitMqUtils;
import com.ringme.superapp.api.utils.ReengConstant;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;

public class ContactTask implements Runnable {
	private int action;
	private Contact contact;
	private ContactsHelper contactsHelper;
	private RabbitMqUtils rabbit;
	private List<User> mochaUsers;
	private Map<String, String> contactsName;
	private static Logger logger = LogManager.getLogger(ContactTask.class);

	public ContactTask(WebApplicationContext ctx, int actionId, Contact subContact) {
		this.action = actionId;
		this.contact = subContact;

		this.contactsHelper = ctx.getBean(ContactsHelper.class);
		this.rabbit = ctx.getBean(RabbitMqUtils.class);
	}

	public ContactTask(WebApplicationContext context, int actionId, Contact subContact, List<User> mochaUserList,
			Map<String, String> contactsName) {
		this.action = actionId;
		this.contact = subContact;

		this.mochaUsers = mochaUserList;

		this.contactsName = contactsName;

		this.contactsHelper = context.getBean(ContactsHelper.class);

		this.rabbit = context.getBean(RabbitMqUtils.class);
	}

	@Override
	public void run() {
		switch (action) {
		case ReengConstant.CONTACT_ACTION_SET:
			setContact();
			break;
		case ReengConstant.CONTACT_ACTION_ADD:
			addContactMember();
			//sendNotifyAddContact(contact.getSubcriber());
			break;
		case ReengConstant.CONTACT_ACTION_REM_MEM:
			removeMember();
			break;
		default:
			break;
		}
	}

	private void removeMember() {
		contactsHelper.removeContactMemberBySubscriber(contact.getSubcriber(), contact.getContacts());
	}

	private void addContactMember() {
		contactsHelper.addContactMember(contact.getSubcriber(), contact.getContacts());
	}

	private void setContact() {
		contactsHelper.setContact(contact.getSubcriber(), contact.getContacts());

	}

	/* KB Push notify add/set contact */
//	private void sendNotifyAddContact(String msisdn) {
//		try {
//			if (CollectionUtils.isNotEmpty(mochaUsers)) {
//				List<User> usersRandom = random(mochaUsers, 3);
//				String json = toJson(msisdn, usersRandom);
//				this.rabbit.sendMessage2Queue139("notify_add_contact", json);
//			}
//		} catch (Exception e) {
//			logger.error("sendNotifyAddContact: " + e.getMessage(), e);
//		}
//
//	}

//	private String toJson(String msisdn, List<User> usersRandom) {
//		JsonObject json = new JsonObject();
//		json.addProperty("msisdn", msisdn);
//		JsonArray array = new JsonArray();
//		JsonObject element = null;
//		for (User u : usersRandom) {
//			element = new JsonObject();
//			element.addProperty("cmsisdn", u.getUsername());
//			element.addProperty("cname", contactsName.get(u.getUsername()));
//			array.add(element);
//		}
//		json.add("contacts", array);
//		return json.toString();
//	}

	/**/
//	private List<User> random(List<User> usersActive, int numberUser) {
//		int size = usersActive.size();
//		if (size <= numberUser) {
//			return usersActive;
//		}
//		final Random random = new Random();
//		final Set<Integer> intSet = new HashSet<>();
//		while (intSet.size() < numberUser) {
//			intSet.add(random.nextInt(size - 1) + 1);
//		}
//		List<User> usersRandom = new ArrayList<>();
//		final Iterator<Integer> iter = intSet.iterator();
//		while (iter.hasNext()) {
//			int index = iter.next();
//			usersRandom.add(usersActive.get(index));
//		}
//		return usersRandom;
//	}

}
