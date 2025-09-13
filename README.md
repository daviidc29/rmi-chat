# rmi-chat

## David Santiago Castro

## Ejercicio 6 – Chat P2P con RMI: funcionalidad y solución

### Funcionalidad
– Aplicación de chat punto a punto donde cada participante actúa simultáneamente como servidor y como cliente mediante objetos remotos RMI.
– Publicación de un objeto remoto propio con un alias legible; descubrimiento del par consultando su alias en un registro RMI accesible por host y puerto.
– Intercambio de mensajes en ambos sentidos usando callbacks: al enviar un texto, el peer invoca remotamente el método de recepción del otro extremo, que lo muestra y lo almacena.
– Operación independiente de la secuencia de arranque: un peer puede quedar esperando sin conectarse de inmediato y enlazarse después cuando el otro esté disponible.
– Visibilidad clara de la autoría de los mensajes recibidos con un formato uniforme que incluye el nombre remoto.
– Comportamiento local cuando no hay remoto configurado: los envíos no fallan catastróficamente y el usuario es informado de que no existe destino conectado.

### Interfaz remota y contrato
– Definición de una interfaz remota minimalista con dos operaciones: recibir un mensaje (incluye el nombre del emisor) y exponer el nombre propio del endpoint.
– Lanzamiento de excepciones remotas en los métodos para reflejar fallos de red o del canal RMI y permitir un manejo explícito de errores por parte del cliente.
– Uso de tipos simples serializables (cadenas de texto) para asegurar compatibilidad y evitar problemas de serialización compleja.

### Estructura principal y estado
– Clase de peer que extiende la base de objetos remotos para exportarse automáticamente y poder recibir invocaciones entrantes.
– Mantenimiento de un alias local, una referencia remota opcional y un buzón de mensajes almacenado en una colección segura para concurrencia de lectura.
– Métodos de utilidad para publicar el propio endpoint en el registro RMI, enlazar con el par remoto por host, puerto y alias, y enviar mensajes invocando el callback.
– Impresión inmediata de los mensajes recibidos y almacenamiento en memoria para consultas o verificaciones posteriores.

### Registro RMI y resolución de nombres
– Creación o reutilización del registro RMI local: si no existe, se instancia; si existe, se usa.
– Publicación mediante rebind para actualizar el alias sin necesidad de detener el registro, simplificando despliegues y pruebas.
– Búsqueda del peer remoto en su propio registro con host, puerto y alias, retornando un stub que actúa como proxy cliente.

### Flujo de interacción
– Publicar primero el endpoint local y quedar listo para aceptar callbacks.
– Resolver el alias remoto y, si se encuentra, mantener su referencia para envíos de mensajes.
– Enviar textos en cualquier momento; el receptor ejecuta su método de recepción, formatea el mensaje y lo agrega al buzón.
– Operación simétrica: ambos extremos pueden publicar y conectarse recíprocamente, habilitando conversación bidireccional sin un servidor central.

### Manejo de errores y robustez
– Captura de excepciones de enlace y de invocación remota con mensajes comprensibles para distinguir entre alias inexistentes, registro inaccesible, cortes de red o rechazo de conexión.
– Comportamiento tolerante cuando la referencia remota no está establecida: el envío local notifica la ausencia de destino en lugar de lanzar fallos no controlados.
– Posibilidad de reconexión manual tras fallos; se deja abierta la extensión para reintentos automáticos con retroceso exponencial si se requiere mayor resiliencia.

### Concurrencia y seguridad de hilos
– RMI atiende invocaciones entrantes en hilos del runtime; el buzón usa una colección segura a lecturas concurrentes para evitar bloqueos y condiciones de carrera simples.
– La lógica crítica es inmutable o confinada al hilo de la invocación, reduciendo la necesidad de sincronización explícita.
– En escenarios con mayor volumen o múltiples destinos, se puede introducir un pool de ejecución para desacoplar la impresión/almacenamiento del hilo RMI.

### Política de seguridad y permisos
– Archivo de política de seguridad de Java que concede permisos de red necesarios para aceptar y establecer conexiones, así como permisos amplios en el entorno de práctica.
– Activación explícita del gestor de seguridad únicamente con fines demostrativos; en entornos modernos se recomienda limitar los permisos al mínimo y considerar alternativas a SecurityManager, dado su estado de obsolescencia.
– Consideración de firewalls locales y reglas de red: los puertos del registro y de los objetos exportados deben estar permitidos para conexiones entrantes en el host correspondiente.

### Puertos, direccionamiento y configuración
– Parametrización del puerto del registro local y del remoto, así como del alias y del host remoto, para facilitar pruebas en máquinas distintas o con múltiples instancias en una misma máquina.
– Uso por defecto de un puerto típico de laboratorio, con posibilidad de cambiarlo para evitar colisiones o adaptarse a restricciones del entorno.
– Recomendación de usar direcciones explícitas accesibles entre pares y considerar el impacto de NAT o redes corporativas que impidan conexiones entrantes.

### Consideraciones de diseño
– Separación de responsabilidades: la interfaz define el contrato, el peer implementa la lógica y el registro solo resuelve nombres, manteniendo bajo acoplamiento entre componentes.
– Simetría de roles que evita puntos únicos de falla, a diferencia de un servidor centralizado de chat; cada nodo puede operar y reintentar conexiones según disponibilidad del par.
– Mensajería de texto deliberadamente simple para centrarse en el mecanismo RMI; la extensión natural incluye metadatos de timestamp, identificación de sala o múltiples destinatarios.

### Extensiones posibles
– Soporte para varios pares con una lista de referencias y difusión de mensajes a todos ellos, gestionando altas y bajas dinámicas.
– Persistencia del buzón en disco para histórico de conversación y recuperación tras reinicio.
– Cifrado de transporte mediante RMI sobre SSL o encapsulación en túneles seguros, junto con autenticación de pares y control de acceso por alias.
– Detección de presencia con latidos periódicos y eliminación de referencias caídas para mantener la lista de destino limpia y evitar bloqueos en envíos.

### Estrategia de pruebas
– Creación de dos registros RMI en puertos efímeros y publicación de dos peers independientes para validar intercambio de mensajes en memoria.
– Conexiones cruzadas y verificación de que los callbacks arriban al buzón opuesto, considerando pequeñas esperas para la asincronía de hilos.
– Limpieza de recursos y detención de registros al finalizar cada caso para asegurar pruebas deterministas y no interferir con ejecuciones posteriores.

## Resultados de ejecución

### Terminal A:

Ponemos el siguiente codigo en la terminal A (Despues de estar en la ruta del proyecto)

java -cp target\classes edu.eci.arsw.rmichat.ChatPeer --localPort=23000 --alias=peerA

![alt text](image.png)

### Terminal B:

Ponemos el siguiente codigo en la terminal B (Despues de estar en la ruta del proyecto)

java -cp target\classes edu.eci.arsw.rmichat.ChatPeer --localPort=23001 --alias=peerB --remoteHost=127.0.0.1 --remotePort=23000 --remoteAlias=peerA

![alt text](image-1.png)