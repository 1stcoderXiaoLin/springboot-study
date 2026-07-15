package com.example.springbootstudy;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.boot.context.event.SpringApplicationEvent;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;

/**
 * 启动事件的只读观察器。第一个事件早于日志系统初始化，因此这里有意使用 System.out。
 */
public final class StartupLifecycleListener implements ApplicationListener<ApplicationEvent> {

	private final AtomicInteger sequence = new AtomicInteger();
	private final List<String> recordedEvents = new CopyOnWriteArrayList<>();

	@Override
	public void onApplicationEvent(ApplicationEvent event) {
		if (!(event instanceof SpringApplicationEvent) && !(event instanceof ContextClosedEvent)) {
			return;
		}
		String eventName = event.getClass().getSimpleName();
		recordedEvents.add(eventName);
		System.out.printf("[lifecycle] %02d %s%n", sequence.incrementAndGet(), eventName);
	}

	public List<String> getRecordedEvents() {
		return List.copyOf(recordedEvents);
	}

}
