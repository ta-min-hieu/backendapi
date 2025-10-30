package com.ringme.superapp.api.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InfoMediaUtil {
    private static final Logger logger = LoggerFactory.getLogger(InfoMediaUtil.class);

    public static String getInfoOfFile(String path) {
        try {
            String commandTemplate = "/u01/app/supersim/tomcat-deploy-new/ffmpeg/ffmpeg-5.0-amd64-static/ffprobe -v quiet -print_format json -show_format -show_streams %PATH%";
            String command = commandTemplate.replace("%PATH%", path);
            logger.info(command);
            return ShellCommandUtil.executeCommand(command);
        } catch (Exception ex) {
            return "";
        }
    }
}
