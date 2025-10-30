package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.ringme.superapp.api.dao.mongo.entity.CallOutChargringMPS;
import com.ringme.superapp.api.dao.mongo.entity.CallOuutReMainTime;
import com.ringme.superapp.api.dao.mongo.entity.UsersBalance;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
public class CallOutCollection {
	private static final Logger logger = LogManager.getLogger(CallOutCollection.class);

	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;

	public CallOuutReMainTime getRemainTime(String username) {
		CallOuutReMainTime object = null;
		try {
			Query query = new Query(Criteria.where("username").is(username));
			object = (CallOuutReMainTime) mongoDB_Superapp.findOne(query, CallOuutReMainTime.class,
					"call_out_remaintime");
		} catch (Exception e) {
			logger.error("  CallOuutReMainTime ", e);
		}
		return object;
	}

	public void saveLogChage(CallOutChargringMPS callOut) {
		try {
			mongoDB_Superapp.insert(callOut, "call_out_charging");
		} catch (Exception e) {
			logger.error("inserMemory insert ex:", e);
		}
	}

	public void addToBalanceAccount(String username, Integer balance, Integer packageId, String unit, String market) {
		Query query = query(where("username").is(username).and("packageId").is(packageId));
		Update update = new Update();
		update.set("username", username);
		update.set("unit", unit);
		update.set("packageId", packageId);
		update.set("market", market);
		update.inc("balance", balance);
		UpdateResult wr = mongoDB_Superapp.upsert(query, update, UsersBalance.class, "call_out_remaintime");
		if (wr != null)
			logger.info("MONGODB UPDATE DOCUMENT: " + username + "|" + update.toString());
	}

	public UsersBalance getBalance(String username, Integer packageId) {
		UsersBalance object = null;
		try {
			Query query = new Query(Criteria.where("username").is(username).and("packageId").is(packageId));
			object = (UsersBalance) mongoDB_Superapp.findOne(query, UsersBalance.class, "users_balance");
		} catch (Exception e) {
			logger.error("  users_balance ", e);
		}
		return object;
	}

	public void removeOnmedia(String id) {
		try {
			Query query = query(where("user_id").is(id));
			DeleteResult wr = mongoDB_Superapp.remove(query, "onmedia_push_notify");
		} catch (Exception e) {
			logger.error("  users_balance ", e);
		}
	}

	public UpdateResult addToBalanceAccountTransffer(String username, Double balance, Integer packageId, String unit) {
		Query query = query(where("username").is(username).and("packageId").is(packageId));
		Update update = new Update();
		update.set("username", username);
		update.set("unit", unit);
		update.set("status", 1);
		update.set("packageId", packageId);
		update.inc("balance", balance);
		UpdateResult wr = mongoDB_Superapp.upsert(query, update, UsersBalance.class, "users_balance");
		if (wr != null)
			logger.info("MONGODB UPDATE DOCUMENT: " + username + "|" + update.toString());
		return wr;
	}
}
