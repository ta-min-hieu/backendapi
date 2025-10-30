package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.UsersPackage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class UsersPackageCollection {
//	private static final String TABLE_NAME = "users_package_copy";
	private static final String TABLE_NAME = "users_package";

	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;
	private static final Logger logger = LogManager.getLogger(UsersPackageCollection.class);

	public UsersPackage getPackage(int packageId) {
		UsersPackage object = null;
		try {
			Query query = new Query(
					Criteria.where("packageId").is(packageId).and("status").is(UsersPackage.PACKAGE_ID_ACTIVE));
			object = (UsersPackage) mongoDB_Superapp.findOne(query, UsersPackage.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getPackage: " + e.getMessage(), e);
		}
		return object;
	}

	public List<UsersPackage> getPackages(int channgeId) {
		try {
			Query query = new Query(
					Criteria.where("channelId").is(channgeId).and("status").is(UsersPackage.PACKAGE_ID_ACTIVE));
//			query.with(new Sort(new Order(Direction.DESC, "createdAt")));
			query.with(Sort.by(Direction.DESC, "createdAt"));
			return mongoDB_Superapp.find(query, UsersPackage.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getPackages: " + e.getMessage(), e);
		}
		return null;
	}
}
