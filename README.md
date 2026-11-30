Matias Oviedo y Rayen Beltran
# Proyecto Carabineros

## Descripción del proyecto

Aplicación móvil desarrollada para facilitar la gestión académica y el acceso a información de estudiantes de Carabineros de Chile, centralizando anuncios, materias, evaluaciones, documentos y perfiles de usuario.

Proyecto académico desarrollado para la asignatura DSY1105.

## Funcionalidades

- Registro e inicio de sesión de usuarios.
- Persistencia de sesiones.
- Edición de perfiles y contraseñas.
- Gestión de fotografías de perfil.
- Carga y eliminación de documentos PDF y Word.
- Gestión de anuncios mediante operaciones CRUD.
- Visualización de materias.
- Calendario de evaluaciones académicas.
- Consulta de feriados nacionales mediante una API externa.
- Filtrado de eventos del calendario.

## Tecnologías utilizadas

| Tecnología | Uso |
|---|---|
| Kotlin | Lenguaje de desarrollo móvil |
| Jetpack Compose | Interfaz gráfica |
| MVVM | Arquitectura de la aplicación |
| SQLite | Persistencia local |
| Spring Boot | Microservicio de anuncios |
| H2 | Base de datos del microservicio |
| Retrofit | Consumo de servicios REST |
| Gson | Conversión de datos JSON |
| Coroutines | Operaciones asíncronas |
| JUnit | Pruebas unitarias |
| MockK | Simulación de dependencias |
| Robolectric | Pruebas de componentes Android |
| JaCoCo | Medición de cobertura |
| GitHub | Control de versiones |
| Trello | Gestión de tareas |

## Arquitectura

La aplicación utiliza el patrón MVVM, separando la interfaz gráfica, la lógica de presentación y el acceso a datos.

El sistema utiliza SQLite para gestionar usuarios y documentos, mientras que los anuncios se administran mediante un microservicio Spring Boot conectado a una base de datos H2.

## Requisitos de ejecución

- Android Studio.
- Java JDK compatible con el proyecto.
- Android SDK.
- Android 7.1 o superior.
- Conexión a Internet para consultar feriados.
- Dispositivo Android con depuración USB habilitada para la conexión local mediante ADB.

## Instalación y ejecución

### Clonar el repositorio

```bash
git clone https://github.com/Rayen-Beltran/Proyecto_carabinero.git
```

Abrir el proyecto en Android Studio y sincronizar las dependencias de Gradle.

### Iniciar el microservicio

Desde la raíz del proyecto, ejecutar en PowerShell:

```powershell
cd microservicios/anuncios-service
.\mvnw.cmd spring-boot:run
```

El microservicio utiliza el puerto 8082.

Para verificar su funcionamiento, ingresar a:

```text
http://localhost:8082/api/anuncios
```

### Conectar un dispositivo físico

Conectar el dispositivo mediante USB y ejecutar:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
```

Configurar la redirección del puerto:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8082 tcp:8082
```

Verificar la conexión:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse --list
```

Mantener el microservicio activo durante el uso de los anuncios.

## Endpoints del microservicio

| Método | Endpoint | Función |
|---|---|---|
| GET | /api/anuncios | Listar anuncios |
| POST | /api/anuncios | Crear anuncio |
| PUT | /api/anuncios/{id} | Actualizar anuncio |
| DELETE | /api/anuncios/{id} | Eliminar anuncio |

## API externa

Se utiliza Nager.Date para consultar los feriados nacionales de Chile.

Endpoint:

```text
https://date.nager.at/api/v3/PublicHolidays/2026/CL
```

Los feriados obtenidos se integran con las evaluaciones académicas de demostración dentro del calendario de la aplicación.

## Pruebas unitarias

Se implementaron pruebas para verificar las principales funcionalidades del sistema.

| Archivo | Pruebas | Exitosas |
|---|---:|---:|
| AnunciosViewModelTest | 12 | 12 |
| AppDbTest | 22 | 22 |
| CalendarioViewModelTest | 10 | 10 |
| MainViewModelTest | 27 | 27 |
| ExampleUnitTest | 1 | 1 |
| Total | 72 | 72 |

Resultados obtenidos:

- 72 pruebas ejecutadas.
- 0 pruebas fallidas.
- 0 pruebas omitidas.
- 100% de éxito en la ejecución.

Para ejecutar las pruebas:

```powershell
.\gradlew.bat testDebugUnitTest
```

Para generar el informe de cobertura:

```powershell
.\gradlew.bat createDebugUnitTestCoverageReport
```

El informe se encuentra en:

```text
app/build/reports/coverage/test/debug/index.html
```

La cobertura global del 80% no ha sido acreditada. Las pruebas se concentran principalmente en la lógica de negocio, los ViewModels y la persistencia de datos.

## APK firmado

Se generó una versión Release firmada digitalmente para permitir la instalación de la aplicación en dispositivos Android compatibles.

## Seguridad

- Contraseñas almacenadas mediante hash SHA-256 con salt individual.
- Persistencia de sesiones mediante SharedPreferences.
- Restricción de formatos de documentos permitidos.
- Firma digital del APK.

## Limitaciones actuales

- El microservicio requiere estar activo para gestionar anuncios.
- La conexión local con dispositivos físicos requiere configurar ADB Reverse.
- La consulta de feriados requiere conexión a Internet.
- Las evaluaciones académicas corresponden a datos de demostración.

## Repositorio

https://github.com/Rayen-Beltran/Proyecto_carabinero

## Estado del proyecto

Aplicación funcional desarrollada con fines académicos.