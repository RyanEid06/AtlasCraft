package com.ryaneid.atlascraft.nativev2.data

/** Held in the app process containing the backup worker and Preferences. */
internal class BackupGrantLeases {
    private val inFlight = mutableMapOf<String, Int>()

    @Synchronized
    fun acquire(tree: String): AutoCloseable {
        inFlight[tree] = (inFlight[tree] ?: 0) + 1
        var closed = false
        return AutoCloseable {
            synchronized(this) {
                if (!closed) {
                    closed = true
                    val users = inFlight.getValue(tree) - 1
                    if (users == 0) inFlight.remove(tree) else inFlight[tree] = users
                }
            }
        }
    }

    @Synchronized
    fun isInUse(tree: String): Boolean = tree in inFlight

    /** Called under the same lock as the selected-folder transaction. */
    @Synchronized
    fun drain(retired: Set<String>, current: String?, revoke: (String) -> Boolean): Set<String> =
        retired.filterTo(linkedSetOf()) { tree ->
            tree != current && (isInUse(tree) || !revoke(tree))
        }
}
