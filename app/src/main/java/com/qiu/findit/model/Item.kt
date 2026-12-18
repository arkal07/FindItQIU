package com.qiu.findit.model

import com.google.firebase.firestore.DocumentSnapshot

/** One lost or found item, stored as a document in the Firestore "items" collection. */
data class Item(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val type: String = TYPE_LOST,          // "LOST" or "FOUND"
    val photo: String = "",                // small JPEG as Base64 text
    val lat: Double? = null,
    val lng: Double? = null,
    val place: String = "",                // e.g. "Library, 2nd floor"
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val resolved: Boolean = false,
    val createdAt: Long = 0L
) {
    val hasLocation: Boolean get() = lat != null && lng != null

    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "titleLower" to title.lowercase(),
        "description" to description,
        "category" to category,
        "type" to type,
        "photo" to photo,
        "lat" to lat,
        "lng" to lng,
        "place" to place,
        "ownerId" to ownerId,
        "ownerName" to ownerName,
        "ownerEmail" to ownerEmail,
        "resolved" to resolved,
        "createdAt" to createdAt
    )

    companion object {
        const val TYPE_LOST = "LOST"
        const val TYPE_FOUND = "FOUND"
        val CATEGORIES = listOf("Phone", "Wallet", "Keys", "ID card", "Bag", "Laptop", "Book", "Other")

        fun from(doc: DocumentSnapshot): Item = Item(
            id = doc.id,
            title = doc.getString("title") ?: "",
            description = doc.getString("description") ?: "",
            category = doc.getString("category") ?: "",
            type = doc.getString("type") ?: TYPE_LOST,
            photo = doc.getString("photo") ?: "",
            lat = doc.getDouble("lat"),
            lng = doc.getDouble("lng"),
            place = doc.getString("place") ?: "",
            ownerId = doc.getString("ownerId") ?: "",
            ownerName = doc.getString("ownerName") ?: "",
            ownerEmail = doc.getString("ownerEmail") ?: "",
            resolved = doc.getBoolean("resolved") ?: false,
            createdAt = doc.getLong("createdAt") ?: 0L
        )
    }
}
