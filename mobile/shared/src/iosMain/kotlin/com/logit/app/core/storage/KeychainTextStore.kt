package com.logit.app.core.storage

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Text stored as a generic password in the iOS Keychain under [service] / [account], readable after
 * the first unlock and never synced or restored to another device (001 research R10).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainTextStore(private val service: String, private val account: String) : SecureTextStore {

    override fun read(): String? = memScoped {
        val retained = mutableListOf<CFTypeRef?>()
        val query = baseQuery(retained)
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)
        release(query, retained)
        if (status != errSecSuccess) return null
        val data = CFBridgingRelease(result.value) as? NSData ?: return null
        NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
    }

    override fun write(text: String) {
        delete()
        val data = NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val retained = mutableListOf<CFTypeRef?>()
        val query = baseQuery(retained)
        CFDictionaryAddValue(query, kSecValueData, CFBridgingRetain(data).also { retained += it })
        CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        SecItemAdd(query, null)
        release(query, retained)
    }

    override fun delete() {
        val retained = mutableListOf<CFTypeRef?>()
        val query = baseQuery(retained)
        SecItemDelete(query)
        release(query, retained)
    }

    private fun baseQuery(retained: MutableList<CFTypeRef?>): CFMutableDictionaryRef? {
        val query = CFDictionaryCreateMutable(null, 6, null, null)
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, CFBridgingRetain(NSString.create(string = service)).also { retained += it })
        CFDictionaryAddValue(query, kSecAttrAccount, CFBridgingRetain(NSString.create(string = account)).also { retained += it })
        return query
    }

    private fun release(query: CFMutableDictionaryRef?, retained: List<CFTypeRef?>) {
        retained.forEach { CFRelease(it) }
        CFRelease(query)
    }
}
