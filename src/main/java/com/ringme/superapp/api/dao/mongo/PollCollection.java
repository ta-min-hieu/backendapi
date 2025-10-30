package com.ringme.superapp.api.dao.mongo;

import com.ringme.superapp.api.dao.mongo.entity.Poll;
import com.ringme.superapp.api.dao.mongo.entity.PollOption;
import com.ringme.superapp.api.dao.mongo.entity.PollVoter;
import com.ringme.superapp.api.exception.ExpiredException;
import com.ringme.superapp.api.exception.RecordExistException;
import com.ringme.superapp.api.exception.RecordNotFoundException;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

//Demo
@Repository
public class PollCollection {
	private static final Logger logger = LogManager.getLogger(PollCollection.class);
	private static final String LOG_PREFIX = "[POLL COLLECTION:";

	@Autowired
	@Qualifier("mongoDB_Superapp")
	private MongoTemplate mongoDB_Superapp;

	public Poll createNewPoll(String msisdn, String title, String description, Date expireTime, int choice,
			String groupId, List<String> options) throws Exception {
		List<PollOption> opts = createNewListOptions(options);
		// Poll poll = new Poll(title, description, expireTime, choice, msisdn, new
		// Date().getTime(), groupId, opts);
		Poll poll = new Poll();
		poll.setTitle(title);
		poll.setDescription(description);
		poll.setExpireTime(expireTime);
		poll.setChoice(choice);
		poll.setCreator(msisdn);
		poll.setCreatedAt(new Date().getTime());
		poll.setGroupId(groupId);
		poll.setOptions(opts);

		mongoDB_Superapp.save(poll);
		return poll;
	}

	public void createNewPoll(Poll poll) throws Exception {
		mongoDB_Superapp.save(poll);
	}

	//
//	public Poll addMoreOptionPoll(String pollId, List<String> options) throws RecordNotFoundException, Exception {
//		Poll poll = getPollById(pollId, true, null);
//		if (poll.getExpireAt() != null && poll.getExpireAt().longValue() < (new Date()).getTime()) {
//			throw new ExpiredException("Poll expired");
//		}
//
//		List<PollOption> opts = createNewListOptions(options);
//
//		Query query = new Query(Criteria.where("_id").is(pollId));
//		Update update = new Update();
//
//		Object[] lOps = opts.toArray(new Object[opts.size()]);
//		update.pushAll("options", lOps);
//		poll.getOptions().addAll(opts);
//
//		mongoDB_Superapp.updateFirst(query, update, "polls");
//
//		return poll;
//	}
	public Poll addMoreOptionPoll(String pollId, List<String> options) throws RecordNotFoundException, Exception {
		Poll poll = getPollById(pollId, true, null);
		if (poll.getExpireAt() != null && poll.getExpireAt().longValue() < (new Date()).getTime()) {
			throw new ExpiredException("Poll expired");
		}

		List<PollOption> opts = createNewListOptions(options);

		Query query = new Query(Criteria.where("_id").is(pollId));
		Update update = new Update();

		update.push("options").each(opts.toArray(new PollOption[0]));
		poll.getOptions().addAll(opts);

		mongoDB_Superapp.updateFirst(query, update, "polls");

		return poll;
	}

	public Poll vote(String msisdn, String pollId, List<String> newPicks, List<String> oldPicks)
			throws Exception, ExpiredException {
		Poll poll = getPollById(pollId, false, null);
		if (poll.getExpireAt() != null && poll.getExpireAt().longValue() < (new Date()).getTime()) {

			throw new ExpiredException("Poll expired");
		}
		List<PollVoter> msisdnVotes = getVotersByPoll(msisdn, pollId, newPicks);
		List<String> backupVotes = new ArrayList<String>(newPicks);

		// 1. Loai option old trung voi new
		oldPicks.removeAll(newPicks);

		// 2. Co roi thi ko them moi
		if (msisdnVotes.size() == newPicks.size()) {
			newPicks.clear();
		} else {
			for (PollVoter vote : msisdnVotes) {
				if (newPicks.contains(vote.getOptionId()))
					newPicks.remove(vote.getOptionId());
			}
		}

		// 3. Xoa hoac them ban ghi con lai
		if (newPicks.size() > 0)
			addVoter(msisdn, poll, newPicks);

		if (oldPicks.size() > 0)
			removeVoter(msisdn, poll, oldPicks);

		// 4. Chi tra ve nhung option ma client da gui len
		List<PollOption> options = poll.getOptions();
		if (options != null && options.size() > 0) {
			for (int i = options.size() - 1; i >= 0; i--) {
				PollOption opt = options.get(i);
				if (!backupVotes.contains(opt.getId())) {
					options.remove(i);
				}
			}
		}

		return poll;
	}

	public Poll removePoll(String msisdn, String pollId) throws RecordNotFoundException, Exception {
		Query queryPoll = new Query();
		queryPoll.addCriteria(Criteria.where("_id").is(pollId));
		Poll deletedPoll = mongoDB_Superapp.findAndRemove(queryPoll, Poll.class);
		logger.info(LOG_PREFIX + "Deleted POLL " + deletedPoll);
		if (deletedPoll == null)
			throw new RecordNotFoundException("Khong tim thay mau bau chon " + pollId);

		Query queryVoter = new Query();
		queryVoter.addCriteria(Criteria.where("pollID").is(pollId));
		PollVoter deletedVoter = mongoDB_Superapp.findAndRemove(queryVoter, PollVoter.class);

		logger.info(LOG_PREFIX + "Delted VOTER " + deletedVoter);

		return deletedPoll;
	}

	public List<Poll> getPollsByGroup(String groupId) throws Exception {
		Query query = new Query();
		query.addCriteria(Criteria.where("groupId").is(groupId));
		List<Poll> polls = mongoDB_Superapp.find(query, Poll.class);
		return polls;
	}

	/**
	 * Lay mau binh chon & option kem theo
	 * 
	 * @param pollId
	 * @param isClient
	 *            La co de phan biet co nen cat options cho viec hien thi client hay
	 *            khong
	 * @return
	 * @throws Exception
	 */
	public Poll getPollById(String pollId, boolean isClient, List<String> filterOptionIds)
			throws RecordNotFoundException, Exception {
		Query query = new Query();
		Criteria c = new Criteria();
		c.and("_id").is(pollId);
		query.addCriteria(c);

		Poll poll = mongoDB_Superapp.findOne(query, Poll.class);

		// Chi lay khoang 4 nguoi trong DS da vote kem theo
		if (poll != null) {
			List<PollOption> options = poll.getOptions();
			for (Iterator iterator = options.iterator(); iterator.hasNext();) {
				PollOption opt = (PollOption) iterator.next();
				// Neu client goi thi tra ve toi da 4 msisdn voter
				if (isClient && opt.getVoters() != null && opt.getVoters().size() > 4)
					opt.getVoters().subList(0, 3);
			}
			poll.setOptions(options);

			if (poll.getAnonymous() == null) {
				poll.setAnonymous(0);
			}
			if (poll.getEnableAddVote() == null) {
				poll.setEnableAddVote(0);
			}

		} else {
			throw new RecordNotFoundException("Khong thay mau binh chon nao co ma " + pollId);
		}

		return poll;
	}

	public Poll getVoterByPoll(String pollId, boolean isClient, List<String> filterOptionIds)
			throws RecordNotFoundException, Exception {
		Query query = new Query();
		Criteria c = new Criteria();
		c.and("_id").is(pollId);
		query.addCriteria(c);

		// Dieu kien include field de tra ve client day du du lieu hoac khong
		if (isClient) {
			query.fields().include("id").include("options");
			// if (filterOptionIds != null && !filterOptionIds.isEmpty())
			// include.elemMatch("options", new
			// Criteria().all(filterOptionIds));
		}
		Poll poll = mongoDB_Superapp.findOne(query, Poll.class);

		// Chi lay khoang 4 nguoi trong DS da vote kem theo
		if (poll != null) {
			List<PollOption> options = new ArrayList<>();
			List<PollOption> options_ = poll.getOptions();
			for (int i = 0; i < options_.size(); i++) {
				PollOption opt = (PollOption) options_.get(i);
				if (isClient && filterOptionIds.contains(opt.getId())) {
					options.add(opt);
				}

				// Neu client goi thi tra ve toi da 4 msisdn voter
				if (isClient && opt.getVoters() != null && opt.getVoters().size() > 4)
					opt.getVoters().subList(0, 3);
			}
			poll.setOptions(options);

		} else {
			throw new RecordNotFoundException("Khong thay mau binh chon nao co ma " + pollId);
		}

		return poll;
	}

	/**
	 * Lay danh sach cac option ma msisdn da tung chon o 1 poll cu the
	 * 
	 * @param msisdn
	 *            co the null
	 * @param pollId
	 *            co the null
	 * @param optionIds
	 *            co the null
	 * @return DS cac lua chon ma msisdn tung chon
	 * @throws Exception
	 */
	public List<PollVoter> getVotersByPoll(String msisdn, String pollId, List<String> optionIds) throws Exception {
		Criteria c = new Criteria();
		if (StringUtils.isNotBlank(msisdn))
			c.and("msisdn").is(msisdn);
		if (StringUtils.isNotBlank(pollId))
			c.and("pollId").is(pollId);
		if (optionIds != null && !optionIds.isEmpty()) {
			c.and("optionId").in(optionIds);
		}
		Query query = new Query(c);
		query.fields().include("optionId").include("timestamp").exclude("id");
		List<PollVoter> voters = mongoDB_Superapp.find(query, PollVoter.class);
		return voters;
	}

	public long countVotersByPoll(String msisdn, String pollId, List<String> optionIds) throws Exception {
		logger.debug("Start countVotersByPoll " + msisdn + ":" + pollId + ":" + optionIds);

		Criteria c = new Criteria();
		if (StringUtils.isNotBlank(msisdn))
			c.and("msisdn").is(msisdn);
		if (StringUtils.isNotBlank(pollId))
			c.and("pollId").is(pollId);
		if (optionIds != null && !optionIds.isEmpty()) {
			c.and("optionId").in(optionIds);
		}

		Query query = new Query(c);

		long count = mongoDB_Superapp.count(query, "voters");
		return count;
	}

	/*
	 * Khi nguoi dung thay doi lua chon:
	 * 
	 */
	public void removeVoter(String msisdn, Poll poll, List<String> votes) throws Exception {
		// 1. Xoa ban ghi cua bang PollVoter theo msisdn
		// Query query = new Query();
		// Criteria c = new Criteria();
		// if (StringUtils.isNotBlank(msisdn))
		// c.all(Criteria.where("msisdn").is(msisdn));
		//
		// if (poll != null)
		// c.all(Criteria.where("pollId").in(poll.getId()));
		//
		// if (!votes.isEmpty())
		// c.all(Criteria.where("optionId").in(votes));
		Criteria c = new Criteria();
		if (StringUtils.isNotBlank(msisdn))
			c.and("msisdn").is(msisdn);
		if (poll != null && StringUtils.isNotBlank(poll.getId()))
			c.and("pollId").is(poll.getId());
		if (votes != null && !votes.isEmpty())
			c.and("optionId").in(votes);

		Query query = new Query(c);
		mongoDB_Superapp.remove(query, PollVoter.class);

		/*
		 * 2.Xoa cac gia tri votes cua option cua 1 poll 2.1 Cap nhat la result
		 */
		if (poll != null) {
			List<PollOption> options = poll.getOptions();
			for (String vote : votes) {

				// Tim va cap nhat
				int index = options.indexOf(new PollOption(vote));
				if (index != -1) {
					PollOption option = options.get(index);
					List<String> voterMsisdns = option.getVoters();
					long amount = 0;
					if (voterMsisdns != null) {
						voterMsisdns.remove(msisdn);

						amount = voterMsisdns.size();
						option.setResult(amount);
					}

					logger.info(LOG_PREFIX + "Giam index " + amount + " : " + option.getResult());
				}
			}

			poll.setOptions(options);
			mongoDB_Superapp.save(poll);
		}

	}

	public void addVoter(String msisdn, Poll poll, List<String> votes) throws RecordExistException, Exception {

		// Kiem tra de tranh sai sot
		// long rs = countVotersByPoll(msisdn, poll.getId(), votes);
		// if (rs > 0 && votes.size() > 0) {
		// StringBuilder sb = new StringBuilder(msisdn).append(" da tung chon
		// phuong an ").append(votes)
		// .append(" cua mau binh chon ").append(poll.getId()).append(" roi!");
		// throw new RecordExistException(sb.toString());
		// }

		List<PollVoter> voters = new ArrayList<PollVoter>(0);
		List<PollOption> options = poll.getOptions();
		for (String optId : votes) {
			voters.add(0, new PollVoter(msisdn, poll.getId(), optId, new Date().getTime()));

			// Tim va cap nhat
			int index = options.indexOf(new PollOption(optId));
			if (index != -1) {
				PollOption option = options.get(index);
				List<String> voterMsisdns = option.getVoters();
				if (voterMsisdns == null)
					voterMsisdns = new ArrayList<String>();

				voterMsisdns.add(0, msisdn);

				// Dem tat ca lan vote
				List<String> filterOpts = new ArrayList<String>();
				filterOpts.add(optId);
				long amount = countVotersByPoll(null, poll.getId(), filterOpts);
				// +1 = optId vua moi them ben tren
				option.setResult(amount + 1);
				option.setVoters(voterMsisdns);
				options.set(index, option);
				logger.info(LOG_PREFIX + "Tang index len " + amount + " : " + option.getResult());
			}
		}

		poll.setOptions(options);
		mongoDB_Superapp.save(poll);

		mongoDB_Superapp.insert(voters, PollVoter.class);
	}

	public List<PollOption> createNewListOptions(List<String> options) {
		List<PollOption> opts = new ArrayList<PollOption>(0);
		for (String opt : options) {
			opts.add(new PollOption(opt, 0));
		}
		return opts;
	}

}
