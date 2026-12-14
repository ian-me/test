package com.speac.vpn

import android.app.Application
import android.content.Context
import com.speac.vpn.common.GlobalState

class FlClashApplication : Application() {
    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        GlobalState.init(this)
    }
}
