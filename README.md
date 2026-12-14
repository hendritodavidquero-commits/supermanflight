# Superman Flight (Fabric 1.21)

Mod de vuelo estilo Superman para Minecraft 1.21 (Fabric):

- Despegue desde el suelo.
- Aceleración gradual e inercia (si sueltas W sigues deslizándote; a baja velocidad te quedas flotando).
- La dirección sale de hacia dónde miras, pero la velocidad gira poco a poco (giros amplios a alta velocidad).
- Cámara cinematográfica: el FOV se abre con la velocidad y la cámara se inclina en los giros.
- Sin daño por caída mientras vuelas (también en servidores donde el mod esté instalado).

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

## Cómo conseguir el .jar

Este zip contiene el CÓDIGO FUENTE. Un .jar es un zip con el código ya compilado, así que
renombrar este zip a .jar NO funciona: hay que compilarlo primero.

### Opción A: en tu PC
1. Instala un JDK 21 o superior (por ejemplo Temurin: https://adoptium.net).
2. Abre una terminal en esta carpeta y ejecuta:
   - Windows:   `gradlew build`
   - Mac/Linux: `./gradlew build`
3. Tu mod queda en `build/libs/supermanflight-1.0.0.jar` (NO uses el que acaba en `-sources`).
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
(velocidades, aceleración, inercia, FOV, inclinación). Cambia los números y vuelve a compilar.
Si la cámara se inclina al revés en los giros, cambia `ROLL_SIGN` a `-1.0f`.

## Notas

- El FOV dinámico usa temporalmente la opción de FOV del juego y la restaura al dejar de volar.
- No incluye desenfoque de movimiento real (requiere shaders); el efecto lo dan el FOV y la inclinación.
- Licencia: CC0-1.0 (puedes hacer lo que quieras con él).
