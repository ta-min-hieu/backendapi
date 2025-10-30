package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.UpdateResult;
import com.ringme.superapp.api.dao.mongo.entity.Invitationsms;
import com.ringme.superapp.api.dao.mongo.entity.InviterWhitelist;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service
public class InvitationSmsCollection {

    private static final Logger logger = LogManager.getLogger(InvitationSmsCollection.class);

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

//    public void insertInvitationSms(String fromMsisdn, List<String> lsToMsisdn) {
//        List<Invitationsms> lsInviteSms = new ArrayList<Invitationsms>();
//        Date now = new Date();
//        for (String to : lsToMsisdn) {
//            lsInviteSms.add(new Invitationsms(fromMsisdn, to, now));
//        }
//        mongoDB_Superapp.insert(lsInviteSms, Invitationsms.class);
//    }

    public void upSertInvited(String fromMsisdn, List<String> lsToMsisdn) {
        for (String to : lsToMsisdn) {
            Query query = new Query();
            Criteria criteria = Criteria.where("from").is(fromMsisdn);
            criteria.and("to").is(to);
            query.addCriteria(criteria);
            if (!mongoDB_Superapp.exists(query, Invitationsms.class)) {
                Update update = new Update();
                update.set("createdDate", new Date());
                update.set("to", to);
                mongoDB_Superapp.upsert(query, update, Invitationsms.class);
            }
        }
    }

    public int saveInvite(String msisdn, String receivers) {
        int result = 0;
        try {
            if (msisdn.equals(receivers)) {
                logger.info("saveInvite|DATA|From|" + msisdn + "|To|" + receivers + "|Unable to invite yourself");
                return 0;
            }
            Query query = new Query(Criteria.where("from").is(msisdn).and("to").is(receivers));
            Invitationsms invitationsms = mongoDB_Superapp.findOne(query, Invitationsms.class);
            if (invitationsms != null) {
                logger.info("saveInviteGift|Saved|From|" + msisdn + "|To|" + receivers);
                result = 2;
            } else {
                Query query1 = new Query(Criteria.where("to").is(receivers).and("status").is(1).and("from").ne(msisdn));
                Invitationsms invitationsms1 = mongoDB_Superapp.findOne(query1, Invitationsms.class);
                invitationsms = new Invitationsms();
                invitationsms.setFrom(msisdn);
                invitationsms.setTo(receivers);
                invitationsms.setAcceptedDate(new Date());
                invitationsms.setCreatedDate(new Date());
                if (invitationsms1 != null) {
                    logger.info("saveInvite|Save|From|" + msisdn + "|To|" + receivers + "|Other invited|" + invitationsms1.getFrom());
                    result = 3;
                    invitationsms.setStatus(2);
                } else {
                    logger.info("saveInvite|Save|From|" + msisdn + "|To|" + receivers);
                    result = 1;
                    invitationsms.setStatus(0);
                }
                mongoDB_Superapp.save(invitationsms, "invitationsms_v2");

            }
        } catch (Exception e) {
            logger.error("saveInvite|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public List<Invitationsms> getListInvited(String fromMsisdn, List<String> lsToMsisdn) {
        List<Invitationsms> lsInvitedSms = new ArrayList<Invitationsms>();
        try {
            Query query = new Query();
            Criteria criteria = Criteria.where("from").is(fromMsisdn);
            criteria.and("to").in(lsToMsisdn);
            query.addCriteria(criteria);
            lsInvitedSms = mongoDB_Superapp.find(query, Invitationsms.class);

        } catch (Exception e) {
            logger.error("InvitationSmsDao Error ", e);
        }
        return lsInvitedSms;
    }

    public boolean checkWhitelist(String msisdn, String np) {
        try {
            Query query = new Query(Criteria.where("msisdn").is(msisdn));

//            query.with(new Sort(new Order(Direction.DESC, "createdDate")));
            query.with(Sort.by(Direction.DESC, "createdDate"));
            query.limit(1);

            InviterWhitelist inviterWL = mongoDB_Superapp.findOne(query, InviterWhitelist.class, "inviter_whitelist");
            if (inviterWL != null) {
                return true;
            }
        } catch (Exception e) {
            logger.error("checkWhitelist Error msisdn=" + msisdn + " Exception=" + e, e);
        }
        return false;
    }

    public List<Invitationsms> getListInvitation(String msisdn, int limit, int skip, String startDate, String endDate) {
        List<Invitationsms> list = new ArrayList<>();
        Query query = new Query();
        try {
            Criteria criteria = Criteria.where("from").is(msisdn).and("status").is(1);
            //criteria.and("createdDate").gte(new SimpleDateFormat("yyyy-MM-dd").parse(startDate));
            //criteria.and("createdDate").lte(new SimpleDateFormat("yyyy-MM-dd").parse(endDate));
            query.addCriteria(criteria);
            DateFormat sdf = new SimpleDateFormat("MM/yyyy");
            Date date = sdf.parse(endDate);

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            calendar.add(Calendar.MONTH, 1);
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.add(Calendar.DATE, -1);

            Date date1 = calendar.getTime();
            query.addCriteria(Criteria.where("createdDate").gte(sdf.parse(startDate))
                    .lte(date1));
            query.limit(limit).skip(limit * skip);
//            query.with(new Sort(new Order(Direction.DESC, "acceptedDate")));
            query.with(Sort.by(Direction.DESC, "acceptedDate"));
            DateFormat sdf1 = new SimpleDateFormat("dd/MM/yyyy");
            logger.info("getListInvitation|StartDate|" + sdf1.format(sdf.parse(startDate)) + "|EndDate|" + sdf1.format(date1));
            list = mongoDB_Superapp.find(query, Invitationsms.class);

        } catch (Exception e) {
            logger.error("getListInvitation|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public List<Invitationsms> getListInvitationV2(String msisdn, int limit, int skip, String startDate, String endDate) {
        List<Invitationsms> list = new ArrayList<>();
        Query query = new Query();
        try {
            Criteria criteria = Criteria.where("from").is(msisdn);
            //criteria.and("createdDate").gte(new SimpleDateFormat("yyyy-MM-dd").parse(startDate));
            //criteria.and("createdDate").lte(new SimpleDateFormat("yyyy-MM-dd").parse(endDate));
            query.addCriteria(criteria);
            if (!startDate.trim().isEmpty() && !endDate.trim().isEmpty()) {
                DateFormat sdf = new SimpleDateFormat("MM/yyyy");
                Date date = sdf.parse(endDate);

                Calendar calendar = Calendar.getInstance();
                calendar.setTime(date);
                calendar.add(Calendar.MONTH, 1);
                calendar.set(Calendar.DAY_OF_MONTH, 1);
                calendar.add(Calendar.DATE, -1);
                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                Date date1 = calendar.getTime();
                logger.info("getListInvitationV2|Msisdn|" + msisdn + "|Start|" + startDate + "|End|" + endDate);
                query.addCriteria(Criteria.where("createdDate").gte(sdf.parse(startDate))
                        .lte(date1));
                DateFormat sdf1 = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                logger.info("getListInvitation|StartDate|" + sdf1.format(sdf.parse(startDate)) + "|EndDate|" + sdf1.format(date1));
            }
//            query.with(new Sort(new Order(Direction.DESC, "status")));
//            query.with(new Sort(new Order(Direction.DESC, "acceptedDate")));
            query.with(Sort.by(Direction.DESC, "status"));
            query.with(Sort.by(Direction.DESC, "acceptedDate"));
            query.limit(limit).skip(limit * skip);
            list = mongoDB_Superapp.find(query, Invitationsms.class);

        } catch (Exception e) {
            logger.error("getListInvitation|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public void updateInvitation(String msisdn_from) {
        List<Invitationsms> list = new ArrayList<>();
        Query query = new Query(Criteria.where("to").is(msisdn_from));
        try {
            list = mongoDB_Superapp.find(query, Invitationsms.class);
            for (Invitationsms invitationsms : list) {
                invitationsms.setStatus(1);
                invitationsms.setAcceptedDate(new Date());
                mongoDB_Superapp.save(invitationsms, "invitationsms");
                logger.info("updateInvitation|DATA|" + invitationsms);
            }
        } catch (Exception e) {
            logger.error("updateInvitation|Exception|" + e.getMessage(), e);
        }
    }

    public List<Invitationsms> getListInvitationTest(String msisdn, int limit, int skip) {
        List<Invitationsms> list = new ArrayList<>();
        Query query = new Query(Criteria.where("from").is(msisdn));
//        query.with(new Sort(new Order(Direction.DESC, "acceptedDate")));
        query.with(Sort.by(Direction.DESC, "acceptedDate"));
        query.limit(limit).skip(limit * skip);
        try {
            list = mongoDB_Superapp.find(query, Invitationsms.class);

        } catch (Exception e) {
            logger.error("getListInvitation|Exception|" + e.getMessage(), e);
        }
        return list;
    }

    public int saveInviteGift(String msisdn, String inviter) {
        int result = 0;
        try {
            Query query = new Query(Criteria.where("from").is(inviter).and("to").is(msisdn));
            Invitationsms invitationsms = mongoDB_Superapp.findOne(query, Invitationsms.class);
            if (invitationsms != null) {
                if (invitationsms.getStatus() == 0) {
                    mongoDB_Superapp.updateFirst(query, new Update().set("status", 1), Invitationsms.class);
                    logger.info("saveInviteGift|From|" + inviter + "|To|" + msisdn + "|Success");
                    result = 1;
                } else if (invitationsms.getStatus() == 1) {
                    logger.info("saveInviteGift|From|" + inviter + "|To|" + msisdn + "|Invited");
                    result = 2;
                } else {
                    logger.info("saveInviteGift|From|" + inviter + "|To|" + msisdn + "|Has been invited by another user|");
                    invitationsms.setStatus(2);
                    result = 3;
                }
            } else {
                Query query1 = new Query(Criteria.where("to").is(msisdn));
                Invitationsms invitationsms1 = mongoDB_Superapp.findOne(query1, Invitationsms.class);
                invitationsms = new Invitationsms();
                invitationsms.setFrom(inviter);
                invitationsms.setTo(msisdn);
                invitationsms.setStatus(1);
                invitationsms.setAcceptedDate(new Date());
                invitationsms.setCreatedDate(new Date());
                if (invitationsms1 == null || invitationsms1.getStatus() == 0) {
                    logger.info("saveInviteGift|From|" + inviter + "|To|" + msisdn + "|New|Success");
                    result = 1;
                } else {
                    logger.info("saveInviteGift|From|" + inviter + "|To|" + msisdn + "|Has been invited by another user|" + invitationsms1.getFrom());
                    invitationsms.setStatus(2);
                    result = 3;
                }
                mongoDB_Superapp.save(invitationsms, "invitationsms_v2");
            }
        } catch (Exception e) {
            logger.error("saveInviteGift|Msisdn|" + msisdn + "|Inviter|" + inviter + "|Exception|" + e.getMessage(), e);
        }
        return result;
    }

    public Invitationsms getInvitation(String msisdn, String date) {
        try {
            Date date1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(date);
            Query query = new Query(Criteria.where("to").is(msisdn).and("createdDate").lte(date1).and("status").is(0));
            List<Invitationsms> list = mongoDB_Superapp.find(query.with(Sort.by(new Sort.Order(Direction.ASC, "createdDate"))), Invitationsms.class);
            if (list.size() >= 1) {
                logger.info("getInvitation|Msisdn|" + msisdn + "|DATA|" + list.get(0));
                return list.get(0);
            }
        } catch (Exception e) {
            logger.error("getInvitation|Msisdn|" + msisdn + "|Date|" + date + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public void saveInviteGiftSuccess(String id) {
        try {
            Query query = new Query(Criteria.where("_id").is(id));
            mongoDB_Superapp.updateFirst(query, new Update().set("status", 1).set("acceptedDate", new Date()), Invitationsms.class);
        } catch (Exception e) {
            logger.error("saveInviteGiftSuccess|Id|" + id + "|Exception|" + e.getMessage(), e);
        }
    }

    public void updateFailToOtherInvitation(String from, String to) {
        Query query = new Query(Criteria.where("to").is(to).and("from").ne(from));
        try {
            UpdateResult result = mongoDB_Superapp.updateMulti(query, new Update().set("status", 2), Invitationsms.class);
            logger.info("updateFailToOtherInvitation|From|" + from + "|to|" + to + "|Result|" + result);
        } catch (Exception e) {
            logger.error("updateFailToOtherInvitation|From|" + from + "|To|" + to + "|Exception|" + e.getMessage(), e);
        }
    }

    // INVITE DIEM THI:

//	public void upSertInvitedDt(String fromMsisdn, List<String> lsToMsisdn) {
//		try {
//			for (String to : lsToMsisdn) {
//				Query query = new Query();
//				Criteria criteria = Criteria.where("from").is(fromMsisdn);
//				criteria.and("to").is(to);
//				query.addCriteria(criteria);
//
//				Update update = new Update();
//				update.set("createdDate", new Date());
//				update.set("to", to);
//				update.set("type", "Diemthi");
//
//				mongoTemp.upsert(query, update, InvitationSmsDt.class);
//
//			}
//		} catch (Exception e) {
//			logger.error(e);
//		}
//
//	}

//	public List<InvitationSmsDt> getListInvitedDt(String fromMsisdn, List<String> lsToMsisdn) {
//		List<InvitationSmsDt> lsInvitedSms = new ArrayList<InvitationSmsDt>();
//		try {
//			Calendar calendar = Calendar.getInstance();
//			calendar.add(Calendar.HOUR_OF_DAY, -24);
//
//			Query query = new Query();
//			Criteria criteria = Criteria.where("from").is(fromMsisdn);
//			criteria.and("to").in(lsToMsisdn);
//			criteria.and("createdDate").gte(calendar.getTime());
//
//			query.addCriteria(criteria);
//
//			lsInvitedSms = mongoTemp.find(query, InvitationSmsDt.class);
//
//		} catch (Exception e) {
//			logger.error("InvitationSmsDao Error ", e);
//		}
//		return lsInvitedSms;
//	}
}
