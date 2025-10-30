package com.ringme.superapp.api.task;

import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

public class SyncTaskHelper {
	private ExecutorService executor;

	private static SyncTaskHelper helper = null;

	private static Object lock = new Object();

	private SyncTaskHelper() {
		executor = Executors.newCachedThreadPool();
	}

	public static SyncTaskHelper getInstance() {
		if (helper == null) {
			synchronized (lock) {
				if (helper == null) {
					helper = new SyncTaskHelper();
				}
			}
		}
		return helper;
	}

	public void executeTask(Runnable task) {
		executor.execute(task);
	}

	public <T> List<Future<T>> invokeAll(Set<Callable<T>> callables)
			throws InterruptedException {
		return executor.invokeAll(callables, 1L, TimeUnit.MINUTES);
	}

	public <T> List<Future<T>> invokeAll(Set<Callable<T>> callables, long timeout, TimeUnit unit)
			throws InterruptedException {
		return executor.invokeAll(callables, timeout, unit);
	}

	public static class Pair {
		public static final String STICKY_KEY = "sticky";
		public static final String LISTROOM_KEY = "rooms";
		public String key;
		public Object object;

		public Pair(String key, Object object) {
			super();
			this.key = key;
			this.object = object;
		}

	}
}
