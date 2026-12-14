package com.supermanflight.client;

/**
 * Todos los números "de sensación" del vuelo en un solo sitio.
 * Las velocidades están en BLOQUES POR TICK (1 tick = 1/20 s), así que multiplica por 20
 * para tener bloques por segundo. Cambia lo que quieras, vuelve a compilar y prueba.
 */
public final class FlightConfig {
	private FlightConfig() {}

	// ---- Velocidades máximas ----
	/** Velocidad de crucero (W). 2.2 b/tick = 44 bloques/s. */
	public static final double CRUISE_SPEED = 2.2;
	/** Velocidad con impulso (W + tecla de correr, Ctrl por defecto). 4.5 b/tick = 90 bloques/s. */
	public static final double BOOST_SPEED = 4.5;

	// ---- Aceleración (cuanto más bajo, más gradual) ----
	public static final double ACCEL = 0.028;
	public static final double BOOST_ACCEL = 0.050;

	// ---- Despegue desde el suelo ----
	/** Impulso vertical inicial al activar el vuelo estando en el suelo. */
	public static final double TAKEOFF_IMPULSE = 0.65;

	// ---- Inercia / frenado ----
	/** Si sueltas W a alta velocidad, multiplicas la velocidad por esto cada tick (más cerca de 1 = más inercia). */
	public static final double COAST_DRAG = 0.993;
	/** Por debajo de HOVER_THRESHOLD el freno es fuerte y te quedas flotando quieto. */
	public static final double HOVER_DRAG = 0.92;
	public static final double HOVER_THRESHOLD = 0.35;
	/** Freno activo con la tecla S. */
	public static final double BRAKE = 0.90;

	// ---- Empuje vertical (Espacio sube, Shift baja) ----
	public static final double VERTICAL_THRUST = 0.06;
	public static final double VERTICAL_MAX = 0.8;

	// ---- Giro: cuánto gira la velocidad hacia donde miras (menos = giros más amplios, más inercia) ----
	public static final double STEER_BASE = 0.16;
	public static final double STEER_MIN = 0.025;
	public static final double STEER_MAX = 0.14;

	// ---- Cámara cinematográfica ----
	/** Grados de FOV extra por cada bloque/tick de velocidad. */
	public static final double FOV_PER_SPEED = 9.0;
	/** FOV extra máximo (el FOV total nunca pasa de 110, límite de Minecraft). */
	public static final double FOV_MAX_EXTRA = 40.0;
	/** Inclinación máxima de la cámara en los giros, en grados. */
	public static final float MAX_ROLL = 25.0f;
	/** Cuánto se inclina por cada grado de giro de cámara por tick. Pon 0 para quitar la inclinación. */
	public static final float ROLL_PER_YAW = 1.2f;
	/** Si la inclinación te sale al revés, cambia a -1.0f */
	public static final float ROLL_SIGN = 1.0f;

	// ---- Vista de cámara al volar ----
	/** Al empezar a volar pasa solo a tercera persona (por detrás) y al aterrizar vuelve a la vista que tenías. */
	public static final boolean AUTO_THIRD_PERSON = true;

	// ---- Postura de vuelo del personaje ----
	/** Activa la postura de vuelo (cuerpo horizontal y brazos hacia adelante). */
	public static final boolean FLIGHT_POSE = true;
	/** Qué tan rápido se mezcla con la animación normal (0.12 = ~8 frames). Más bajo = transición más lenta. */
	public static final float POSE_BLEND_SPEED = 0.12f;
	/** Cuánto levanta la cabeza para mirar hacia adelante (radianes). */
	public static final float HEAD_BEND = 0.55f;
	/** Cuánto separa los brazos hacia los lados (radianes). 0 = totalmente juntos. */
	public static final float ARM_SPLAY = 0.08f;
}
