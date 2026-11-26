package com.logit.app.core.session

import com.logit.app.core.storage.KeychainTextStore

/** The session in the iOS Keychain (research R10). */
class KeychainSessionStore : SessionStore by TextSessionStore(KeychainTextStore("com.logit.app.session", "current"))
