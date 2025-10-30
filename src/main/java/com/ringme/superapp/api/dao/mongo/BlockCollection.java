package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.Blocked;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
public class BlockCollection {
	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;

	private static final String TABLE_NAME = "blocked_v4";

	///////////////////////////// V3
	public List<Blocked> getBlockBySubscriberV3(String subcriber) {
		Query query = query(where("subscriber").is(subcriber));
		return mongoDB_Superapp.find(query, Blocked.class, TABLE_NAME);
	}

	public void addBlockPushV3(String subcriber, String msisdn) {
		Query query = query(where("subscriber").is(subcriber).and("msisdn").is(msisdn));
		Update update = new Update();
		update.set("blockPush", 1);
		mongoDB_Superapp.upsert(query, update, Blocked.class, TABLE_NAME);
	}

	public void removeBlockPushV3(String subcriber, String msisdn) {
		Query query = query(where("subscriber").is(subcriber).and("msisdn").is(msisdn));
		Blocked b = mongoDB_Superapp.findOne(query, Blocked.class, TABLE_NAME);
		if (b != null) {
			if (b.getBlockChat() != null && b.getBlockChat() == 1) {
				Update update = new Update();
				update.unset("blockPush");
				mongoDB_Superapp.updateFirst(query, update, Blocked.class, TABLE_NAME);
			} else {
				mongoDB_Superapp.remove(query, Blocked.class, TABLE_NAME);
			}
		}
	}

	public void addBlockChatV3(String subcriber, String msisdn) {
		Query query = query(where("subscriber").is(subcriber).and("msisdn").is(msisdn));
		Update update = new Update();
		update.set("blockChat", 1);
		mongoDB_Superapp.upsert(query, update, Blocked.class, TABLE_NAME);
	}

	public void removeBlockChatV3(String subcriber, String msisdn) {
		Query query = query(where("subscriber").is(subcriber).and("msisdn").is(msisdn));
		Blocked b = mongoDB_Superapp.findOne(query, Blocked.class, TABLE_NAME);
		if (b != null) {
			if (b.getBlockPush() != null && b.getBlockPush() == 1) {
				Update update = new Update();
				update.unset("blockChat");
				mongoDB_Superapp.updateFirst(query, update, Blocked.class, TABLE_NAME);
			} else {
				mongoDB_Superapp.remove(query, Blocked.class, TABLE_NAME);
			}
		}
	}
}
