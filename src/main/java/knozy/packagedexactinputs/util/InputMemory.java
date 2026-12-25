package knozy.packagedexactinputs.util;

import java.util.concurrent.ConcurrentHashMap;

import appeng.api.stacks.AEItemKey;

/**
 * The yes/no answers one pattern input gave for stored items, dropped after LIFETIME ticks so that
 * a /reload is still picked up. Only referenced from the appeng mixins, which are skipped without AE2.
 */
public record InputMemory(long from, ConcurrentHashMap<AEItemKey, Boolean> answers) {

	private static final long LIFETIME = 100;
	private static final int MAX_ANSWERS = 4096;

	/** The old memory while it is still fresh and not full, otherwise a new empty one. */
	public static InputMemory at(InputMemory old, long now) {
		return old != null && now >= old.from && now - old.from < LIFETIME && old.answers.size() < MAX_ANSWERS
				? old : new InputMemory(now, new ConcurrentHashMap<>());
	}
}
