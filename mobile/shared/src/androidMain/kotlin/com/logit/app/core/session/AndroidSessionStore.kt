package com.logit.app.core.session

import android.content.Context
import com.logit.app.core.storage.AndroidSecureTextStore

/** The session in SharedPreferences, encrypted with a key of the Android Keystore (research R10). */
class AndroidSessionStore(context: Context) :
    SessionStore by TextSessionStore(AndroidSecureTextStore(context, "logit_session", "logit_session_key"))
