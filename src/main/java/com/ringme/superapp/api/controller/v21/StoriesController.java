//package com.ringme.superapp.api.controller.v21;
//
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.google.gson.Gson;
//import com.google.gson.JsonObject;
//import com.ringme.superapp.api.config.AppConfig;
//import com.ringme.superapp.api.dao.hbase.ContactsHelper;
//import com.ringme.superapp.api.dao.mongo.StoriesCollection;
//import com.ringme.superapp.api.dao.mongo.entity.Stories;
//import com.ringme.superapp.api.dao.mongo.entity.StoryFile;
//import com.ringme.superapp.api.dao.mongo.entity.UploadFile;
//import com.ringme.superapp.api.dao.mongo.entity.ViewStories;
//import com.ringme.superapp.api.service.AuthenticationService;
//import com.ringme.superapp.api.service.StoryService;
//import com.ringme.superapp.api.utils.InfoMediaUtil;
//import com.ringme.superapp.api.utils.JsonResult;
//
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.context.WebApplicationContext;
//import org.springframework.web.multipart.MultipartFile;
//
//import javax.servlet.http.HttpServletRequest;
//import java.io.*;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.text.SimpleDateFormat;
//import java.util.*;
//
//@RequestMapping("/story")
//@RestController
//public class StoriesController {
//    private static final Logger logger = LogManager.getLogger(StoriesController.class);
//    @Autowired
//    private AppConfig config;
//
//    @Autowired
//    private StoriesCollection storiesCollection;
//
//    @Autowired
//    private ContactsHelper contactHelper;
//
//    @Autowired
//    private AuthenticationService authService;
//
//    @Autowired
//    private WebApplicationContext context;
//
//    @Autowired
//    private StoryService storyService;
//
//    @RequestMapping(value = "uploadStoryFile", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
//    public String uploadStoryFile(@ModelAttribute UploadFile model,
//                                  @RequestParam("timestamp") long timestamp,
//                                  @RequestParam(required = false, value = "security") String security,
//                                  HttpServletRequest request) throws IOException {
//        Long start = System.currentTimeMillis();
//
//        BufferedInputStream bis = null;
//        BufferedOutputStream bos = null;
//        String result = null;
////
//        try {
//            String file1, path1, thumbnail, fileName;
//            Date now = new Date();
//            String msisdn = model.getMsisdn();
//
////            if (StringUtils.isNotEmpty(security)) {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn, model.getType(), model.getContent());
////            }
//
//            MultipartFile multipartFile = model.getUploadfile();
//
//            if (multipartFile == null) {
//                return new JsonResult(-1, "upload fail 1 ").toString();
//            }
//            logger.info("Ok : 1");
//            if (multipartFile.getSize() > Long.parseLong(config.getMaxSizeFile()) * 1024 * 1024) {
//                logger.info(
//                        "[UPLOAD IMAGES]|FAIL|file " + msisdn + "|" + multipartFile.getOriginalFilename() + " too large");
//                return new JsonResult(-4, "file upload too large").toString();
//            }
//
//            Date date = new Date();
//            SimpleDateFormat formatter = new SimpleDateFormat("yyyy/MM/dd");
//            String strDate = formatter.format(date);
//            String datePath = "/" + strDate;
//
//            Path absoluteFileFolder = Paths.get(config.getMediaRootPath() + "/" + config.getStoryFileRelativePath() + "/" + datePath);
//            Path relativeFileFolder = Paths.get("/" + config.getStoryFileRelativePath() + "/" + datePath);
//
//            File foderFile = new File(absoluteFileFolder.toString());
//
//            if (!foderFile.exists()) {
//                foderFile.mkdirs();
//            }
//            String result1 = msisdn.replaceAll("[+]", "");
//            String input = result1 + "_" + System.currentTimeMillis();
//            logger.info("input : " + input);
//            Long t = null;
//            if ("image".equalsIgnoreCase(model.getType())) {
//                file1 = absoluteFileFolder.resolve(input + ".jpg").toString();
//                path1 = relativeFileFolder.resolve(input + ".jpg").toString();
//                fileName = input + ".jpg";
//                t = 5000L;
//            } else {
//                file1 = absoluteFileFolder.resolve(input + ".mp4").toString();
//                path1 = relativeFileFolder.resolve(input + ".mp4").toString();
//                fileName = input + ".mp4";
//
//            }
//            bis = new BufferedInputStream(multipartFile.getInputStream());
//            bos = new BufferedOutputStream(Files.newOutputStream(Paths.get(file1)));
//
//            byte[] bytesIn = new byte[4096];
//            int read = 0;
//            while ((read = bis.read(bytesIn)) != -1) {
//                bos.write(bytesIn, 0, read);
//            }
//            try {
//                if (bos != null) {
//                    bos.close();
//                }
//                if (bis != null) {
//                    bis.close();
//                }
//            } catch (Exception e) {
//                logger.error("[UPLOAD IMAGES]|FAIL|" + "|" + e.getMessage(), e);
//                result = new JsonResult(-1, "upload fail").toString();
//            }
//
//            if ("image".equalsIgnoreCase(model.getType())) {
//                thumbnail = path1;
//            } else {
//
//                thumbnail = datePath + "/" + fileName;
//                String output = absoluteFileFolder.resolve(fileName).toString();
//                logger.info("EXTRACT THUMB: " + file1 + " ==> " + output);
//                String out = InfoMediaUtil.getInfoOfFile(file1);
//                ObjectMapper objectMapper = new ObjectMapper();
//                JsonNode jsonNode = objectMapper.readTree(out);
//                String duration = jsonNode.findValue("streams").get(0).get("duration").asText();
//                double a = (Double.parseDouble(duration)) * 1000;
//                t = Math.round(a);
//                logger.info("duration:" + Math.round(a));
//            }
//
//            thumbnail = "/" + config.getServerNameNumber() + thumbnail;
//            StoryFile st = new StoryFile();
//            st.setContent(model.getContent());
//            st.setFile_path(path1);
//            st.setCreate_at(now);
//            st.setMsisdn(msisdn);
//            st.setType(model.getType());
//            st.setViewNumber(0);
//            st.setDuration(t);
//            st.setThumbnail(thumbnail);
//            long startTime = System.currentTimeMillis();
//            storiesCollection.saveStoryFile(st);
//
////            StoryService task = new StoryService(context, folder, fileName);
////            SyncTaskHelper.getInstance().executeTask(task);x
////            storyService.uploadFileToServer(folder, fileName);
//            long endTime = System.currentTimeMillis();
//            logger.info("startTime={} - endTime={} -> startTime - endTime = {}s ===> uploadFile", startTime, endTime, (endTime - startTime) / 1000);
//
//
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", 0);
//            obj.addProperty("desc", "upload successful");
//            obj.addProperty("ID", st.get_id());
//            result = obj.toString();
//            Long execute = System.currentTimeMillis() - start;
//            logger.info("[UPLOAD FILE]|SUCCESS|" + msisdn + "|" + st.get_id() + "|" + path1 + "|" + result + "|execute|" + execute);
//        } catch (Exception e) {
//            logger.error("[UPLOAD FILE]|FAIL|" + "|" + e.getMessage(), e);
//            result = new JsonResult(-1, "upload fail").toString();
//        }
//        return result;
//
//
//    }
//
//    @RequestMapping(value = "/uploadStory", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
//    public String uploadStory(@RequestParam("msisdn") String msisdn,
//                              @RequestParam("file_ids") String file_ids,
//                              @RequestParam("timestamp") long timestamp,
//                              @RequestParam(required = false, value = "security") String security,
//                              HttpServletRequest httpServletRequest) {
//        Long start = System.currentTimeMillis();
//        String result;
//        try {
//
//            Stories story = storiesCollection.checkBCollectionHasA(msisdn, msisdn);
//            logger.info("story1 up : " + story);
//            if (story != null) {
//                storyService.upStoryServer(story); //bạn bè cũng xem được story
//                storiesCollection.updateTimeStory(msisdn, msisdn);
//
//            } else {
//                story = new Stories();
//                story.setStoryOwner(msisdn);
//                story.setCreatedTime(System.currentTimeMillis());
//                story.setStoryUser(story.getStoryOwner());
//                logger.info("storyOwner={} , storyUser={}", story.getStoryOwner(), story.getStoryUser());
//                storyService.upStoryServer(story);
//                storiesCollection.saveStory(story);
//            }
//
////            BroadcastStoriesTask task = new BroadcastStoriesTask(story, contactHelper, storiesCollection);
////
////            SyncTaskHelper.getInstance().executeTask(task);
//
//
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", 0);
//            obj.addProperty("desc", "upload successful");
//            result = obj.toString();
//            Long execute = System.currentTimeMillis() - start;
//            logger.info("[UPLOAD STORY]|" + msisdn + "|" + result + "|execute|" + execute);
//        } catch (Exception e) {
//            logger.error("[UPLOAD STORY]|FAIL|" + "|" + e.getMessage(), e);
//            result = new JsonResult(-1, "upload fail").toString();
//        }
//        return result;
//    }
//
//
//    @RequestMapping(value = "/list", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> getListStoriesByUser(@RequestParam("msisdn") String msisdn,
//                                                  @RequestParam("timestamp") long timestamp,
//                                                  @RequestParam(required = false, value = "security") String security,
//                                                  @RequestParam("page") int page,
//                                                  @RequestParam("size") int size,
//                                                  HttpServletRequest request) {
////        String secApi = Test.getSecApi(headers);
////        if (StringUtils.isNotEmpty(security)) {
////            try {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn);
////            } catch (ReengNotAuthorizedException e) {
////                logger.error("getCustomer|ERROR|msisdn=" + msisdn, e);
////
////                JsonObject obj = new JsonObject();
////                obj.addProperty("errorCode",-1);
////                obj.addProperty("desc","Authentication Error");
////                return ResponseEntity.ok().body(obj.toString());
////            }
////        }
//        Long start = System.currentTimeMillis();
//        // TODO Burundi chua trien khai story
////        List<Stories> stories = storiesCollection.getAllStoriesByUser(msisdn, page, size);
//        List<Stories> stories = new ArrayList<>();
//        Long execute = System.currentTimeMillis() - start;
//        logger.info("[STORY_LIST]|" + msisdn + "|" + new Gson().toJson(stories) + "|execute|" + execute);
//        return ResponseEntity.ok().body(stories);
//    }
//
//    @RequestMapping(value = "/view", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> viewStories(@RequestParam("msisdn") String msisdn,
//                                         @RequestParam("fileID") String fileID,
//                                         @RequestParam("timestamp") long timestamp,
//                                         @RequestParam(required = false, value = "security") String security,
//                                         HttpServletRequest request) {
//
//        try {
////            String secApi = Test.getSecApi(headers);
////            if (StringUtils.isNotEmpty(security)) {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn, fileID);
////            }
//            Long start = System.currentTimeMillis();
//            ViewStories view = storiesCollection.findViewer(fileID, msisdn);
//            StoryFile storyFile = storiesCollection.getStoryFileById(fileID);
//            if (view == null && !msisdn.equals(storyFile.getMsisdn())) {
//                ViewStories viewStories = new ViewStories();
//                viewStories.setFileId(fileID);
//                viewStories.setUserId(msisdn);
//                viewStories.setTimeView(new Date());
//                logger.info("oke");
//                storiesCollection.saveViewStories(viewStories);
//                storiesCollection.increaseViewNumber(fileID);
//                logger.info("oke 1");
//            }
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", 0);
//            obj.addProperty("desc", "Sucesss!");
//            Long execute = System.currentTimeMillis() - start;
//            logger.info("[VIEW_LIST]|" + msisdn + "|" + obj.toString() + "|execute|" + execute);
//            return ResponseEntity.ok().body(obj.toString());
//        } catch (Exception e) {
//            logger.error("Fail" + e.getMessage(), e);
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", -1);
//            obj.addProperty("desc", "Fail");
//            return ResponseEntity.ok().body(obj.toString());
//        }
//    }
//
//    @RequestMapping(value = "/storyViewerList", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> storyViewerList(@RequestParam("msisdn") String msisdn,
//                                             @RequestParam("file_id") String file_id,
//                                             @RequestParam("timestamp") long timestamp,
//                                             @RequestParam(required = false, value = "security") String security,
//                                             HttpServletRequest request) {
////        String secApi = Test.getSecApi(headers);
////        if (StringUtils.isNotEmpty(security)) {
////            try {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn);
////            } catch (ReengNotAuthorizedException e) {
////                logger.error("getCustomer|ERROR|msisdn=" + msisdn, e);
////
////                JsonObject obj = new JsonObject();
////                obj.addProperty("errorCode",-1);
////                obj.addProperty("desc","Authentication Error");
////                return ResponseEntity.ok().body(obj.toString());
////            }
////        }
//        Long start = System.currentTimeMillis();
//        List<ViewStories> viewStories1 = storiesCollection.findViewStoriesById(file_id);
//        Map<String, Object> map = new HashMap<>();
//        map.put("errorCode", 0);
//        map.put("desc", "Success");
//        map.put("data", viewStories1);
//        Long execute = System.currentTimeMillis() - start;
//        logger.info("[STORY_VIEW]|" + msisdn + "|" + new Gson().toJson(viewStories1) + "|execute|" + execute);
//        return ResponseEntity.ok().body(map);
//    }
//
//    @RequestMapping(value = "/removeStory", method = RequestMethod.POST, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> removeStoriesById(@RequestParam("msisdn") String msisdn,
//                                               @RequestParam("file_id") String file_id,
//                                               @RequestParam("timestamp") long timestamp,
//                                               @RequestParam(required = false, value = "security") String security,
//                                               HttpServletRequest request) {
//
////        String secApi = Test.getSecApi(headers);
////        if (StringUtils.isNotEmpty(security)) {
////            try {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn, file_id);
////            } catch (ReengNotAuthorizedException e) {
////                logger.error("getCustomer|ERROR|msisdn=" + msisdn, e);
////
////                JsonObject obj = new JsonObject();
////                obj.addProperty("errorCode",-1);
////                obj.addProperty("desc","Authentication Error");
////                return ResponseEntity.ok().body(obj.toString());
////            }
////        }
//        try {
//            Long start = System.currentTimeMillis();
//            storiesCollection.deleteStoryById(file_id);
//            List<StoryFile> storyFiles = storiesCollection.getListStoryFileByMsisdn(msisdn);
//            if (storyFiles.size() == 0) {
//                storiesCollection.removeStoriesByUser(msisdn);
//            }
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", 0);
//            obj.addProperty("desc", "Success!");
//            Long execute = System.currentTimeMillis() - start;
//            logger.info("RemoveStories|Success" + execute);
//            return ResponseEntity.ok().body(obj.toString());
//
//        } catch (Exception e) {
//            logger.error("Fail " + e.getMessage(), e);
//            JsonObject obj = new JsonObject();
//            obj.addProperty("errorCode", -1);
//            obj.addProperty("desc", "Fail ");
//            return ResponseEntity.ok().body(obj.toString());
//        }
//    }
//
//
//    @RequestMapping(value = "/check", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> CheckStories(@RequestParam("file_id") String file_id,
//                                          HttpServletRequest request) {
//        Integer i = storiesCollection.checkStories(file_id);
//        logger.info("checker:" + i);
//        JsonObject object = new JsonObject();
//        object.addProperty("code", 200);
//        object.addProperty("mes", "Success");
//        if (i == 0) {
//            object.addProperty("desc", -1);
//        } else {
//            object.addProperty("desc", 1);
//        }
//        return ResponseEntity.ok().body(object.toString());
//    }
//
//    @RequestMapping(value = "/list/v2", method = RequestMethod.GET, produces = "application/json;charset=utf-8")
//    public ResponseEntity<?> getListStoriesByUserV2(@RequestParam("msisdn") String msisdn,
//                                                    @RequestParam("timestamp") long timestamp,
//                                                    @RequestParam("msisdnOwner") String msisdnOwner,
//                                                    @RequestParam(required = false, value = "security") String security,
//                                                    @RequestParam("page") int page,
//                                                    @RequestParam("size") int size,
//                                                    HttpServletRequest request) {
////        String secApi = Test.getSecApi(headers);
////        if (StringUtils.isNotEmpty(security)) {
////            try {
////                authService.checkAuthenV2("subsVas", secApi, timestamp, security, msisdn);
////            } catch (ReengNotAuthorizedException e) {
////                logger.error("getCustomer|ERROR|msisdn=" + msisdn, e);
////
////                JsonObject obj = new JsonObject();
////                obj.addProperty("errorCode",-1);
////                obj.addProperty("desc","Authentication Error");
////                return ResponseEntity.ok().body(obj.toString());
////            }
////        }
//        Long start = System.currentTimeMillis();
//
//        Stories stories = storiesCollection.getStoryByMsisdn(msisdnOwner, page, size);
//        Long execute = System.currentTimeMillis() - start;
//        logger.info("getListStoriesByUserV2|" + msisdn + "|Owner|" + msisdnOwner + "|" + "|execute|" + execute);
//        return ResponseEntity.ok().body(stories);
//    }
//}
