# KindU — App de Voluntariado

Aplicación Android nativa desarrollada como Trabajo de Fin de Grado del ciclo **DAM (Desarrollo de Aplicaciones Multiplataforma)**.

KindU conecta a **voluntarios** con **ONGs, residencias y asociaciones** que organizan actividades solidarias. Los voluntarios pueden explorar actividades disponibles, apuntarse con un solo toque, gestionar su agenda personal y valorar las experiencias una vez completadas. Los organizadores, por su parte, publican actividades, controlan el cupo de plazas y consultan quién se ha apuntado, todo en tiempo real.

---

## Capturas de pantalla

<p align="center">
  <img src="capturas/01_login.png" width="19%" alt="Login"/>
  <img src="capturas/02_inicio.png" width="19%" alt="Inicio"/>
  <img src="capturas/03_agenda_detalle.png" width="19%" alt="Agenda"/>
  <img src="capturas/04_historial_valoracion.png" width="19%" alt="Historial y Valoración"/>
  <img src="capturas/05_crear_actividad.png" width="19%" alt="Crear Actividad"/>
</p>

| Login | Inicio (Voluntario) | Agenda — Detalle | Historial y Valoración | Nueva Actividad (Organizador) |
|:-----:|:-------------------:|:----------------:|:----------------------:|:-----------------------------:|
| Inicio de sesión y registro | Lista de actividades disponibles | Detalle con cancelación de inscripción | Actividad pasada con valoración del voluntario | Formulario de publicación para organizadores |

---

## Tecnologías

- **Kotlin** + Android Studio
- **Firebase Authentication** — registro e inicio de sesión
- **Cloud Firestore** — base de datos en tiempo real
- **Arquitectura Repository Pattern** — separación total entre UI y datos

---

## Funcionalidades

### Rol Voluntario
- Exploración de actividades disponibles con datos de cupo en tiempo real
- Reserva de plaza con control de cupo mediante **transacciones atómicas**
- Agenda personal con actividades futuras inscritas
- Historial de actividades pasadas
- Sistema de valoraciones (1-5 estrellas + comentario opcional)

### Rol Organizador
- Publicación de nuevas actividades con todos sus detalles
- Consulta de voluntarios apuntados en tiempo real
- Historial de actividades organizadas

---

## Detalles técnicos destacados

- **Transacciones atómicas** en Firestore para evitar race conditions en reservas de plazas
- **Listeners en tiempo real** (`addSnapshotListener`) — las listas se actualizan sin necesidad de refrescar
- **IDs compuestos deterministas** (`actividadId_voluntarioUid`) para evitar duplicados en reservas y valoraciones
- **Denormalización controlada** — `nombreVoluntario` guardado en la valoración para evitar consultas adicionales
- **Singleton Repository** (`object` Kotlin) — los Fragments nunca acceden a Firebase directamente
- Filtrado en cliente para compensar las limitaciones de queries compuestas en Firestore

---

## Mejoras futuras

- Subida de foto de perfil (Firebase Storage)
- Notificaciones push con FCM (recordatorio el día anterior a la actividad)
- Filtros y búsqueda por fecha, lugar y ONG
- Edición de actividades para organizadores
- Sistema de reputación con promedio de valoraciones visible en el perfil
- Medias estrellas en valoraciones
- Autoregistro de organizadores con verificación administrativa
- Chat entre voluntario y organizador
- Modo oscuro nativo

---

## Nota

`google-services.json` no está incluido en el repositorio por seguridad.
