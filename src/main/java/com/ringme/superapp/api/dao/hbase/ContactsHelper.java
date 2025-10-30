package com.ringme.superapp.api.dao.hbase;

import com.ringme.superapp.api.config.AppConfig;
import com.ringme.superapp.api.dao.mongo.entity.Contact;
import com.ringme.superapp.api.dao.mongo.entity.ContactMember;
import com.ringme.superapp.api.utils.ReengUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.CellUtil;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.*;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ContactsHelper {
    protected static final byte[] CONTACTS_CF = "c".getBytes();
    protected static final byte[] ROSTERUSRS_CF = "r".getBytes();

    private static Logger logger = LogManager.getLogger(ContactsHelper.class);
    private Connection conn = null;

    private Configuration cfg = null;
    @Autowired
    private AppConfig appConfig;


	@PostConstruct
	public void initialize() {
		logger.info("====> BEGIN HBASE INIT ...");
		cfg = HBaseConfiguration.create();
		cfg.set("hbase.zookeeper.quorum", appConfig.getHbaseQuorum());
		cfg.set("zookeeper.znode.parent", appConfig.getHbaseZNodeName());
		try {
			conn = ConnectionFactory.createConnection(cfg);
		} catch (IOException ex) {
			logger.error("Initialization error", ex);
		}
        logger.info("====> END HBASE INIT");
	}

    public void removeContactBySubscriber(String subcriber) {
        Table table = null;
        try {
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            List<Delete> deletes = new ArrayList<Delete>();
            Delete delete = null;
            /* step 1: get roster */
            byte[] subAsBytes = Bytes.toBytes(subcriber);
            Get get = new Get(subAsBytes);
            get.addFamily(CONTACTS_CF);
            Result result = table.get(get);
            List<Cell> cells = result.listCells();
            List<ContactMember> members = new ArrayList<ContactMember>();
            ContactMember member;
            if (cells != null) {
                for (Cell cell : cells) {
                    delete = new Delete(CellUtil.cloneQualifier(cell));
                    delete.addColumns(ROSTERUSRS_CF, subAsBytes);
                    deletes.add(delete);
                    member = new ContactMember(Bytes.toString(CellUtil.cloneValue(cell)),
                            Bytes.toString(CellUtil.cloneQualifier(cell)));
                    members.add(member);
                }
            }
            /* step 2: remove contact colum */
            delete = new Delete(Bytes.toBytes(subcriber));
            delete.addFamily(CONTACTS_CF);
            deletes.add(delete);
            /* step 3: execute delete */
            table.delete(deletes);

            // social.followers(subcriber, members, 0);
            // social.followeds(subcriber, members, 0);
        } catch (IOException e) {
            logger.error("removeContactBySubscriber with subscriber = " + subcriber, e);
        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
    }

    public void setContact(String owner, List<ContactMember> contacts) {
        /* step 1: delete */
        removeContactBySubscriber(owner);
        // removeContact(contact.getSubcriber());
        /* step 2: add contacts */
        addContactMember(owner, contacts);
    }

    /* return null if no cells in the result */
    public Contact getContactBySubscriber(String subcriber) {
        Table table = null;
        Contact contact = null;
        try {
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            Get get = new Get(Bytes.toBytes(subcriber));
            get.addFamily(CONTACTS_CF);
            Result result = table.get(get);
            List<Cell> cells = result.listCells();
            if (cells != null) {
                contact = new Contact(subcriber);
                for (Cell cell : cells) {
                    contact.addContactMember(new ContactMember(Bytes.toString(CellUtil.cloneValue(cell)),
                            Bytes.toString(CellUtil.cloneQualifier(cell))));
                }
            }
        } catch (IOException e) {
            logger.error("getContactBySubscriber with subscriber = " + subcriber, e);
        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
        return contact;
    }

    public List<ContactMember> getListContactMembers(String subcriber) {
        Contact contact = getContactBySubscriber(subcriber);
        return contact == null ? new ArrayList<ContactMember>() : contact.getContacts();
    }

//    public String getContactName(String subcriber, String contactMsisdn) throws IOException {
//        long start = System.currentTimeMillis();
//        Table table = null;
//        String otherContactName = null;
//        try {
//            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
//
//            Get get = new Get(subcriber.getBytes());
//            get.setFilter(new QualifierFilter(CompareOp.EQUAL, new BinaryComparator(contactMsisdn.getBytes())));
//            Result rs = table.get(get);
//            if (!rs.isEmpty()) {
//                byte[] contactNameByte = rs.getValue(CONTACTS_CF, contactMsisdn.getBytes());
//                otherContactName = Bytes.toString(contactNameByte);
//            }
//            table.close();
//        } catch (IOException e) {
//            logger.error("getContactName with subscriber = " + subcriber, e);
//        } finally {
//            if (table != null) {
//                try {
//                    table.close();
//                } catch (IOException ex) {
//                    logger.error("CloseTableError", ex);
//                }
//            }
//        }
//        long end = System.currentTimeMillis();
//        logger.info("getContactName END <GET> getContactName from Hbase" + subcriber + "|Result: " + contactMsisdn
//                + " |Take: " + (end - start));
//        return otherContactName;
//    }

    public List<Contact> getListSubscriberOfContact(String msisdn) {
        Table table = null;
        List<Contact> contacts = new ArrayList<Contact>();
        Contact contact = null;
        try {
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            Get get = new Get(Bytes.toBytes(msisdn));
            get.addFamily(ROSTERUSRS_CF);

            Result result = table.get(get);
            List<Cell> cells = result.listCells();
            if (cells != null) {
                contacts = new ArrayList<Contact>();
                for (Cell cell : cells) {
                    contact = new Contact(Bytes.toString(CellUtil.cloneQualifier(cell)));
                    contact.addContactMember(new ContactMember(Bytes.toString(CellUtil.cloneValue(cell)), msisdn));
                    contacts.add(contact);
                }
            }
        } catch (IOException e) {
            logger.error("getContactBySubscriber with subscriber = " + msisdn, e);
        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
        return contacts;
    }

    public void removeContactMemberBySubscriber(String subcriber, List<ContactMember> members) {
        Table table = null;
        try {
            List<Delete> deletes = new ArrayList<Delete>();
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            byte[] subAsBytes = Bytes.toBytes(subcriber);
            Delete subDel = new Delete(subAsBytes);
            Delete memDel = null;
            for (ContactMember contactMember : members) {
                byte[] memAsBytes = Bytes.toBytes(contactMember.getMsisdn());
                /* delete by roster */
                subDel.addColumns(CONTACTS_CF, memAsBytes);
                /* delete by roster */
                memDel = new Delete(memAsBytes);
                memDel.addColumns(ROSTERUSRS_CF, subAsBytes);
                deletes.add(memDel);
            }
            deletes.add(subDel);
            table.delete(deletes);
            // social.followers(subcriber, members, 0);
            // social.followeds(subcriber, members, 0);
        } catch (IOException e) {
            logger.error("removeContactBySubscriber with subscriber = " + subcriber, e);
        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
    }

    public void addContactMember(String owner, List<ContactMember> kakoakMembers) {
        if (kakoakMembers == null || kakoakMembers.size() == 0) {
            return;
        }
        Table table = null;
        try {
            List<Put> puts = new ArrayList<Put>();
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            byte[] subscriberAsBytes = Bytes.toBytes(owner);
            /* step 1: add contacts */
            Put put = new Put(subscriberAsBytes);
            Put putRoster = null;
            for (ContactMember contactMember : kakoakMembers) {
                if (ReengUtils.isNotEmpty(contactMember.getMsisdn())) {
                    String mName = ReengUtils.isNotEmpty(contactMember.getName()) ? contactMember.getName()
                            : contactMember.getMsisdn();
                    byte[] memberMsisdnAsBytes = Bytes.toBytes(contactMember.getMsisdn());
                    byte[] memberNameAsBytes = Bytes.toBytes(mName);
                    put.addColumn(CONTACTS_CF, memberMsisdnAsBytes, memberNameAsBytes);

                    /* step 2: add roster */
                    putRoster = new Put(memberMsisdnAsBytes);
                    putRoster.addColumn(ROSTERUSRS_CF, subscriberAsBytes, memberNameAsBytes);
                    puts.add(putRoster);

                }
            }
            puts.add(put);
            table.put(puts);

            // new add social
        } catch (IOException e) {
            logger.error("addContactMember::IOException with subscriber = " + owner + " members size = "
                    + kakoakMembers.size(), e);
        } catch (Exception ex) {
            logger.error("addContactMember::Exception", ex);
            logger.error("ERROR, SUB: " + owner + ", size: " + kakoakMembers.size());
            for (ContactMember m : kakoakMembers) {
                logger.error("sub: " + owner + ", msisdn: " + m.getMsisdn() + ", name: " + m.getName());
            }

        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
    }

//	public void removeContact(String subcriber) {
//		Table table = null;
//		try {
//			table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
//			Delete delete = new Delete(Bytes.toBytes(subcriber));
//			delete.addFamily(CONTACTS_CF);
//			table.delete(delete);
//		} catch (IOException e) {
//			logger.error("removeContactBySubscriber with subscriber = " + subcriber, e);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
//	}

//	public List<RosterUser> getRosterOfSubscriber(String subcriber) {
//		Table table = null;
//		List<RosterUser> rosterUsers = new ArrayList<RosterUser>();
//		try {
//			table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
//			Get get = new Get(Bytes.toBytes(subcriber));
//			get.addFamily(ROSTERUSRS_CF);
//			Result result = table.get(get);
//			List<Cell> cells = result.listCells();
//			if (cells != null) {
//				rosterUsers = new ArrayList<RosterUser>();
//				for (Cell cell : cells) {
//					RosterUser roster = new RosterUser(Bytes.toString(CellUtil.cloneQualifier(cell)),
//							Bytes.toString(CellUtil.cloneValue(cell)));
//					rosterUsers.add(roster);
//				}
//			}
//		} catch (IOException e) {
//			logger.error("getRosterOfSubscriber with subscriber = " + subcriber, e);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
//		return rosterUsers;
//	}

//	public void addSupervisor(String msisdn) {
//		Table table = null;
//		try {
//			String rowKey = "SUPERVISOR";
//
//			List<Put> puts = new ArrayList<Put>();
//			table = conn.getTable(TableName.valueOf(OM_OFFICAL_appConfig.getHbaseContactTableName()));
//			Put put = new Put(Bytes.toBytes(rowKey));
//			put.addColumn(ROSTERUSRS_CF, Bytes.toBytes(msisdn), Bytes.toBytes(1));
//			puts.add(put);
//			table.put(puts);
//
//		} catch (Exception ex) {
//			logger.error("addSupervisor with subscriber = " + msisdn, ex);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
//		putFollwerOfficalTable("SUPERVISOR", msisdn);
//	}

//	public void putFollwerOfficalTable(String row_key, String msisdn) {
//		Table table = null;
//		try {
//			table = conn.getTable(TableName.valueOf(FOLLWER_OFFICAL_TABLE));
//			List<Put> puts = new ArrayList<Put>();
//			Map<String, Put> map = new HashMap<String, Put>();
//			String prefix = msisdn.substring(0, 4);
//			String officalRow = row_key + ":" + def;
//			if (msisdn.startsWith("+670")) {
//				officalRow = row_key + ":" + "098";
//			} else {
//				for (int i = 0; i < PREFIX_PHONE_NUMBER.length; i++) {
//					if (prefix.contains(PREFIX_PHONE_NUMBER[i])) {
//						officalRow = row_key + ":" + PREFIX_PHONE_NUMBER[i];
//						break;
//					}
//				}
//			}
//
//			Put put = map.get(officalRow);
//			if (put == null) {
//				put = new Put(Bytes.toBytes(officalRow));
//				puts.add(put);
//				map.put(officalRow, put);
//			}
//			put.addColumn(INFO_CF, Bytes.toBytes(msisdn), Bytes.toBytes(1));
//			table.put(puts);
//
//		} catch (IOException e) {
//			logger.error("putFollwerOfficalTable", e);
//		} finally {
//			if (table != null) {
//				try {
//					table.close();
//				} catch (IOException e) {
//					logger.error("CloseTableError", e);
//				}
//			}
//		}
//	}

//    public void removeSupervisor(String msisdn) {
//        Table table = null;
//        try {
//            String rowKey = "SUPERVISOR";
//
//            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(),OM_OFFICAL_appConfig.getHbaseContactTableName()));
//            Delete delete = new Delete(Bytes.toBytes(rowKey));
//            delete.addColumns(ROSTERUSRS_CF, Bytes.toBytes(msisdn));
//            table.delete(delete);
//        } catch (Exception e) {
//            logger.error("removeSupervisor with subscriber = " + msisdn, e);
//        } finally {
//            if (table != null) {
//                try {
//                    table.close();
//                } catch (IOException e) {
//                    logger.error("CloseTableError ", e);
//                }
//            }
//        }
//    }

    public Map<String, String> getContactNames(String msisdn, List<String> contacts) {
        Map<String, String> contactNames = new HashMap<>();
        Table table = null;
        try {
            table = conn.getTable(TableName.valueOf(appConfig.getHbaseNamespace(), appConfig.getHbaseContactTableName()));
            Get get = new Get(Bytes.toBytes(msisdn));
            for (String c : contacts) {
                get.addColumn(CONTACTS_CF, (c.getBytes()));
            }
            Result result = table.get(get);
            List<Cell> cells = result.listCells();
            if (cells != null) {
                for (Cell cell : cells) {
                    contactNames.put(Bytes.toString(CellUtil.cloneQualifier(cell)),
                            Bytes.toString(CellUtil.cloneValue(cell)));
                }
            }
        } catch (IOException e) {
            logger.error("getContactNames", e);
        } finally {
            if (table != null) {
                try {
                    table.close();
                } catch (IOException e) {
                    logger.error("CloseTableError", e);
                }
            }
        }
        return contactNames;
    }
}
