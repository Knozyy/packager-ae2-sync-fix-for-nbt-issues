package thelm.packagedexactinputs.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

/**
 * A few log lines that show, from a player's latest.log, whether AE2 plans reach our code and why a
 * stored item was or was not accepted. Each distinct message is logged once, at most LIMIT in all.
 */
public final class Diagnostics {

	public static final Logger LOGGER = LogUtils.getLogger();

	private static final int LIMIT = 200;
	private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

	private Diagnostics() {}

	/** Up to 12 keys of a counter with their amounts, NBT included. */
	public static String keys(appeng.api.stacks.KeyCounter counter) {
		StringBuilder sb = new StringBuilder("[");
		int n = 0;
		for(var entry : counter) {
			if(n++ >= 12) {
				sb.append(", ...");
				break;
			}
			if(n > 1) {
				sb.append(", ");
			}
			sb.append(entry.getLongValue()).append("x ").append(entry.getKey());
			if(entry.getKey() instanceof appeng.api.stacks.AEItemKey item && item.getTag() != null) {
				sb.append(item.getTag());
			}
		}
		return sb.append(']').toString();
	}

	public static void once(String message, Object... args) {
		if(SEEN.size() >= LIMIT) {
			return;
		}
		String key = message + '|' + String.join("|", java.util.Arrays.stream(args).map(String::valueOf).toList());
		if(SEEN.add(key)) {
			LOGGER.info("[PackagedExactInputs] " + message, args);
		}
	}
}
