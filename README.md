# Rincón Sur - Aplicación Android

Aplicación móvil desarrollada en **Kotlin y Jetpack Compose** para el registro y control de observaciones de transeúntes, administración de puntos de acceso y gestión de observadores en un entorno comercial.

## Tecnologías utilizadas

- Kotlin y Jetpack Compose (Material Design 3)
- Arquitectura MVVM
- Retrofit y Gson
- Kotlin Coroutines y StateFlow
- Navigation Compose
- JUnit, Mockito, MockK y Coroutines Test
- Android Studio y Gradle
- Git y GitHub

## Funcionalidades principales

La aplicación cuenta con dos roles: **Administrador** y **Observador**, con funcionalidades y permisos diferenciados.

- Inicio y cierre de sesión.
- Recuperación de contraseña y configuración de seguridad.
- Gestión de usuarios y perfiles.
- Administración de puntos de acceso.
- Registro, consulta y anulación de observaciones.
- Gestión de horarios laborales y asignación de accesos.
- Modificación temporal y finalización anticipada de jornadas.
- Historial de observaciones y modificaciones de turnos.
- Visualización de estadísticas mediante gráficos.
- Búsqueda y filtrado de registros.
- Validaciones de formularios y manejo de errores.
- Restricciones de acceso según el rol y horario laboral.

## Integración con microservicios

La aplicación consume APIs REST mediante Retrofit, utilizando un API Gateway para comunicarse con un backend desarrollado en Java y Spring Boot.

| Servicio | Puerto | Funcionalidad |
|---|---|---|
| Eureka Server | 8761 | Registro y descubrimiento de servicios |
| API Gateway | 8080 | Centralización y enrutamiento de solicitudes |
| Usuarios | 8082 | Autenticación, usuarios y horarios laborales |
| Observaciones | 8081 | Registro, consulta, filtrado y anulación de observaciones |
| Accesos | 8083 | Gestión de puntos de acceso |

La documentación de los endpoints mediante Swagger/OpenAPI se encuentra disponible en el repositorio del backend:

https://github.com/VicenteRen/Microservicios-RS

## Instalación y ejecución

### 1. Clonar el repositorio

```bash
git clone https://github.com/VicenteRen/RinconSurApp.git
```

### 2. Preparar el entorno

- Abrir el proyecto en Android Studio.
- Sincronizar las dependencias de Gradle.
- Iniciar MySQL, Eureka Server, los microservicios y el API Gateway.
- Conectar un emulador o dispositivo Android.

### 3. Configurar la conexión con el backend

La dirección del API Gateway se configura en el archivo:

`data/remote/RetrofitClient.kt`

Para una conexión local mediante `http://127.0.0.1:8080/`, ejecutar:

```bat
adb reverse tcp:8080 tcp:8080
```

También es posible utilizar el reenvío de puertos de Visual Studio Code para demostraciones académicas remotas, configurando la URL generada en Retrofit.

El equipo que ejecuta el backend debe mantener activos los servicios y el túnel durante la conexión remota. Se recomienda utilizar datos de prueba y evitar la exposición permanente de los servicios.

### 4. Ejecutar la aplicación

Seleccionar el emulador o dispositivo Android y ejecutar la aplicación desde Android Studio.

## Pruebas unitarias y cobertura

Se implementaron pruebas unitarias utilizando **JUnit, Mockito, MockK y Coroutines Test**, siguiendo el patrón **AAA (Arrange, Act, Assert)**.

Las pruebas permiten verificar la lógica de los ViewModel, las validaciones de datos, la gestión de estados y el manejo de errores.

Los resultados de cobertura obtenidos mediante Android Studio son los siguientes:

| Indicador | Cobertura de ViewModel |
|---|---:|
| Clases | 92 % |
| Métodos | 92 % |
| Líneas | 90 % |
| Ramas de decisión | 61 % |

Se supera el **80 % de cobertura de clases, métodos y líneas en el paquete ViewModel**.


Para ejecutar las pruebas unitarias en Windows:

```bat
gradlew.bat :app:testDebugUnitTest
```

Los resultados se consultan en:

`app/build/reports/tests/testDebugUnitTest/index.html`

La cobertura se obtiene mediante la opción **Run Tests with Coverage** de Android Studio.

## Distribución

Para la entrega se generan los siguientes archivos:

- **APK (.apk):** aplicación instalable en dispositivos Android.
- **AAB (.aab):** paquete firmado para distribución.
- **JKS (.jks):** almacén de claves utilizado para la firma de la aplicación.

Estos archivos se entregan en un ZIP independiente del código fuente. El archivo JKS y sus contraseñas deben mantenerse protegidos y no publicarse en GitHub.

## Control de versiones

El desarrollo se administra mediante Git y GitHub, utilizando commits, ramas de trabajo y Pull Requests para organizar el desarrollo colaborativo.

## 👥 Autores

- **Emilia Gallardo**
- **Vicente Ponce**
- **Vicente Céspedes**
