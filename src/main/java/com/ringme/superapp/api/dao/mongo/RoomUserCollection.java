package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.MucRoomV2;
import com.ringme.superapp.api.dao.mongo.entity.RoomInfo;
import com.ringme.superapp.api.dao.mongo.entity.RoomUser;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class RoomUserCollection {
	private static final Logger logger = LogManager.getLogger(RoomUserCollection.class);

	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;

	//
	public List<RoomUser> getRoomUserOfRoom(String room) {
		List<RoomUser> lists = new ArrayList<RoomUser>();
		try {
			Query query = new Query();
			Criteria criteria = Criteria.where("room").is(room);
			query.addCriteria(criteria);
			lists = mongoDB_Superapp.find(query, RoomUser.class);

		} catch (Exception e) {
			logger.error("getRoomUserOfRoom Error ", e);
		}
		return lists;
	}

	public void deleteUserFromRoom(String user, String room) {
		List<RoomUser> lists = new ArrayList<RoomUser>();
		try {
			mongoDB_Superapp.remove(new Query(Criteria.where("room").is(room).and("user").is(user)), RoomUser.class);
		} catch (Exception e) {
			logger.error("deleteUserFromRoom Error ", e);
		}
	}

	public boolean checkUserInRoom(String user, String room) {
		List<RoomUser> lists = new ArrayList<RoomUser>();
		try {
			Query query = new Query();
			Criteria criteria = Criteria.where("room").is(room).and("user").is(user);
			query.addCriteria(criteria);
			lists = mongoDB_Superapp.find(query, RoomUser.class);
		}catch (Exception e) {
			logger.error("checkUserInRoom Error ", e);
		}
		return lists.size() > 0;
	}
	public List<RoomUser> getListRoomByUser(String user) {
		String convertUser = ReengUtils.convertNumber(user);
		List<RoomUser> lists = new ArrayList<RoomUser>();
		try {
			Query query = new Query();
			Criteria criteria = null;
			if (user.equals(convertUser)) {
				criteria = Criteria.where("user").is(user);
			} else {
				List<String> arr = new ArrayList<>();
				arr.add(convertUser);
				arr.add(user);
				criteria = Criteria.where("user").in(arr);
			}
			query.addCriteria(criteria);
			lists = mongoDB_Superapp.find(query, RoomUser.class);

		} catch (Exception e) {
			logger.error("getListRoomByUser Error ", e);
		}
		return lists;
	}

	public List<MucRoomV2> getRoomListRoomInfo(List<String> lstRoomid, Date last_active) {
		List<MucRoomV2> lists = new ArrayList<MucRoomV2>();
		try {
			Query query = new Query();
			Criteria criteria = Criteria.where("name").in(lstRoomid);
			criteria.and("last_active").gte(last_active);
			query.limit(1000);
			query.addCriteria(criteria);
			lists = mongoDB_Superapp.find(query, MucRoomV2.class);
			// logger.info("query=" + query.toString());
		} catch (Exception e) {
			logger.error("getRoomListRoomInfo Error ", e);
		}
		return lists;
	}


	public List<RoomUser> getUserInRoom(String roomid) {
		List<RoomUser> listUsersInRoom =  new ArrayList<>();
		try {
			Query query = new Query();
			Criteria criteria = Criteria.where("room").is(roomid);
			query.addCriteria((Criteria) criteria);
			listUsersInRoom = mongoDB_Superapp.find(query, RoomUser.class, "room_user");

		}catch (Exception e) {
			logger.error("getUserInRoom Error ", e);
		}
		return listUsersInRoom;
	}

	public ArrayList<String> getUserInRoomV3(String roomid) {
		ArrayList<String> listUsersInRoom =  new ArrayList<>();
		try {
			Query query = new Query();
			Criteria criteria = Criteria.where("room").is(roomid);
			query.addCriteria((Criteria) criteria);
			List<RoomUser> listRoomUser = mongoDB_Superapp.find(query, RoomUser.class, "room_user");

			for (RoomUser roomUser: listRoomUser) {
				listUsersInRoom.add(roomUser.getUser());
			}

		}catch (Exception e) {
			logger.error("getUserInRoom Error ", e);
		}
		return listUsersInRoom;
	}


	public List<RoomInfo> getUserInRoomV2(List<String> lstRoomid) {
		List<RoomInfo> lists = new ArrayList<RoomInfo>();
		try {
			AggregationOperation match = Aggregation.match(Criteria.where("room").in(lstRoomid));
			AggregationOperation sort = Aggregation.sort(Sort.Direction.ASC, "room");
			AggregationOperation group = Aggregation.group("room").push("$$ROOT").as("room_user");
			AggregationOperation project = Aggregation.project().and("$room_user").project("slice", 5).as("$top_three");
			Aggregation agg = Aggregation.newAggregation(RoomUser.class,
					new AggregationOperation[] { match, group, sort, project });
			AggregationResults<RoomInfo> results = mongoDB_Superapp.aggregate(agg, "room_user", RoomInfo.class);
			lists = results.getMappedResults();
		} catch (Exception e) {
			// logger.error("getUserInRoom Error ", e);
		}
		return lists;
	}

	public void createRoomUser(String user, String room, String owner) {
		try {
			RoomUser roomUser = new RoomUser();
			roomUser.setUser(user);
			roomUser.setHost("reeng");
			roomUser.setServer("reeng");
			roomUser.setRoom(room);
			roomUser.setJid(user + "@reeng");
			if (user.equalsIgnoreCase(owner)) {
				roomUser.setRole("owner");
			}else {
				roomUser.setRole("member");
			}
			roomUser.setCreate_date(new Date());
			mongoDB_Superapp.insert(roomUser);
		}catch (Exception e) {
			logger.error("createRoomUser Error ", e);
		}
	}
}
