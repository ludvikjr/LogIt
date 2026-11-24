package com.logit.app

import android.app.Application
import com.logit.app.core.session.AndroidSessionStore

class LogItApplication : Application() {
    /** One container per process, shared by all activities. */
    val container: AppContainer by lazy { AppContainer(BuildConfig.API_BASE_URL, AndroidSessionStore(this)) }
}
