package com.onepercent.domain.logic

/** Last-write-wins merge used by offline sync. Ties keep the local copy (it may be unsynced). */
object SyncMerge {
    data class Versioned<T>(val value: T, val updatedAt: Long, val deleted: Boolean = false)

    enum class Action { KEEP_LOCAL, TAKE_REMOTE, PUSH_LOCAL }

    fun <T> decide(local: Versioned<T>?, remote: Versioned<T>?, localDirty: Boolean): Action = when {
        local == null -> Action.TAKE_REMOTE
        remote == null -> if (localDirty) Action.PUSH_LOCAL else Action.KEEP_LOCAL
        remote.updatedAt > local.updatedAt -> Action.TAKE_REMOTE
        localDirty -> Action.PUSH_LOCAL
        else -> Action.KEEP_LOCAL
    }
}
