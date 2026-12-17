package dev.aurapill.app.data

/**
 * Strictly in-memory store holding ONLY package names, hashed notification keys and timestamps.
 * Never persists to disk. Never reads, stores, or logs notification titles or text.
 */
object NotificationStateStore {

    data class GroupedAlertState(
        val latestPackageName: String,
        val latestPackageCount: Int,
        val totalMessagesCount: Int,
        val activeAppsCount: Int
    )

    private val lock = Any()
    private val activeIdsByPackage: LinkedHashMap<String, MutableMap<Int, Long>> = LinkedHashMap()

    /** True if this is a repost/update that should not alert again. */
    fun isRepeat(packageName: String, keyHash: Int, whenMs: Long, onlyAlertOnce: Boolean): Boolean {
        synchronized(lock) {
            val previous = activeIdsByPackage[packageName]?.get(keyHash) ?: return false
            return onlyAlertOnce || previous == whenMs
        }
    }

    fun recordNotification(packageName: String, keyHash: Int, whenMs: Long): GroupedAlertState {
        synchronized(lock) {
            val keys = activeIdsByPackage.remove(packageName) ?: mutableMapOf()
            keys[keyHash] = whenMs
            activeIdsByPackage[packageName] = keys
            return buildStateLocked(packageName)
        }
    }

    /** True only when a tracked notification was removed and nothing is left. */
    fun removeNotification(packageName: String, keyHash: Int): Boolean {
        synchronized(lock) {
            val keys = activeIdsByPackage[packageName] ?: return false
            if (keys.remove(keyHash) == null) return false
            if (keys.isEmpty()) {
                activeIdsByPackage.remove(packageName)
            }
            return activeIdsByPackage.isEmpty()
        }
    }

    fun clearAll() {
        synchronized(lock) {
            activeIdsByPackage.clear()
        }
    }

    fun clearPackage(packageName: String) {
        synchronized(lock) {
            activeIdsByPackage.remove(packageName)
        }
    }

    private fun buildStateLocked(latestPkg: String): GroupedAlertState {
        val latestCount = activeIdsByPackage[latestPkg]?.size ?: 1
        var total = 0
        for (set in activeIdsByPackage.values) {
            total += set.size
        }
        return GroupedAlertState(
            latestPackageName = latestPkg,
            latestPackageCount = latestCount,
            totalMessagesCount = total,
            activeAppsCount = activeIdsByPackage.size
        )
    }
}
