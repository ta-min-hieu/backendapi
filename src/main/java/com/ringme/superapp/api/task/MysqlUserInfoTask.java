package com.ringme.superapp.api.task;

import com.ringme.superapp.api.dao.mysql.UsersDao;
import com.vdurmont.emoji.EmojiParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.context.WebApplicationContext;

import java.util.Date;

public class MysqlUserInfoTask implements Runnable {
	private static final Logger logger = LogManager.getLogger(MysqlUserInfoTask.class);
	private String username;
	private UsersDao userDao;
	private int action;
	private String mail_list;
	private String name;
	private int gender;
	private Date dateBirthday;
	private String facebookId;
	public MysqlUserInfoTask(WebApplicationContext context, String username, int action, 
			String mail_list, String name, int gender, Date dateBirthday, String facebookId) {
		this.username = username;
		this.action = action;
		this.mail_list = mail_list;
		this.name = name;
		this.gender = gender;
		this.dateBirthday = dateBirthday;
		this.facebookId = facebookId;
		this.userDao = context.getBean(UsersDao.class);
	}
	
	@Override
	public void run() {
		// TODO Auto-generated method stub
		try {
			long start = System.currentTimeMillis();
			switch (action) {
			case 1:
//				userDao.insertOrUpdateUserEmails(username, mail_list);
//				logger.info("[insertOrUpdateUserEmails] msisdn: " + username + "|ExecuteTime: " + (System.currentTimeMillis() - start));
				break;
			case 2:
				userDao.updateUserInfo(username, EmojiParser.parseToAliases(name), gender, dateBirthday, facebookId, "");
				logger.info("[updateUserInfo] msisdn: " + username + "|ExecuteTime: " + (System.currentTimeMillis() - start));
				break;	
			default:
				break;
			}	
		} catch (Exception e) {
			// TODO: handle exception
			logger.error("[MysqlUserInfo] action: " + action + "|username: " + username + "|mail_list: " 
			+ mail_list + "|name: " + name + "|gender: " + gender + "|dateBirthday: " + dateBirthday + "|facebookId: " + facebookId , e);
		}
		
	}

}
