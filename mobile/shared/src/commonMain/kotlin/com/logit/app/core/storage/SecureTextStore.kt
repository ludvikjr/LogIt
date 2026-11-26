package com.logit.app.core.storage

/**
 * One encrypted text value on the device (001 research R10): the Android Keystore or the iOS
 * Keychain. Used for the session and for the workout in progress, which holds health data
 * (006 research R4).
 */
interface SecureTextStore {
    fun read(): String?
    fun write(text: String)
    fun delete()
}

/** Store kept in memory, for tests. */
class InMemoryTextStore(var text: String? = null) : SecureTextStore {
    override fun read() = text
    override fun write(text: String) { this.text = text }
    override fun delete() { text = null }
}
