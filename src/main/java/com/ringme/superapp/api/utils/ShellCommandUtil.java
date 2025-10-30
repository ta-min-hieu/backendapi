package com.ringme.superapp.api.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class ShellCommandUtil {
    private static final Logger logger = LoggerFactory.getLogger(ShellCommandUtil.class);

    public static String executeCommand(String command) {
        StringBuffer output = new StringBuffer();

        Process p;
        try {
            p = Runtime.getRuntime().exec(command);
            p.waitFor();
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));

            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line + "\n");
            }
        } catch (Exception ex) {
            logger.error("ERR:"+ex,ex.getMessage());
        }

        return output.toString();
    }
}
