package com.ringme.superapp.api.dao.hbase;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.hbase.entity.HistoryInvite;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Service
public class HistoryInviteHelper {
//	private static final String HISTORY_INVITE_TABLE = "mc_history_invite";
//	private static final byte[] INFO = "i".getBytes();
//	private static final byte[] SOURCE_KEY_QUALIFIER = "s".getBytes();
//	private static final byte[] NICKNAME_KEY_QUALIFIER = "n".getBytes();
//	private static final byte[] AVATAR_KEY_QUALIFIER = "a".getBytes();

	private static Logger logger = LogManager.getLogger(HistoryInviteHelper.class);
//	private   Connection conn = null;
//	private   Configuration cfg;
	@Autowired
	private AppConfig appConfig;

	/**
	 * Initialization
	 */

	@PostConstruct
	public void initialize() {
//		logger.info("====> BEGIN HBASE INIT ...");
//		cfg = HBaseConfiguration.create();
//		cfg.set("hbase.zookeeper.quorum", appConfig.getHbaseQuorum());
//		cfg.set("zookeeper.znode.parent", appConfig.getHbaseZNodeName());
//		try {
//			conn = ConnectionFactory.createConnection(cfg);
//		} catch (IOException ex) {
//			logger.error("Initialization error", ex);
//		}
//        logger.info("====> END HBASE INIT");
	}
	public void addMemberInfo(String from, String to, String source, String nick_name, String avatar) {
		 
//		try {
//			table = conn.getTable(TableName.valueOf(HISTORY_INVITE_TABLE));
//			String _from  = StringUtils.leftPad(from, 20, "a");
//			String _to  = StringUtils.leftPad(to, 20, "a");
//			String _source  = StringUtils.leftPad(source, 20, "a");
//			byte[] rowKeyAsBytes = Bytes.toBytes(_from+_to+_source);
//			Put put = new Put(rowKeyAsBytes);
////			byte[] sourceToAsBytes = Bytes.toBytes(source);
//			byte[] nicknameAsBytes = Bytes.toBytes(nick_name);
//			byte[] avatarAsBytes = Bytes.toBytes(avatar);
////			put.addColumn(INFO, SOURCE_KEY_QUALIFIER, sourceToAsBytes);
//			put.addColumn(INFO, NICKNAME_KEY_QUALIFIER, nicknameAsBytes);
//			put.addColumn(INFO, AVATAR_KEY_QUALIFIER, avatarAsBytes);
//			table.put(put);
//		} catch (IOException e) {
//			logger.error("addMemberInfo::IOException", e);
//		} catch (Exception ex) {
//			logger.error("addMemberInfo::Exception", ex);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
	}
	public void deleteMemberInfo(String from, String to, String source) {
//		Table table = null;
//		try {
//			table = conn.getTable(TableName.valueOf(HISTORY_INVITE_TABLE));
//			String _from  = StringUtils.leftPad(from, 20, "a");
//			String _to  = StringUtils.leftPad(to, 20, "a");
//			String _source  = StringUtils.leftPad(source, 20, "a");
//			byte[] rowKeyAsBytes = Bytes.toBytes(_from+_to+_source);
//			Delete delete = new Delete(rowKeyAsBytes);
//			table.delete(delete);
//		} catch (IOException e) {
//			logger.error("deleteMemberInfo::IOException", e);
//		} catch (Exception ex) {
//			logger.error("deleteMemberInfo::Exception", ex);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
	}
	public List<HistoryInvite> getHistoryInvite(String msisdn) {
		 
		List<HistoryInvite> list = new ArrayList<HistoryInvite>();
//		try {
//			Scan scan=new Scan();
//			table = conn.getTable(TableName.valueOf(HISTORY_INVITE_TABLE));
//			String _from  = StringUtils.leftPad(msisdn, 20, "a");
//			byte[] start = Bytes.toBytes(_from);
//			Filter filter = new PrefixFilter(start);
//			scan.setFilter(filter);
//			ResultScanner results=table.getScanner(scan);
//			for (Result rr=results.next(); rr != null; rr=results.next()) {
//				byte[] rowKey = rr.getRow();
//				String to = Bytes.toString(rowKey, 20, 20);
////				String source = Bytes.toString(rr.getValue(INFO, SOURCE_KEY_QUALIFIER));
//				String source = Bytes.toString(rowKey, 40, 20);
//				String nickname = Bytes.toString(rr.getValue(INFO, NICKNAME_KEY_QUALIFIER));
//				String avatar = Bytes.toString(rr.getValue(INFO, AVATAR_KEY_QUALIFIER));
//				source = source.replace("aa", "").trim();
//				if(source.startsWith("a")){
//					source = source.replaceFirst("a", "").trim();
//				}
//				historyInvite = new HistoryInvite(msisdn, to.replace("a", "").trim(), source, nickname, avatar);
//				list.add(historyInvite);
//			}
//			results.close();
//		} catch (IOException e) {
//			logger.error("getHistoryInvite", e);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
		logger.info("------------->msisdn: "+msisdn+", list: "+list.size());
		return list;
	}
	public static void main(String[] args) {
		System.out.println("bbba".replaceFirst("a", "b"));
	}
}
