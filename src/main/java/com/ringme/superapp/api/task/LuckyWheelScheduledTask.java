package com.ringme.superapp.api.task;

import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class LuckyWheelScheduledTask {
	private ScheduledExecutorService executor;

	private static LuckyWheelScheduledTask helper = null;

	private static Object lock = new Object();

	private LuckyWheelScheduledTask() {
		executor = Executors.newScheduledThreadPool(200);
	}

	public static LuckyWheelScheduledTask getInstance() {
		if (helper == null) {
			synchronized (lock) {
				if (helper == null) {
					helper = new LuckyWheelScheduledTask();
				}
			}
		}
		return helper;
	}

	public void luckyWheelScheduleTask(Callable<Boolean> callable,
            long delay, TimeUnit unit) {
		executor.schedule(callable, delay, unit);
	}

	public void shutdown() {
		executor.shutdown();
	}
}
