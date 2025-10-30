package com.ringme.superapp.api.utils;
import com.ringme.superapp.api.dao.mongo.StoriesCollection;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

public class FtpUtil {
    private static final Logger logger = LogManager.getLogger(StoriesCollection.class);
    public static boolean uploadSingleFile(FTPClient ftpClient,
                                           String localFilePath, String remoteFilePath) throws IOException {
        File localFile = new File(localFilePath);

        InputStream inputStream = new FileInputStream(localFile);
        try {
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
            logger.info("upload file =======> :" + remoteFilePath);
            return ftpClient.storeFile(remoteFilePath, inputStream);
        } finally {
            inputStream.close();
        }
    }

    public static void uploadFile(FTPClient ftpClient,
                                  String remoteDirPath, String localParentDir, String remoteParentDir)
            throws IOException {

        logger.info("LISTING directory : " + localParentDir);
        logger.info("LISTING remote dir : " + remoteParentDir);
        File localDir = new File(localParentDir);
        logger.info("localDir " + localDir);
        String localFilePath = localDir.getAbsolutePath();
        logger.info("localFilePath " + localFilePath);
        //logger.info("About to upload the file: " + localFilePath);
        boolean uploaded = uploadSingleFile(ftpClient, localFilePath, remoteParentDir + "/" + localDir.getName());
        if (!uploaded) {
//                        logger.info("UPLOADED a file to: "  + remoteFilePath);
//                    } else {
            logger.info("COULD NOT upload the file: " + localFilePath);
        }
        logger.info("UPLOAD FILE SUCCESS => remote dir: " + remoteParentDir + "/" + localDir.getName() );
    }
}
