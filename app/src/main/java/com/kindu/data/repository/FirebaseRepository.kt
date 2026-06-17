package com.kindu.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.kindu.data.model.Actividad
import com.kindu.data.model.Usuario
import com.kindu.data.model.Valoracion
import kotlinx.coroutines.tasks.await

object FirebaseRepository {

    private val auth: FirebaseAuth = Firebase.auth
    private val db: FirebaseFirestore = Firebase.firestore

    fun usuarioActualUid(): String? = auth.currentUser?.uid

    fun cerrarSesion() = auth.signOut()

    // Inicia sesión con email y contraseña. Devuelve el UID del usuario si tiene éxito.
    suspend fun login(email: String, password: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            Result.success(result.user!!.uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Crea una cuenta en Firebase Auth y guarda el documento del usuario en Firestore con rol "voluntario".
    suspend fun registrarVoluntario(email: String, password: String, nombre: String): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user!!.uid
            val usuario = Usuario(uid = uid, email = email, nombre = nombre, rol = "voluntario")
            db.collection("usuarios").document(uid).set(usuario).await()
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtiene los datos de un usuario desde Firestore a partir de su UID.
    suspend fun obtenerUsuario(uid: String): Result<Usuario> {
        return try {
            val snap = db.collection("usuarios").document(uid).get().await()
            val usuario = snap.toObject(Usuario::class.java)
                ?: return Result.failure(Exception("Usuario no encontrado"))
            Result.success(usuario.copy(uid = uid))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Devuelve la lista de voluntarios apuntados a una actividad.
    // Hace una consulta a 'reservas' para sacar los UIDs y luego los une con 'usuarios'.
    suspend fun obtenerVoluntariosDeActividad(actividadId: String): Result<List<Usuario>> {
        return try {
            //Sacamos las reservas de esta actividad
            val reservasSnap = db.collection("reservas")
                .whereEqualTo("actividadId", actividadId)
                .get()
                .await()

            val uidsVoluntarios = reservasSnap.documents.mapNotNull {
                it.getString("voluntarioUid")
            }

            if (uidsVoluntarios.isEmpty()) {
                return Result.success(emptyList())
            }

            // Buscamos los datos de cada voluntario en usuarios
            // Firestore permite máximo 30 ítems en whereIn (suficiente por actividad)
            val usuariosSnap = db.collection("usuarios")
                .whereIn(com.google.firebase.firestore.FieldPath.documentId(), uidsVoluntarios)
                .get()
                .await()

            val voluntarios = usuariosSnap.documents.mapNotNull { doc ->
                doc.toObject(Usuario::class.java)?.copy(uid = doc.id)
            }

            Result.success(voluntarios)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Cuenta cuántas actividades pasadas tiene un voluntario en su historial.
    suspend fun contarActividadesRealizadasVoluntario(uidVoluntario: String): Result<Int> {
        return try {
            val reservasSnap = db.collection("reservas")
                .whereEqualTo("voluntarioUid", uidVoluntario)
                .get()
                .await()

            val ids = reservasSnap.documents.mapNotNull { it.getString("actividadId") }
            if (ids.isEmpty()) return Result.success(0)

            val actividadesSnap = db.collection("actividades")
                .whereIn(com.google.firebase.firestore.FieldPath.documentId(), ids)
                .get()
                .await()

            val ahora = Timestamp.now()
            val count = actividadesSnap.documents.count { doc ->
                val ts = doc.getTimestamp("fechaTimestamp")
                ts != null && ts.compareTo(ahora) < 0
            }

            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Cuenta cuántas actividades ha publicado un organizador (totales).
    suspend fun contarActividadesPublicadasOrganizador(uidOrganizador: String): Result<Int> {
        return try {
            val snap = db.collection("actividades")
                .whereEqualTo("creadorUid", uidOrganizador)
                .get()
                .await()
            Result.success(snap.size())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Cuenta el total de voluntarios que han participado en actividades de un organizador.
    // Suma los cupoActual de todas sus actividades.
    suspend fun contarVoluntariosAtendidosOrganizador(uidOrganizador: String): Result<Int> {
        return try {
            val snap = db.collection("actividades")
                .whereEqualTo("creadorUid", uidOrganizador)
                .get()
                .await()

            val total = snap.documents.sumOf {
                (it.getLong("cupoActual") ?: 0).toInt()
            }
            Result.success(total)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Devuelve las actividades pasadas a las que un voluntario estuvo apuntado.
    // Filtramos la fecha en el cliente porque Firestore no permite combinar
    // whereIn(documentId) con whereLessThan en la misma consulta.
    suspend fun obtenerHistorialVoluntario(uidVoluntario: String): Result<List<Actividad>> {
        return try {
            val reservasSnap = db.collection("reservas")
                .whereEqualTo("voluntarioUid", uidVoluntario)
                .get()
                .await()

            val ids = reservasSnap.documents.mapNotNull { it.getString("actividadId") }
            if (ids.isEmpty()) return Result.success(emptyList())

            val actividadesSnap = db.collection("actividades")
                .whereIn(com.google.firebase.firestore.FieldPath.documentId(), ids)
                .get()
                .await()

            val ahora = Timestamp.now()

            val lista = actividadesSnap.documents
                .mapNotNull { doc -> doc.toObject(Actividad::class.java)?.apply { id = doc.id } }
                .filter { actividad ->
                    val ts = actividad.fechaTimestamp
                    ts != null && ts.compareTo(ahora) < 0
                }
                .sortedByDescending { it.fechaTimestamp }

            Result.success(lista)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Guarda una nueva actividad en Firestore. Genera el ID automáticamente y lo almacena también dentro del documento.
    suspend fun crearActividad(actividad: Actividad): Result<String> {
        return try {
            val ref = db.collection("actividades").document()
            val actividadConId = actividad.copy(id = ref.id)
            ref.set(actividadConId).await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Apunta al voluntario a una actividad dentro de una transacción atómica.
    // La transacción garantiza que no se excede el cupo aunque varios usuarios intenten apuntarse a la vez.
    suspend fun apuntarseAActividad(actividadId: String, voluntarioUid: String): Result<Unit> {
        return try {
            val actRef = db.collection("actividades").document(actividadId)
            val reservaRef = db.collection("reservas").document("${actividadId}_$voluntarioUid")

            // runTransaction lee y escribe de forma atómica; si falla por concurrencia Firestore lo reintenta
            db.runTransaction { tx ->
                val snap = tx.get(actRef)
                val actual = snap.getLong("cupoActual")?.toInt() ?: 0
                val maximo = snap.getLong("cupoMaximo")?.toInt() ?: 0
                if (actual >= maximo) throw Exception("No quedan plazas")

                val yaApuntado = tx.get(reservaRef).exists()
                if (yaApuntado) throw Exception("Ya estás apuntado")

                tx.update(actRef, "cupoActual", actual + 1)
                tx.set(reservaRef, mapOf(
                    "actividadId" to actividadId,
                    "voluntarioUid" to voluntarioUid,
                    "fechaReserva" to Timestamp.now()
                ))
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Cancela la inscripción del voluntario: elimina su reserva y decrementa cupoActual en la actividad.
    // Usa transacción para evitar inconsistencias si se cancela varias veces en paralelo.
    suspend fun cancelarInscripcion(actividadId: String, voluntarioUid: String): Result<Unit> {
        return try {
            val actRef = db.collection("actividades").document(actividadId)
            val reservaRef = db.collection("reservas").document("${actividadId}_$voluntarioUid")

            db.runTransaction { tx ->
                val snap = tx.get(actRef)
                val actual = snap.getLong("cupoActual")?.toInt() ?: 0
                if (tx.get(reservaRef).exists()) {
                    tx.delete(reservaRef)
                    // maxOf(0, ...) evita que el cupo baje de 0 por algún estado inconsistente
                    tx.update(actRef, "cupoActual", maxOf(0, actual - 1))
                }
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Crea o actualiza la valoración de un voluntario sobre una actividad.
    // Como uso un ID compuesto, si ya existe se sobrescribe (UPSERT).
    suspend fun guardarValoracion(valoracion: Valoracion): Result<Unit> {
        return try {
            val docId = "${valoracion.actividadId}_${valoracion.voluntarioUid}"
            db.collection("valoraciones")
                .document(docId)
                .set(valoracion.copy(id = docId))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Devuelve la valoración que un voluntario haya hecho sobre una actividad concreta.
    suspend fun obtenerValoracionDeVoluntario(actividadId: String, voluntarioUid: String): Result<Valoracion?> {
        return try {
            val docId = "${actividadId}_$voluntarioUid"
            val snap = db.collection("valoraciones").document(docId).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val valoracion = snap.toObject(Valoracion::class.java)?.apply { id = snap.id }
                Result.success(valoracion)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Devuelve todas las valoraciones de una actividad, ordenadas de más reciente a más antigua.
    suspend fun obtenerValoracionesDeActividad(actividadId: String): Result<List<Valoracion>> {
        return try {
            val snap = db.collection("valoraciones")
                .whereEqualTo("actividadId", actividadId)
                .get()
                .await()

            val lista = snap.documents
                .mapNotNull { doc ->
                    doc.toObject(Valoracion::class.java)?.apply { id = doc.id }
                }
                .sortedByDescending { it.fecha }

            Result.success(lista)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Devuelve los IDs de actividades que el voluntario ha valorado.
    suspend fun obtenerActividadesValoradas(uidVoluntario: String): Result<Set<String>> {
        return try {
            val snap = db.collection("valoraciones")
                .whereEqualTo("voluntarioUid", uidVoluntario)
                .get()
                .await()

            val ids = snap.documents.mapNotNull { it.getString("actividadId") }.toSet()
            Result.success(ids)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Abre un listener en tiempo real con todas las actividades futuras ordenadas por fecha.
    // El caller debe guardar el ListenerRegistration y llamar a .remove() en onDestroyView.
    fun escucharActividadesActivas(
        onCambio: (List<Actividad>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("actividades")
            .whereGreaterThanOrEqualTo("fechaTimestamp", Timestamp.now())
            .orderBy("fechaTimestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                val lista = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Actividad::class.java)?.apply { id = doc.id }
                } ?: emptyList()
                onCambio(lista)
            }
    }

    // Como escucharActividadesActivas pero el filtro por creadorUid se aplica en el cliente
    // para evitar crear un índice compuesto adicional en Firestore.
    fun escucharActividadesActivasDeOrganizador(
        uidOrganizador: String,
        onCambio: (List<Actividad>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("actividades")
            .whereGreaterThanOrEqualTo("fechaTimestamp", Timestamp.now())
            .orderBy("fechaTimestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                val lista = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Actividad::class.java)?.apply { id = doc.id }
                }?.filter { it.creadorUid == uidOrganizador } ?: emptyList()
                onCambio(lista)
            }
    }


    // Listener en tiempo real con las actividades pasadas (fechaTimestamp < ahora) del organizador.
    // El filtro por creadorUid se aplica en el cliente igual que en escucharActividadesActivasDeOrganizador.
    fun escucharHistorialDeOrganizador(
        uidOrganizador: String,
        onCambio: (List<Actividad>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("actividades")
            .whereLessThan("fechaTimestamp", Timestamp.now())
            .orderBy("fechaTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                val lista = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Actividad::class.java)?.apply { id = doc.id }
                }?.filter { it.creadorUid == uidOrganizador } ?: emptyList()
                onCambio(lista)
            }
    }

    // Escucha en tiempo real los IDs de actividades en las que el voluntario tiene reserva.
    // InicioFragment lo usa para excluir esas actividades de la lista de disponibles al instante.
    fun escucharIdsReservadasDeVoluntario(
        uidVoluntario: String,
        onCambio: (Set<String>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("reservas")
            .whereEqualTo("voluntarioUid", uidVoluntario)
            .addSnapshotListener { snap, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                val ids = snap?.documents?.mapNotNull { it.getString("actividadId") }?.toSet() ?: emptySet()
                onCambio(ids)
            }
    }

    // Escucha las reservas del voluntario y cada vez que cambian carga las actividades futuras correspondientes.
    // La segunda consulta (actividades por IDs) no es en tiempo real, pero se relanza en cada cambio de reservas.
    fun escucharActivasDeVoluntario(
        uidVoluntario: String,
        onCambio: (List<Actividad>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("reservas")
            .whereEqualTo("voluntarioUid", uidVoluntario)
            .addSnapshotListener { snap, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                val ids = snap?.documents?.mapNotNull { it.getString("actividadId") } ?: emptyList()
                if (ids.isEmpty()) { onCambio(emptyList()); return@addSnapshotListener }

                db.collection("actividades")
                    .whereIn(com.google.firebase.firestore.FieldPath.documentId(), ids)
                    .get()
                    .addOnSuccessListener { result ->
                        val ahora = Timestamp.now()
                        // Filtramos solo las futuras (las pasadas van al historial)
                        val lista = result.documents
                            .mapNotNull { doc ->
                                doc.toObject(Actividad::class.java)?.apply { id = doc.id }
                            }
                            .filter { actividad ->
                                val ts = actividad.fechaTimestamp
                                ts != null && ts.compareTo(ahora) >= 0
                            }
                            .sortedBy { it.fechaTimestamp }
                        onCambio(lista)
                    }
                    .addOnFailureListener { onError(it) }
            }
    }
}
