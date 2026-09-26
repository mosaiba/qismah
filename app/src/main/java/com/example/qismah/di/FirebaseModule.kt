package com.example.qismah.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * توفير Firebase Auth + Firestore كـ Singletons.
 *
 * Offline-first: نفعّل الـ persistent cache صراحةً (100MB) —
 * القراءة تُخدم من الكاش، والكتابات تُحفظ في طابور المزامنة
 * وتُرفع تلقائياً عند عودة الإنترنت. يجب ضبط الإعدادات قبل أي استخدام،
 * لذلك تُضبط هنا مرة واحدة عند أول حقن.
 */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Singleton
    @Provides
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Singleton
    @Provides
    fun provideFirestore(): FirebaseFirestore {
        val db = FirebaseFirestore.getInstance()
        runCatching {
            db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(100L * 1024L * 1024L) // 100MB
                        .build()
                )
                .build()
        }
        return db
    }
}
