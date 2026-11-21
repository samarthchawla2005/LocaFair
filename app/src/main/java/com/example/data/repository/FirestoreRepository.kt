package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CommunityReport
import com.example.data.model.PriceContribution
import com.example.data.model.ReportReason
import com.example.data.model.SavedLocation
import com.example.data.model.SavedProduct
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val rawName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "LocaFair Traveller"
                val rawEmail = firebaseUser.email?.takeIf { it.isNotBlank() } ?: "$uid@locafair.user"
                val generatedHandle = rawName
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .trim('_')
                    .ifBlank { "traveller" }
                    .take(20) + "_" + uid.take(4)

                val profile = UserProfile(
                    userId = uid,
                    fullName = rawName.take(80),
                    email = rawEmail.take(160),
                    username = generatedHandle.take(40),
                    photoUrl = firebaseUser.photoUrl?.toString()?.take(500),
                    country = "India",
                    state = "Delhi",
                    city = "New Delhi",
                    preferredLanguage = "English",
                    preferredCurrency = "INR",
                    travelInterests = listOf("Local Markets", "Fair Transit"),
                    showPublicUsername = true,
                    showProfilePhoto = false,
                    notificationsEnabled = true
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(profile: UserProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            require(profile.fullName.trim().length in 1..80) { "Full name must be 1–80 characters." }
            require(profile.username.trim().length in 2..40) { "Username must be 2–40 characters." }
            require(profile.country.trim().isNotEmpty()) { "Country is required." }
            require(profile.city.trim().isNotEmpty()) { "City is required." }
            require(profile.preferredCurrency.trim().length == 3) { "Currency must be a 3-letter code." }

            db.collection("users").document(uid)
                .update(profile.toUpdateMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRICE CONTRIBUTIONS ---

    fun observePublicContributions(): Flow<List<PriceContribution>> = flow {
        val uid = requireUserId()
        val path = "price_contributions"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PriceContribution::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyContributions(userId: String): Flow<List<PriceContribution>> = flow {
        val path = "price_contributions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PriceContribution::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitContribution(contribution: PriceContribution): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("price_contributions").document()
        val path = docRef.path
        return try {
            require(contribution.itemName.trim().length in 2..120) { "Item name must be 2–120 characters." }
            require(contribution.category.trim().length in 2..60) { "Category must be 2–60 characters." }
            require(contribution.price > 0.0 && contribution.price <= 10_000_000.0) { "Enter a valid positive price." }
            require(contribution.quantity > 0.0 && contribution.quantity <= 100_000.0) { "Enter a valid positive quantity." }
            require(contribution.currency.trim().length == 3) { "Currency must be a 3-letter ISO code." }
            require(contribution.city.trim().isNotEmpty()) { "City is required." }

            val payload = contribution.copy(userId = uid).toCreateMap()
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyContribution(contribution: PriceContribution): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        require(contribution.id.isNotBlank()) { "Contribution ID is missing." }
        val docRef = db.collection("price_contributions").document(contribution.id)
        return try {
            require(contribution.userId == uid) { "Cannot edit another user's contribution." }
            require(contribution.itemName.trim().length in 2..120) { "Item name must be 2–120 characters." }
            require(contribution.price > 0.0) { "Price must be greater than zero." }
            docRef.update(contribution.toOwnerUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMyContribution(contributionId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("price_contributions").document(contributionId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun voteOnContribution(
        contribution: PriceContribution,
        confirm: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (contribution.sampleDemo || contribution.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Sample demo records cannot be voted on."))
        }
        val contribRef = db.collection("price_contributions").document(contribution.id)
        val voteRef = contribRef.collection("votes").document(uid)
        return try {
            val existingVote = voteRef.get().await()
            if (existingVote.exists()) {
                return Result.failure(IllegalStateException("You have already recorded feedback on this report."))
            }
            val batch = db.batch()
            batch.set(
                voteRef,
                mapOf(
                    "userId" to uid,
                    "voteType" to if (confirm) "CONFIRM" else "DISPUTE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val newConfirm = if (confirm) contribution.confirmationsCount + 1 else contribution.confirmationsCount
            val newDispute = if (!confirm) contribution.disputesCount + 1 else contribution.disputesCount
            batch.update(
                contribRef,
                mapOf(
                    "confirmationsCount" to newConfirm,
                    "disputesCount" to newDispute,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, contribRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitCommunityReport(
        targetContributionId: String,
        reason: ReportReason,
        details: String,
        suggestedPrice: Double?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("community_reports").document()
        return try {
            require(details.trim().length in 3..500) { "Details must be 3–500 characters." }
            val report = CommunityReport(
                userId = uid,
                targetContributionId = targetContributionId,
                reason = reason.name,
                details = details.trim(),
                suggestedPrice = suggestedPrice,
                status = "PENDING"
            )
            docRef.set(report.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- SAVED PRODUCTS & WATCHLIST ---

    fun observeSavedProducts(userId: String): Flow<List<SavedProduct>> = flow {
        val path = "users/$userId/saved_products"
        emitAll(
            db.collection("users").document(userId).collection("saved_products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedProduct::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProductToWatchlist(savedProduct: SavedProduct): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("saved_products").document()
        return try {
            docRef.set(savedProduct.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleWatchProduct(savedId: String, enabled: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("saved_products").document(savedId)
        return try {
            docRef.update(
                mapOf(
                    "watchEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedProduct(savedId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("saved_products").document(savedId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- SAVED LOCATIONS ---

    fun observeSavedLocations(userId: String): Flow<List<SavedLocation>> = flow {
        val path = "users/$userId/saved_locations"
        emitAll(
            db.collection("users").document(userId).collection("saved_locations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedLocation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLocation(location: SavedLocation): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("saved_locations").document()
        return try {
            docRef.set(location.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedLocation(locationId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("saved_locations").document(locationId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val savedProducts = db.collection("users").document(userId).collection("saved_products").get().await()
            val savedLocations = db.collection("users").document(userId).collection("saved_locations").get().await()
            val batch = db.batch()
            savedProducts.documents.forEach { batch.delete(it.reference) }
            savedLocations.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("users").document(userId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
