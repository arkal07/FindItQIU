package com.qiu.findit.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.qiu.findit.model.Item
import kotlinx.coroutines.tasks.await

/** All online database (Firestore) operations: Create, Read, Update, Delete. */
object Repo {
    private val db get() = FirebaseFirestore.getInstance()
    private val items get() = db.collection("items")
    val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    // CREATE
    suspend fun addItem(item: Item): String = items.add(item.toMap()).await().id

    // READ (one)
    suspend fun getItem(id: String): Item? {
        val doc = items.document(id).get().await()
        return if (doc.exists()) Item.from(doc) else null
    }

    // READ (live list, newest first)
    fun listenItems(onChange: (List<Item>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        items.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, e ->
                if (e != null) { onError(e); return@addSnapshotListener }
                onChange(snap?.documents?.map { Item.from(it) } ?: emptyList())
            }

    // UPDATE
    suspend fun updateItem(id: String, item: Item) {
        items.document(id).set(item.toMap()).await()
    }

    suspend fun setResolved(id: String, resolved: Boolean) {
        items.document(id).update("resolved", resolved).await()
    }

    // DELETE
    suspend fun deleteItem(id: String) {
        items.document(id).delete().await()
    }

    // USERS
    suspend fun saveUser(uid: String, name: String, email: String, studentId: String) {
        db.collection("users").document(uid)
            .set(mapOf("name" to name, "email" to email, "studentId" to studentId)).await()
    }

    suspend fun getUser(uid: String): Map<String, Any>? =
        db.collection("users").document(uid).get().await().data
}
