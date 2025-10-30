package com.ringme.superapp.api.helper;

public class ContactCollectionHelper {

//    private ExecutorService executor;
//
//    public ExecutorService getExecutor() {
//        return executor;
//    }
//
//    public void setExecutor(ExecutorService executor) {
//        this.executor = executor;
//    }
//
//    private static ContactCollectionHelper helper;
//
//    private static Object lock = new Object();
//
//    private ContactCollectionHelper() {
//        executor = Executors.newFixedThreadPool(ReengConfig.CONTACT_THREAD_POOL_SIZE);
//    }
//
//    public static ContactCollectionHelper getInstance() {
//        if (helper == null) {
//            synchronized (lock) {
//                if (helper == null) {
//                    helper = new ContactCollectionHelper();
//                }
//            }
//        }
//        return helper;
//    }
//
//    public void executeTask(ContactTask task) {
//        executor.execute(task);
//    }
}
