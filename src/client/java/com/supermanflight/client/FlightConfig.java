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
	public static final double STEER_MIN = 0.04;   // piso del giro a máxima velocidad: nunca pierdes el control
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

	// ---- Vuelo supersónico ----
	/** Desde esta velocidad (bloques/tick) empieza el temblor de cámara y suena el estampido. 3.4 = 68 bloques/s. */
	public static final double SUPERSONIC_SPEED = 3.4;
	/** Temblor máximo de la cámara en grados (solo visual: no cambia hacia dónde apuntas ni cómo se maneja). */
	public static final float SHAKE_MAX_DEG = 0.7f;
	/** Estampido sónico (partícula + sonido) al cruzar a velocidad supersónica. */
	public static final boolean SONIC_BOOM_EFFECT = true;
	/** Sacudida extra que dura un instante al cruzar la barrera del sonido. */
	public static final float BOOM_SHAKE_BURST = 1.0f;
	/** Golpe de FOV extra al cruzar la barrera del sonido (grados). */
	public static final double BOOM_FOV_KICK = 10.0;

	// ---- Estela y partículas ----
	public static final boolean TRAIL_ENABLED = true;
	/** Velocidad mínima (bloques/tick) para que se dibuje la estela. */
	public static final double TRAIL_MIN_SPEED = 0.35;
	/** Velocidad mínima para las motas de viento que pasan delante de ti. */
	public static final double WIND_MIN_SPEED = 1.8;

	// ---- Idle (flotando) vs volando ----
	/** Por debajo de esta velocidad (bloques/tick) el personaje está en idle: flotando de pie. */
	public static final double IDLE_SPEED = 0.25;
	/** A partir de esta velocidad el personaje está en la postura completa de vuelo. */
	public static final double FLY_POSE_SPEED = 0.7;
	/** Rapidez de la transición idle <-> volando (más bajo = más lenta). */
	public static final float MOVE_BLEND_SPEED = 0.07f;

	// ---- Brazos en primera persona ----
	public static final boolean FIRST_PERSON_ARMS = true;
	/** Desplazamiento de los brazos en primera persona (hacia el centro, arriba, adelante) al VOLAR. */
	public static final float FP_FLY_X = 0.12f;
	public static final float FP_FLY_Y = 0.12f;
	public static final float FP_FLY_Z = -0.25f;
	/** Lo mismo en IDLE (flotando quieto): brazos más bajos y relajados. */
	public static final float FP_IDLE_X = 0.0f;
	public static final float FP_IDLE_Y = -0.05f;
	public static final float FP_IDLE_Z = 0.0f;

	// ---- Frenado en seco / aterrizaje heroico (tecla X) ----
	/** Cuánto se multiplica la velocidad cada tick durante el frenado en seco (0.5 = se corta a la mitad por tick). */
	public static final double HARD_BRAKE = 0.5;
	/** Cuántos ticks dura el frenado en seco tras pulsar la tecla. */
	public static final int BRAKE_TICKS = 8;
	/** Si vas más lento que esto, la tecla inicia la picada del aterrizaje heroico (en vez de frenar). */
	public static final double SLAM_ARM_SPEED = 0.5;
	/** Velocidad máxima de la picada (bloques/tick) y cuánto acelera hacia abajo cada tick. */
	public static final double SLAM_SPEED = 3.2;
	public static final double SLAM_ACCEL = 0.35;
	/** Activa el aterrizaje heroico automático: al tocar el suelo en picada hay impacto (sin daño de caída). */
	public static final boolean HEROIC_LANDING = true;
	/** Velocidad de caída mínima (bloques/tick) para que haya efecto de impacto. */
	public static final double HEROIC_MIN_IMPACT = 0.9;
	/** Partículas, sonido y sacudida de cámara al impactar. */
	public static final boolean IMPACT_EFFECT = true;
	/** Cuánto dura la pose de aterrizaje (en agacharse y levantarse), en segundos. */
	public static final float LANDING_POSE_SECONDS = 0.9f;
	/** Ticks que la cámara se queda en tercera persona tras un aterrizaje heroico, para verlo. */
	public static final int LANDING_CAMERA_TICKS = 18;
}
