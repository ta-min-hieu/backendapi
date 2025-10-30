package com.ringme.superapp.api.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.util.Locale;

/**
 * Handles requests for the application home page.
 */
@Controller
public class HomeController {

    // private static final Logger logger =
    // LoggerFactory.getLogger(HomeController.class);
    //
    /**
     * Simply selects the home view to render by returning its name.
     */
    // private static final Logger logger =
    // LogManager.getLogger(HomeController.class);
    private static Logger logger = LogManager.getLogger(HomeController.class);
     @RequestMapping(value = "/", method = RequestMethod.GET)
    @ResponseBody
    public String home(Locale locale, Model model, HttpServletRequest request) {
        try {
            // logger.info(request.toString());

            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            // logger.error("CLIENT_IP_HEADER: " + e.toString());
            return "OK";
        }
    }

}
