package com.grokchou.aaosweatherapp
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import com.grokchou.aaosweatherapp.CarWeatherSession
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class CarWeatherService : CarAppService() {
    // 开发阶段允许所有主机连接
    override fun createHostValidator(): HostValidator {
        return if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(R.array.hosts_allowlist)
                .build()
        }
    }
    // 关联会话类
    override fun onCreateSession(): Session {
        return CarWeatherSession()
    }
}