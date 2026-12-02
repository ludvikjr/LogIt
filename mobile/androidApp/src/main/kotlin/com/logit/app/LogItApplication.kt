package com.logit.app

import android.app.Application
import com.logit.app.core.session.AndroidSessionStore
import com.logit.app.core.storage.AndroidSecureTextStore

class LogItApplication : Application() {
    /** One container per process, shared by all activities. */
    val container: AppContainer by lazy {
        AppContainer(
            BuildConfig.API_BASE_URL,
            AndroidSessionStore(this),
            AndroidSecureTextStore(this, "logit_workout", "logit_workout_key"),
            AndroidSecureTextStore(this, "logit_feedback_drafts", "logit_feedback_drafts_key"),
            com.logit.app.video.AndroidVideoReducer(this),
            com.logit.app.export.AndroidFileSharer(this),
        )
    }
}
