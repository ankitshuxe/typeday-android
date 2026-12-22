package com.platen.journal.data.remote

import com.platen.journal.BuildConfig
import com.platen.journal.data.local.SheetEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Expected Supabase table schema (run in Supabase SQL Editor):
 *
 * create table if not exists public.daily_sheets (
 *   device_id text not null,
 *   date_epoch_day bigint not null,
 *   content text not null default '',
 *   theme_mode text not null default 'DAY',
 *   created_at bigint not null,
 *   updated_at bigint not null,
 *   primary key (device_id, date_epoch_day)
 * );
 */
@Serializable
data class RemoteSheetDto(
    @SerialName("device_id") val deviceId: String,
    @SerialName("date_epoch_day") val dateEpochDay: Long,
    @SerialName("content") val content: String,
    @SerialName("theme_mode") val themeMode: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long
)

class SupabaseSyncManager {

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank() &&
            !BuildConfig.SUPABASE_URL.contains("your-project-id")

    private val client: SupabaseClient? by lazy {
        if (!isConfigured) return@lazy null
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Postgrest)
        }
    }

    suspend fun upsertSheet(deviceId: String, sheet: SheetEntity): Result<Unit> {
        val supabase = client ?: return Result.failure(
            IllegalStateException("Supabase credentials not configured in local.properties")
        )
        return runCatching {
            val dto = RemoteSheetDto(
                deviceId = deviceId,
                dateEpochDay = sheet.dateEpochDay,
                content = sheet.content,
                themeMode = sheet.themeMode,
                createdAt = sheet.createdAt,
                updatedAt = sheet.updatedAt
            )
            supabase.from("daily_sheets").upsert(dto)
            Unit
        }
    }
}
