package com.ringme.superapp.api.dao.mongo;

import com.mongodb.client.result.DeleteResult;
import com.ringme.superapp.api.dao.mongo.entity.Stories;
import com.ringme.superapp.api.dao.mongo.entity.StoryFile;
import com.ringme.superapp.api.dao.mongo.entity.ViewStories;
import com.ringme.superapp.api.exception.RecordNotFoundException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;


@Repository
public class StoriesCollection {
    private static final Logger logger = LogManager.getLogger(StoriesCollection.class);

    @Autowired
    @Qualifier("mongoDB_Superapp")
    private MongoTemplate mongoDB_Superapp;

    public void saveStoryFile(StoryFile s) {
        mongoDB_Superapp.insert(s, "storyfile");
    }

    public void saveStory(Stories story) {
        mongoDB_Superapp.insert(story, "stories");
    }

    public List<Stories> getAllStoriesByUser(String msisdn, int page, int size) {
        try {
            List<Stories> storiesList = new ArrayList<>();
            if (page < 1) {
                Query query = new Query(Criteria.where("storyUser").is(msisdn).and("storyOwner").is(msisdn));
                Stories st = mongoDB_Superapp.findOne(query, Stories.class, "stories");
                if (st != null) {
                    storiesList.add(0, st);
                } else {
                    Stories st2 = new Stories();
                    st2.setStoryUser(msisdn);
                    st2.setStoryOwner(msisdn);
                    st2.setCreatedTime(System.currentTimeMillis());
                    storiesList.add(0, st2);
                }
                Query query1 = new Query(Criteria.where("storyUser").is(msisdn).and("storyOwner").ne(msisdn));
                query1.limit(size - 1);
                query1.skip(page * size);
//                query1.with(new Sort(Sort.Direction.DESC, "createdTime"));
                query1.with(Sort.by(Sort.Direction.DESC, "createdTime"));
                List<Stories> stories1 = mongoDB_Superapp.find(query1, Stories.class);
                storiesList.addAll(stories1);

            } else {
                Query query2 = new Query(Criteria.where("storyUser").is(msisdn).and("storyOwner").ne(msisdn));
                query2.limit(page);
                query2.skip(page * size);
//                query2.with(new Sort(Sort.Direction.DESC, "createdTime"));
                query2.with(Sort.by(Sort.Direction.DESC, "createdTime"));
                List<Stories> stories2 = mongoDB_Superapp.find(query2, Stories.class);
                storiesList.addAll(stories2);
            }

            if (storiesList.size() == 0)
                return new ArrayList<>();
            for (Stories s : storiesList) {
                if (s.getStoryUser().equals(msisdn) && s.getStoryOwner().equals(msisdn)) {
                    s.setDetails(new ArrayList<>());
                }
                /*
                TODO doi domain
                * */
                s.setDomainFile("http://kakoakgames.ringme.vn/story");
                //query = new Query(Criteria.where("storyUser").is(msisdn));
                Query query1 = new Query(Criteria.where("msisdn").is(s.getStoryOwner()));
                List<StoryFile> detail = mongoDB_Superapp.find(query1, StoryFile.class, "storyfile");
                s.setDetails(detail);
            }
            return storiesList;
        } catch (Exception e) {
            logger.error("ERR:" + e.getMessage());
            return null;
        }
    }

    public void increaseViewNumber(String fileID) {

        Query query = new Query(Criteria.where("_id").is(new ObjectId(fileID)));

        Update update = new Update().inc("viewNumber", 1);

        mongoDB_Superapp.updateFirst(query, update, StoryFile.class, "storyfile");

    }

    public void saveViewStories(ViewStories v) {
        mongoDB_Superapp.save(v, "viewStories");
    }

    public List<ViewStories> findViewStoriesById(String file_id) {
        Query query = new Query(Criteria.where("fileId").is(file_id));
        return mongoDB_Superapp.find(query, ViewStories.class, "viewStories");
    }

    public ViewStories findViewer(String fileId, String userId) {
        Query query = new Query(Criteria.where("fileId").is(fileId).and("userId").is(userId));
        return mongoDB_Superapp.findOne(query, ViewStories.class, "viewStories");
    }

    public int checkStories(String file_id) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(file_id)));
            StoryFile storyFile = mongoDB_Superapp.findOne(query, StoryFile.class, "storyfile");
            if (storyFile != null) return 1;
        } catch (Exception e) {
            logger.error("ERR:" + e, e.getMessage());
        }
        return 0;
    }

    public void deleteStoryById(String file_id) throws RecordNotFoundException {
        Query query = new Query(Criteria.where("_id").is(new ObjectId(file_id)));
        DeleteResult dr = mongoDB_Superapp.remove(query, "storyfile");
        if (dr.getDeletedCount() == 0) throw new RecordNotFoundException("id not exist !!!");
    }

    public Stories checkBCollectionHasA(String userB, String userA) {
        Query query = new Query(Criteria.where("storyUser").is(userB).and("storyOwner").is(userA));
        return mongoDB_Superapp.findOne(query, Stories.class, "stories");

    }

    public void updateTimeStory(String subcriber, String storyOwner) {
        Query query = new Query(Criteria.where("storyUser").is(subcriber).and("storyOwner").is(storyOwner));

        Update update = new Update().set("createdTime", new Date());

        mongoDB_Superapp.updateFirst(query, update, Stories.class, "stories");

    }

    public List<StoryFile> getListStoryFileByMsisdn(String msisdn) {
        Query query = new Query(Criteria.where("msisdn").is(msisdn));
        return mongoDB_Superapp.find(query, StoryFile.class);
    }

    public void removeStoriesByUser(String msisdn) throws RecordNotFoundException {
        Query query = new Query(Criteria.where("storyOwner").is(msisdn));
        DeleteResult dr = mongoDB_Superapp.remove(query, "stories");
        if (dr.getDeletedCount() == 0) throw new RecordNotFoundException("user not exist !!!");
    }

    public StoryFile getStoryFileById(String id) {
        Query query = new Query(Criteria.where("_id").is(id));
        return mongoDB_Superapp.findOne(query, StoryFile.class, "storyfile");
    }

    public Stories getStoryByMsisdn(String msisdn, int page, int size) {
        try {
            Stories stories = new Stories();
            Query query = new Query(Criteria.where("storyUser").is(msisdn).and("storyOwner").is(msisdn));
            stories = mongoDB_Superapp.findOne(query, Stories.class, "stories");
            if (stories == null) {
                stories = new Stories();
                stories.setStoryUser(msisdn);
                stories.setStoryOwner(msisdn);
                stories.setCreatedTime(System.currentTimeMillis());
            }
            // TODO doi domain
            stories.setDomainFile("http://kakoakgames.ringme.vn/story");
            Query query1 = new Query(Criteria.where("msisdn").is(msisdn));
            List<StoryFile> detail = mongoDB_Superapp.find(query1, StoryFile.class, "storyfile");
            stories.setDetails(detail);

            return stories;
        } catch (Exception e) {
            logger.error("getStoryByMsisdn|Msisdn|" + msisdn + "|Exception|" + e.getMessage(), e);
            return new Stories();
        }
    }
}


