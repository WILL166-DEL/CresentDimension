package com.crescent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Runs multi-tick effects such as meteors, waves and black holes. */
public final class Tasks {
	/** Called once per tick with the tick number, starting at 0. Return false to stop early. */
	@FunctionalInterface
	public interface Step { boolean run(int tick); }

	private static final class Task {
		final Step step;
		final int length;
		int tick;
		Task(Step step, int length) { this.step = step; this.length = length; }
	}

	private static final List<Task> ACTIVE = new ArrayList<>();
	private static final List<Task> ADDED = new ArrayList<>();

	private Tasks() {}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ACTIVE.addAll(ADDED);
			ADDED.clear();
			for (Iterator<Task> it = ACTIVE.iterator(); it.hasNext();) {
				Task task = it.next();
				boolean more;
				try {
					more = task.step.run(task.tick++);
				} catch (RuntimeException e) {
					CrescentMod.LOGGER.error("A Crescent effect failed and was stopped", e);
					more = false;
				}
				if (!more || task.tick >= task.length) it.remove();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> { ACTIVE.clear(); ADDED.clear(); });
	}

	public static void run(int ticks, Step step) { ADDED.add(new Task(step, ticks)); }

	public static void later(int delay, Runnable action) {
		run(delay + 1, tick -> { if (tick == delay) action.run(); return true; });
	}
}
