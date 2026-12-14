package com.supermanflight.client;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Qué jugadores están volando (tú y los demás) y cuánto de "postura de vuelo" muestran ahora mismo (0..1). */
public final class FlightVisuals {
	private FlightVisuals() {}

	private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, Float> BLEND = new ConcurrentHashMap<>();

	public static void setFlying(UUID id, boolean flying) {
		if (flying) {
			FLYING.add(id);
		} else {
			FLYING.remove(id);
		}
	}

	public static boolean isFlying(UUID id) {
		return FLYING.contains(id);
	}

	/** true si este jugador vuela o todavía está saliendo de la postura de vuelo. */
	public static boolean isActive(UUID id) {
		return FLYING.contains(id) || BLEND.containsKey(id);
	}

	/** Acerca la mezcla un paso hacia 1 (volando) o hacia 0 (no volando) y devuelve el nuevo valor. */
	public static float advance(UUID id, boolean target) {
		float current = BLEND.getOrDefault(id, 0.0f);
		float next = target
			? Math.min(1.0f, current + FlightConfig.POSE_BLEND_SPEED)
			: Math.max(0.0f, current - FlightConfig.POSE_BLEND_SPEED);
		if (next <= 0.0f) {
			BLEND.remove(id);
		} else {
			BLEND.put(id, next);
		}
		return next;
	}

	public static void clear() {
		FLYING.clear();
		BLEND.clear();
	}
}
