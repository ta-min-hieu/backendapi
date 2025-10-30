package com.ringme.superapp.api.service;

import com.google.gson.Gson;
import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.FileUpload;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

@Service
@Log4j2
public class FileUploadService {
    @Autowired
    private AppConfig appConfig;

    public FileUpload uploadFile(String msisdn, MultipartFile file, String type, String group_id) {
        long start = System.currentTimeMillis();
        try {
            String file_name = file.getOriginalFilename();
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + file_name + "|START");
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
            String date_string = sdf.format(new Date());
            assert file_name != null;
            int i = file_name.lastIndexOf('.');
            String extension = "";
            if (i > 0) {
                extension = file_name.substring(i + 1);
            }
            String new_file_name = UUID.randomUUID().toString();

            String media_path = appConfig.getUserUploadRelativePath() + "/" + date_string + "/" + new_file_name + "." + extension;
            // create folder
            Files.createDirectories(Paths.get(appConfig.getMediaRootPath() + "/" + appConfig.getUserUploadRelativePath() + "/" + date_string));
            File media_file = new File(Paths.get(appConfig.getMediaRootPath() + "/" + media_path).toString());
            // save file
            file.transferTo(media_file);
            FileUpload fileUpload = new FileUpload();
            fileUpload.setMedia_path(media_path);
            fileUpload.setGroup_id(group_id);
            fileUpload.setMsisdn(msisdn);
//            String contentType = file.getContentType();
//            log.info("uploadFile|Msisdn|" + msisdn + "|ContentType|" + contentType);
            if ("image".equalsIgnoreCase(type)) {
                fileUpload.setThumb(media_path);
                fileUpload.setType("image");
            } else if ("shareVideo".equalsIgnoreCase(type)) {
                String thumb = appConfig.getUserUploadRelativePath() + "/" + date_string + "/" + new_file_name + ".jpg";
                double duration = 1;
                try {

                    duration = getVideoDuration(Paths.get(appConfig.getMediaRootPath() + media_path).toString());
                } catch (Exception e) {
                    log.error("FilePath|" + media_path + "|Duration Error");
                }
                String command = String.format("ffmpeg -ss %s -i %s -frames:v 1 %s", String.valueOf(duration / 2), Paths.get(appConfig.getMediaRootPath() + media_path).toString(), Paths.get(appConfig.getMediaRootPath() + thumb));
                log.info("uploadFile|Msisdn|" + msisdn + "|Command|" + command);
                Process process = Runtime.getRuntime().exec(command);
                int exitCode = process.waitFor();
                if (exitCode == 0) {
                    fileUpload.setType("video");
                    fileUpload.setThumb(thumb);
                } else {
                    log.info("uploadFile|Msisdn|" + msisdn + "|Failed to extract frame|");
                }
            } else {
                fileUpload.setType("file");
                fileUpload.setThumb("");
            }
//            fileUploadDao.saveFileUpload(fileUpload, type);
            long proc = System.currentTimeMillis() - start;
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + file_name + "|ExecuteTime|" + proc);
            return fileUpload;
        } catch (Exception e) {
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + new Gson().toJson(file) + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public FileUpload uploadGroupAvatar(String msisdn, MultipartFile file, String type, String group_id) {
        long start = System.currentTimeMillis();
        try {
            String file_name = file.getOriginalFilename();
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + file_name + "|START");
//            LocalDate now = LocalDate.now();
//            DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyyMM");
//            String date_string = now.format(format);
            assert file_name != null;
            int i = file_name.lastIndexOf('.');
            String extension = "";
            if (i > 0) {
                extension = file_name.substring(i + 1);
            }

            String new_file_name = ReengUtils.encryptMD5(group_id);
            StringBuilder group_index = new StringBuilder();
            for (int s = 0; s < 6; s = s + 2) {
                group_index.append("/").append(new_file_name.subSequence(s, s + 2));
            }

            String media_path = appConfig.getGroupAvatarRelativePath() + "/" + group_index + "/" + new_file_name + "." + extension;
            // create folder
            Files.createDirectories(Paths.get(appConfig.getMediaRootPath() + "/" + appConfig.getGroupAvatarRelativePath() + "/" + group_index + "/"));
            File media_file = new File(Paths.get(appConfig.getMediaRootPath() + "/" + media_path).toString());
            // save file
            file.transferTo(media_file);
            FileUpload fileUpload = new FileUpload();
            fileUpload.setMedia_path(media_path + "?t=" + start);
            fileUpload.setGroup_id(group_id);
            fileUpload.setMsisdn(msisdn);

            long proc = System.currentTimeMillis() - start;
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + file_name + "|ExecuteTime|" + proc);
            return fileUpload;
        } catch (Exception e) {
            log.info("uploadFile|Msisdn|" + msisdn + "|Group_id|" + group_id + "|Type|" + type + "|File|" + new Gson().toJson(file) + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    private boolean isImage(String contentType) {
        return contentType != null && (
                contentType.equals("image/jpeg") ||
                        contentType.equals("image/jpg") ||
                        contentType.equals("image/png") ||
                        contentType.equals("image/gif") ||
                        contentType.equals("image/bmp") ||
                        contentType.equals("image/webp"));
    }

    private boolean isVideo(String contentType) {
        log.info("isVideo|ContentType|" + contentType);
        return contentType != null && (
                contentType.equals("video/x-msvideo") ||
                        contentType.equals("video/mp4") ||
                        contentType.equals("video/mpeg") ||
                        contentType.equals("video/ogg") ||
                        contentType.equals("video/mp2t") ||
                        contentType.equals("video/webm") ||
                        contentType.equals("video/3gpp") ||
                        contentType.equals("video/3gpp2"));
    }

    public static double getVideoDuration(String videoPath) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "ffprobe", "-v", "error", "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1", videoPath);
        Process process = pb.start();
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String line = reader.readLine();
        process.waitFor();
        reader.close();
        return Double.parseDouble(line);
    }
}
