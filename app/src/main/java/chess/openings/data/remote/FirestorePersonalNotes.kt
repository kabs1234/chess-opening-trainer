package chess.openings.data.remote

import chess.openings.data.personal.NoteSyncException
import chess.openings.data.personal.RemoteNote
import chess.openings.data.personal.RemotePersonalNotes
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val REQUEST_TIMEOUT_MILLIS = 15_000L
private const val TEXT_FIELD = "text"
private const val UPDATED_AT_FIELD = "updatedAtMillis"

class FirestorePersonalNotes(private val firestore: FirebaseFirestore) : RemotePersonalNotes {
    override suspend fun fetchAll(userId: String): List<RemoteNote> = request {
        notesOf(userId).get(Source.SERVER).await().documents.mapNotNull { it.toRemoteNote() }
    }

    override suspend fun save(userId: String, note: RemoteNote) {
        val fields = mapOf(TEXT_FIELD to note.text, UPDATED_AT_FIELD to note.updatedAtMillis)
        request { notesOf(userId).document(note.positionId).set(fields).await() }
    }

    override suspend fun delete(userId: String, positionId: String) {
        request { notesOf(userId).document(positionId).delete().await() }
    }

    private fun notesOf(userId: String): CollectionReference =
        firestore.collection("users").document(userId).collection("notes")

    private suspend fun <T> request(block: suspend () -> T): T =
        try {
            val answer = withTimeoutOrNull(REQUEST_TIMEOUT_MILLIS) { Answer(block()) }
                ?: throw NoteSyncException("Firestore did not answer in time")
            answer.value
        } catch (exception: FirebaseFirestoreException) {
            throw NoteSyncException("Firestore refused the request: ${exception.code}", exception)
        }

    private class Answer<T>(val value: T)
}

private fun DocumentSnapshot.toRemoteNote(): RemoteNote? {
    val text = getString(TEXT_FIELD) ?: return null
    val updatedAtMillis = getLong(UPDATED_AT_FIELD) ?: return null
    return RemoteNote(id, text, updatedAtMillis)
}
