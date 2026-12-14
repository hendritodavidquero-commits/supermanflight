package com.supermanflight.client;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Qué jugadores están volando (tú y los demás) y cuánto de "postura de vuelo" muestran ahora mismo (0..1). */
public final class FlightVisuals {
	private FlightVisuals() {}

	private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, Float> BLEND = new ConcurrentHashMap<>();
	/** 0 = idle (flotando), 1 = volando en movimiento. */
	private static final Map<UUID, Float> MOVE = new ConcurrentHashMap<>();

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
			MOVE.remove(id);
		} else {
			BLEND.put(id, next);
		}
		return next;
	}

	/** Objetivo idle(0) / volando(1) según la velocidad real del jugador (funciona también con otros jugadores). */
	public static float moveTargetFor(Entity entity) {
		double dx = entity.getX() - entity.xo;
		double dy = entity.getY() - entity.yo;
		double dz = entity.getZ() - entity.zo;
		double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
		return (float) Mth.clamp((speed - FlightConfig.IDLE_SPEED) / (FlightConfig.FLY_POSE_SPEED - FlightConfig.IDLE_SPEED), 0.0, 1.0);
	}

	/** Acerca la mezcla idle/volando hacia el objetivo y devuelve el nuevo valor (0 idle .. 1 volando). */
	public static float advanceMove(UUID id, float target) {
		float current = MOVE.getOrDefault(id, 0.0f);
		float step = FlightConfig.MOVE_BLEND_SPEED;
		float next = current < target ? Math.min(target, current + step) : Math.max(target, current - step);
		MOVE.put(id, next);
		return next;
	}

	public static void clear() {
		FLYING.clear();
		BLEND.clear();
		MOVE.clear();
	}
}
