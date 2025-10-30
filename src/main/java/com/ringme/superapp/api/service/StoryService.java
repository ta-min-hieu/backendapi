package com.ringme.superapp.api.service;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.hbase.ContactsHelper;
import com.ringme.superapp.api.dao.mongo.StoriesCollection;
import com.ringme.superapp.api.dao.mongo.entity.Contact;
import com.ringme.superapp.api.dao.mongo.entity.Stories;
import com.ringme.superapp.api.utils.FtpUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.net.ftp.FTPClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

@Service
@Slf4j
public class StoryService {
    @Autowired
    private AppConfig config;

    @Autowired
    private ContactsHelper contactsHelper;
    @Autowired
    private StoriesCollection storiesCollection;

    @Async
    public void uploadFileToServer(String folder, String fileName) {
        FTPClient ftpClient = new FTPClient();
        log.info("filePath: {}", folder + "/" + fileName);
        try {
            // connect and login to the server
            ftpClient.connect(config.getFtpServer(), Integer.parseInt(config.getFtpPort()));
            ftpClient.login(config.getFtpUsername(), config.getFtpPassword());

            // use local passive mode to pass firewall
            ftpClient.enterLocalPassiveMode();

            String localDirPath = config.getLocalDirPath() + folder + "/" + fileName;
            String remoteDirPath = config.getRemoteDirPath() + folder;
            log.info("localDirPath: {} ==> remoteDirPath: {}", localDirPath, remoteDirPath);

            try {

                ftpCreateDirectoryTree(ftpClient, remoteDirPath); // loi
//                ftpClient.changeToParentDirectory();
                log.info("REMOTE PWD: {}", ftpClient.printWorkingDirectory());
                FtpUtil.uploadFile(ftpClient, "", localDirPath, remoteDirPath); // loi
                // TODO: create image , video -> vcs_medias

                File localFile = new File(localDirPath);
                FileUtils.deleteQuietly(localFile);
//
//                String mediaLink = "/" + remoteDirPath+ "/playlist.m3u8";
//                HttpHeaders headers = new HttpHeaders();
//                headers.setContentType(MediaType.APPLICATION_JSON);
//                HttpEntity<String> request = new HttpEntity<>("", headers);
//                log.info("URI: {}", config.getUploadFtpDoneUrl());
//                String urlTemplate = UriComponentsBuilder.fromHttpUrl(config.getUploadFtpDoneUrl())
//                        .queryParam("liveId", liveId)
//                        .queryParam("mediaLink", mediaLink)
//                        .encode().toUriString();
//                ResponseEntity<String> ret = restTemplate.exchange(urlTemplate, HttpMethod.POST, request, String.class);
//
//                if (ret.getStatusCode() == HttpStatus.OK) {
//                    log.info("Response: {}", ret.getBody());
//                }

            } catch (Exception e) {
                log.info(e.getMessage(), e);
            }
            // log out and disconnect from the server
            ftpClient.logout();
            ftpClient.disconnect();
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
    }

    public void upStoryServer(Stories story) {
        try {
            List<Contact> contacts = contactsHelper.getListSubscriberOfContact(story.getStoryOwner());
            for (Contact cnt : contacts) {
                if (this.storiesCollection.checkBCollectionHasA(cnt.getSubcriber(), story.getStoryOwner()) != null) {
                    this.storiesCollection.updateTimeStory(cnt.getSubcriber(), story.getStoryOwner());
                } else {
                    Stories st = new Stories(story);
                    st.setStoryUser(cnt.getSubcriber());
                    st.setCreatedTime(System.currentTimeMillis());
                    this.storiesCollection.saveStory(st);
                }
            }
        } catch (Exception e) {
            log.info(e.getMessage());
        }

    }

    //    public static void main(String[] args) {
//        String[] directories = "/vcs_medias/kakoak/story/2023/02/16/096377299_1676535536316.jpg".split("/");
//        System.out.println("------------------------------------------------");
//        System.out.println(Arrays.toString(directories));
//    }
    private void ftpCreateDirectoryTree(FTPClient client, String dirTree) throws IOException {

        //tokenize the string and attempt to change into each directory level.  If you cannot, then start creating.
        String[] directories = dirTree.split("/");
        log.info("dirTree : " + dirTree);

        for (String dir : directories) {
            if (!Objects.equals(dir, "") && !client.changeWorkingDirectory(dir)) {
                log.info("dir : " + dir);
                if (!client.makeDirectory(dir)) {
                    throw new IOException("Unable to create remote directory '" + dir + "'.  error='" + client.getReplyString() + "'");
                }
                if (!client.changeWorkingDirectory(dir)) {
                    throw new IOException("Unable to change into newly created remote directory '" + dir + "'.  error='" + client.getReplyString() + "'");
                }
            }
        }
    }
}
