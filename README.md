# Superman Flight (Fabric 1.21)

Mod de vuelo estilo Superman para Minecraft 1.21 (Fabric):

- Despegue desde el suelo.
- Aceleración gradual e inercia (si sueltas W sigues deslizándote; a baja velocidad te quedas flotando).
- La dirección sale de hacia dónde miras, pero la velocidad gira poco a poco (giros amplios a alta velocidad).
- Cámara cinematográfica: el FOV se abre con la velocidad y la cámara se inclina en los giros.
- Sin daño por caída mientras vuelas (también en servidores donde el mod esté instalado).
- Postura de vuelo: cuerpo horizontal que sigue hacia dónde miras (en picada, de cabeza), brazos
  extendidos hacia adelante y piernas juntas. Se mezcla suavemente con la animación normal.
- Cámara automática: al despegar pasa sola a tercera persona (por detrás) y al aterrizar vuelve
  a la vista que tenías antes.
- Otros jugadores también ven tu postura de vuelo (el mod debe estar en el servidor y en sus clientes).
- Dos animaciones: IDLE (flotando de pie, brazos relajados, balanceo suave) cuando casi no te mueves, y
  VOLANDO (cuerpo horizontal, brazos hacia adelante) cuando vas rápido. Se mezclan según tu velocidad.
- Primera persona: se ven los dos brazos mientras vuelas (más bajos en idle, adelantados al volar).
- Vuelo supersónico: a velocidad máxima la cámara tiembla ligeramente (solo visual, el control no cambia) y
  al cruzar la barrera del sonido hay estampido sónico (partícula + sonido) con un golpe de FOV.
- Estela: hilo de energía y vapor detrás del personaje, chispas eléctricas a velocidad supersónica
  y motas de viento que pasan delante de ti.

## Controles

| Tecla | Acción |
|---|---|
| G | Activar / desactivar el vuelo (se puede cambiar en Opciones > Controles) |
| W | Acelerar hacia donde miras |
| Ctrl (correr) + W | Impulso: velocidad máxima mucho mayor |
| S | Frenar |
| Espacio / Shift | Subir / bajar en vertical (para flotar con precisión) |
| (soltar todo) | Inercia: te frenas poco a poco y acabas flotando |

Para aterrizar: baja hasta tocar el suelo sin pulsar W ni Espacio.

En primera persona (F5) se dibujan los dos brazos en lugar del cuerpo completo, y los objetos que
llevas en la mano no se ven mientras vuelas. Para llegar a la velocidad supersónica mantén Ctrl + W.

## Cómo conseguir el .jar

Este zip contiene el CÓDIGO FUENTE. Un .jar es un zip con el código ya compilado, así que
renombrar este zip a .jar NO funciona: hay que compilarlo primero.

### Opción A: en tu PC
1. Instala un JDK 21 o superior (por ejemplo Temurin: https://adoptium.net).
2. Abre una terminal en esta carpeta y ejecuta:
   - Windows:   `gradlew build`
   - Mac/Linux: `./gradlew build`
3. Tu mod queda en `build/libs/supermanflight-1.2.0.jar` (NO uses el que acaba en `-sources`).
   La primera vez tarda varios minutos porque descarga Minecraft y las librerías.

### Opción B: sin instalar nada (GitHub)
1. Crea un repositorio en GitHub y sube todo el contenido de esta carpeta (incluida `.github`).
2. Entra en la pestaña Actions: el workflow "build" compila solo.
3. Abre la ejecución terminada y descarga el artefacto "Artifacts": dentro está el .jar.

## Instalar

Pon el .jar en la carpeta `mods` junto con Fabric Loader y Fabric API para Minecraft 1.21.

### Servidor
Instala el mod en el servidor Y en los clientes, y pon `allow-flight=true` en `server.properties`
(si no, Minecraft expulsa a quien flote en el aire con "Flying is not enabled on this server").

## Ajustar la sensación del vuelo

Todo está en `src/client/java/com/supermanflight/client/FlightConfig.java`
(velocidades, aceleración, inercia, FOV, inclinación, cámara automática y postura de vuelo).
Cambia los números y vuelve a compilar. Por ejemplo:
- `AUTO_THIRD_PERSON = false` desactiva el cambio automático de cámara.
- `FLIGHT_POSE = false` desactiva la postura de vuelo.
- `ARM_SPLAY` separa o junta más los brazos; `HEAD_BEND` cambia cuánto levanta la cabeza.
- `SUPERSONIC_SPEED` y `SHAKE_MAX_DEG`: desde qué velocidad tiembla la cámara y cuánto (0 = sin temblor).
- `SONIC_BOOM_EFFECT = false` quita el estampido; `TRAIL_ENABLED = false` quita la estela.
- `IDLE_SPEED` / `FLY_POSE_SPEED`: velocidades a las que cambia entre idle y volando.
- `FP_FLY_*` / `FP_IDLE_*`: posición de los brazos en primera persona (si se ven muy altos o muy
  pegados, cambia estos números).
Si la cámara se inclina al revés en los giros, cambia `ROLL_SIGN` a `-1.0f`.

## Notas

- El FOV dinámico usa temporalmente la opción de FOV del juego y la restaura al dejar de volar.
- No incluye desenfoque de movimiento real (requiere shaders); el efecto lo dan el FOV y la inclinación.
- Licencia: CC0-1.0 (puedes hacer lo que quieras con él).
