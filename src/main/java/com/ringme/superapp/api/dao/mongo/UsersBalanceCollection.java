package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.UpdateResult;
import com.ringme.superapp.api.dao.mongo.entity.UsersBalance;
import com.ringme.superapp.api.dao.mongo.entity.UsersBalanceHis;
import com.ringme.superapp.api.dao.mongo.entity.UsersPackage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.Calendar;
import java.util.List;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
public class UsersBalanceCollection {
	private static final Logger logger = LogManager.getLogger(UsersBalanceCollection.class);
	private static final String TABLE_NAME = "users_balance";
//	private static final String TABLE_NAME = "users_balance_test";
	
	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;

	public void addToBalanceAccount(String username, Integer balance, Integer packageId, String unit, int status) {
		Query query = query(where("username").is(username).and("packageId").is(packageId));
		Update update = new Update();
		update.set("username", username);
		update.set("unit", unit);
		update.set("packageId", packageId);
		update.set("status", status);
		update.inc("balance", balance);
		UpdateResult wr = mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);
		if (wr != null)
			logger.info("MONGODB UPDATE DOCUMENT: " + username + "|" + update.toString());
	}

	public UsersBalance getBalanceIncludePending(String username, int packageId, int status) {
		try {
			Query query = new Query(
					Criteria.where("username").is(username).and("packageId").is(packageId).and("status").gt(status));
			return mongoDB_Superapp.findOne(query, UsersBalance.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getBalance: " + e.getMessage(), e);
		}
		return null;
	}

	public UsersBalance getBalance(String username, int packageId, int status) {
		try {
			Query query = new Query(
					Criteria.where("username").is(username).and("packageId").is(packageId).and("status").is(status));
			return mongoDB_Superapp.findOne(query, UsersBalance.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getBalance: " + e.getMessage(), e);
		}
		return null;
	}

	public UsersBalance getBalance(String username, int packageId) {
		try {
			Query query = new Query(Criteria.where("username").is(username).and("packageId").is(packageId));
			return mongoDB_Superapp.findOne(query, UsersBalance.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getBalance: " + e.getMessage(), e);
		}
		return null;
	}

	public void saveUsersBalanceHis(UsersBalanceHis usersBalancehis) {
		mongoDB_Superapp.save(usersBalancehis);
	}

	public List<UsersBalance> getBalances(String username) {
		try {
			Query query = new Query(
					Criteria.where("username").is(username).and("status").gt(UsersPackage.PACKAGE_ID_DEACTIVE));
			return mongoDB_Superapp.find(query, UsersBalance.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("getBalances: " + e.getMessage(), e);
		}
		return null;
	}

	public boolean cancelPackage(String username, int packageId) {
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			Update update = new Update();
			update.set("status", UsersPackage.PACKAGE_ID_DEACTIVE);
			update.set("balance", 0);
			update.unset("freeNum");
			mongoDB_Superapp.updateFirst(query, update, UsersBalance.class, TABLE_NAME);
			return true;
		} catch (Exception e) {
			logger.error("cancelPackage: " + e.getMessage(), e);
		}
		return false;
	}

	public int registerPackage(UsersBalance rootBalance, UsersBalance currentBalance, UsersPackage pkg, String username,
			int packageId) {
		try {
			Calendar c = Calendar.getInstance();
			Update update = new Update();
			/* Goi USA -> append balance + expired date */
			if (currentBalance == null || (currentBalance.getPackageId() != UsersPackage.USA_PACKAGE_ID)) {
				currentBalance = new UsersBalance();
				currentBalance.setUsername(username);
				currentBalance.setPackageId(packageId);
				currentBalance.setBalance(pkg.getAmount());
				currentBalance.setMarket(pkg.getMarket());
				currentBalance.setPriority(1);
				currentBalance.setStatus(1);
				currentBalance.setRegFreeNum(pkg.getRegFreeNum());
				currentBalance.setStartDate(c.getTime());
				currentBalance.setUnit(pkg.getConvert_unit());
				c.add(Calendar.DATE, pkg.getDuration());
				currentBalance.setEndDate(c.getTime());
				currentBalance.setCalled_limited(pkg.getCalled_limited());
				currentBalance.setExternalBalance(pkg.getExternal_amount());
			} else {
				if (pkg.isInternationalPkg()) {
					currentBalance.setBalance(pkg.getAmount());
					currentBalance.setExternalBalance(pkg.getExternal_amount());
				} else {
					currentBalance.setBalance(currentBalance.getBalance() + pkg.getAmount());
				}

				c.setTime(currentBalance.getEndDate());
				c.add(Calendar.DATE, pkg.getDuration());
				currentBalance.setEndDate(c.getTime());
			}

			update.set("username", currentBalance.getUsername());
			update.set("packageId", currentBalance.getPackageId());
			update.set("balance", currentBalance.getBalance());
			update.set("market", pkg.getMarket());
			update.set("priority", pkg.getPriority() == null ? 0 : pkg.getPriority());
			update.set("unit", currentBalance.getUnit());
			update.set("status", 1);
			if (currentBalance.getRegFreeNum() != null) {
				update.set("regFreeNum", currentBalance.getRegFreeNum());
			}
			
			if (currentBalance.getCalled_limited() != null) {
				update.set("called_limited", currentBalance.getCalled_limited());
			}
			if (currentBalance.getExternalBalance() != null) {
				update.set("external_balance", currentBalance.getExternalBalance());
			}
			
			update.set("startDate", currentBalance.getStartDate());
			update.set("endDate", currentBalance.getEndDate());
			
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);

			/* tru tai khoan goc */
			this.updateBalance(username, rootBalance.getPackageId(), -pkg.getPrice());
			/* final */
			return 200;
		} catch (Exception e) {
			logger.error("registerPackage: " + e.getMessage(), e);
		}
		return 500;
	}

	public void upsertBalance(String username, UsersPackage pkg) {
		Update update = new Update();
		update.set("username", username);
		update.set("packageId", pkg.getPackageId());
		update.set("balance", pkg.getAmount());
		update.set("market", pkg.getMarket());
		update.set("priority", pkg.getPriority() == null ? 0 : pkg.getPriority());
		update.set("unit", pkg.getConvert_unit());
		update.set("status", 1);
		update.set("startDate", pkg.getCreatedAt());
		Query query = new Query();
		query.addCriteria(Criteria.where("username").is(username).and("packageId").is(pkg.getPackageId()));
		mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);
	}

	public void updateBalance(String username, int packageId, double inc) {
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			Update update = new Update();
			update.inc("balance", inc);
			mongoDB_Superapp.updateFirst(query, update, UsersBalance.class, TABLE_NAME);
		} catch (Exception e) {
			logger.error("updateBalance: " + e.getMessage(), e);
		}
	}

	public int updateFreeNumber(String username, int packageId, String freeNumber) {
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			Update update = new Update();
			update.set("freeNum", freeNumber);
			mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);
			return 200;
		} catch (Exception e) {
			logger.error("updateFreeNumber: " + e.getMessage(), e);
		}
		return 500;

	}

	public int updateCalledLimited(String username, int packageId, List<String> calledAllow) {
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			Update update = new Update();
			update.set("called_allow", calledAllow);
			mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);
			return 200;
		} catch (Exception e) {
			logger.error("updateCalledLimited: " + e.getMessage(), e);
		}
		return 500;

	}

	public int updateFreeNumberHSSV(String username, int packageId, String freeNumber) {
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("username").is(username).and("packageId").is(packageId));
			Update update = new Update();
			update.set("freeNum", freeNumber);
			update.set("status", 1);
			update.set("priority", 1);
			update.set("unit", "SECOND");
			update.set("market", "VN_VN");
			mongoDB_Superapp.upsert(query, update, UsersBalance.class, TABLE_NAME);
			return 200;
		} catch (Exception e) {
			logger.error("updateFreeNumber: " + e.getMessage(), e);
		}
		return 500;

	}

}
