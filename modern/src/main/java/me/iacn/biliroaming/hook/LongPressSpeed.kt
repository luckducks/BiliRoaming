package me.iacn.biliroaming.hook

import android.util.Log
import me.iacn.biliroaming.BiliBiliPackage.Companion.instance
import me.iacn.biliroaming.utils.hookBeforeMethod
import me.iacn.biliroaming.utils.sPrefs

class LongPressSpeed(cl: ClassLoader) : BaseHook(cl) {
    override fun startHook() {
        val tag = "BiliRoaming102"
        val target = instance.tripleSpeedServiceClass ?: run {
            Log.w(tag, "LongPressSpeed: callback class missing")
            return
        }
        val field = target.getDeclaredField("\$speed")
        val hooks = target.declaredConstructors.mapNotNull { ctor ->
            val speeds = ctor.parameterTypes.indices.filter { ctor.parameterTypes[it] == Float::class.javaPrimitiveType }
            if (field.type != Float::class.javaPrimitiveType || speeds.size != 1) return@mapNotNull null
            val index = speeds.single()
            ctor.hookBeforeMethod { call ->
                val value = sPrefs.getInt("long_press_speed", 300)
                val original = call.args[index]
                if (value != 300 && value > 0) call.args[index] = value / 100f
                if (me.iacn.biliroaming.BuildConfig.DEBUG) Log.i(tag, "LongPressSpeed: callback original=$original configured=$value argument=" + call.args[index])
            }
        }
        if (me.iacn.biliroaming.BuildConfig.DEBUG) Log.i(tag, "LongPressSpeed: registered=" + hooks.size)
    }
}
