# LABIOFAM - Sistema de Gestión de Bioproductos

Aplicación de escritorio (Java Swing) con servidor HTTP propio y PostgreSQL.
Cliente y servidor son procesos independientes que se comunican por HTTP/JSON.

## Inicio rápido

No hace falta instalar Java ni PostgreSQL. La primera ejecución descarga
automáticamente lo necesario dentro de la carpeta `.entorno/` del proyecto.

### Windows

1. Instale [Git](https://git-scm.com/download/win) si aún no lo tiene.
2. Clone el repositorio y entre en la carpeta:

   ```
   git clone <URL-del-repositorio> labiofam
   cd labiofam
   ```

3. Haga doble clic en **`Iniciar LABIOFAM.bat`**.

### Linux

1. Clone el repositorio y entre en la carpeta.
2. Ejecute:

   ```
   ./iniciar.sh
   ```

   Si el archivo no tiene permisos de ejecución:

   ```
   chmod +x iniciar.sh *.sh scripts/*.sh
   ./iniciar.sh
   ```

Al cerrar la ventana del cliente se detienen el servidor y la base de datos.

### Primera ejecución

- Descarga un JRE 21 (unos 50 MB) y PostgreSQL 18 (unos 15-25 MB). Solo ocurre
  la primera vez y requiere conexión a Internet.
- Crea la base de datos y carga los catálogos de ejemplo.
- Como no hay usuarios todavía, la aplicación pide crear la cuenta de
  administrador (CU-12).

### Usuarios de ejemplo

La base creada desde cero no trae usuarios. Cree el administrador en el primer
arranque y luego dé de alta los demás desde **Usuarios**.

## Requisitos

- Windows 10/11 o Linux x86_64 / arm64.
- Conexión a Internet solo la primera vez (para descargar Java y PostgreSQL).
- No requiere permisos de administrador.

Si el equipo ya tiene Java 21 y PostgreSQL 18 instalados, se usan esos y no se
descarga nada.

## Comandos útiles

| Windows | Linux | Acción |
|---|---|---|
| `Iniciar LABIOFAM.bat` | `./iniciar.sh` | Inicia todo y abre el cliente |
| `Detener LABIOFAM.bat` | `./detener.sh` | Detiene servidor y base de datos |
| `iniciar-servidor.bat` | `./iniciar-servidor.sh` | Solo servidor (primer plano) |
| `iniciar-cliente.bat` | `./iniciar-cliente.sh` | Solo cliente |
| `iniciar-db.bat` | `./iniciar-db.sh` | Prepara e inicia PostgreSQL |
| `compilar.bat` | `./compilar.sh` | Recompila el proyecto |

## Estructura

```
shared/     Modelos y utilidades comunes
server/     Servidor HTTP, servicios, DAO y acceso a PostgreSQL
client/     Cliente Swing (vistas, controladores, servicios HTTP)
database/   Esquema SQL y datos de ejemplo
lib/        Dependencias (PostgreSQL JDBC, Jackson)
scripts/    Scripts internos de arranque y compilación
```

Solo el servidor se conecta a PostgreSQL. El cliente nunca usa JDBC.

## Puerto y datos

- PostgreSQL: `127.0.0.1:5433` (datos en `database/data/`).
- Servidor HTTP: `http://127.0.0.1:8080`.
- Registros: carpeta `logs/`.

Se puede cambiar el puerto antes de iniciar:

```
set PG_PORT=5434
set HTTP_PORT=8081
Iniciar LABIOFAM.bat
```

En Linux:

```
PG_PORT=5434 HTTP_PORT=8081 ./iniciar.sh
```

## Recompilar

`compilar.bat` / `./compilar.sh` necesitan un JDK 21 (con `javac`). Si no hay
ninguno, se descarga automáticamente. El resultado se guarda en
`build/classes/` y en `lib/labiofam.jar` (copia lista para ejecutar sin
recompilar).

## Paquete portable sin Internet (se entrega aparte)

Junto a esta carpeta se entrega `LABIOFAM-Portable.zip` (unos 109 MB) con Java,
PostgreSQL, el runtime de Visual C++ y la base ya incluidos. Ese ZIP se puede
copiar a un equipo sin conexión; no forma parte del repositorio por su tamaño.

Funciona en **Windows 10/11 de 64 bits** sin Java, sin PostgreSQL, sin Visual
C++, sin permisos de administrador y sin Internet. Condiciones:

- Descomprimir en una carpeta local y con ruta corta, por ejemplo `C:\LABIOFAM`.
  Evitar OneDrive, rutas de red y abrir el ZIP sin extraerlo.
- Los puertos 5433 (PostgreSQL) y 8080 (servidor) deben estar libres.
- No ejecutar dos copias del paquete a la vez.
- Si Windows pregunta por el firewall, permitir el acceso (solo hace falta
  para usarlo desde otra computadora).

