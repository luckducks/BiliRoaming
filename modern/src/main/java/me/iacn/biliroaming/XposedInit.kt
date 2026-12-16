package me.iacn.biliroaming

import android.app.Application
import android.os.Build
import android.content.res.Resources
import kotlinx.coroutines.*
import kotlinx.coroutines.future.future
import me.iacn.biliroaming.hook.*
import me.iacn.biliroaming.utils.*
import java.util.concurrent.CompletableFuture

class XposedInit {
    companion object {
        lateinit var modulePath: String
        lateinit var moduleRes: Resources
        var country = CompletableFuture.completedFuture("global")
        private val running = mutableListOf<BaseHook>()
        private fun startHook(factory: () -> BaseHook) {
            val hook = factory()
            try {
                hook.startHook()
                running.add(hook)
                if (me.iacn.biliroaming.BuildConfig.DEBUG) android.util.Log.i("BiliRoaming102", "init-returned " + hook.javaClass.simpleName)
            } catch (e: Throwable) {
                android.util.Log.e("BiliRoaming102", "init-error " + hook.javaClass.simpleName, e)
            }
        }
        @JvmStatic fun late() = running.forEach { runCatching { it.lateInitHook() }.onFailure { e -> Log.e(e) } }
        @JvmStatic fun start(app: Application, process: String, path: String, res: Resources, api: io.github.libxposed.api.XposedInterface) {
            moduleRes = res
            modulePath = path
            Host.app = app
            Host.api = api
            val loader = app.classLoader
            when {
                !process.contains(":") -> {
                    Log.d("BiliBili process launched ...")
                    Log.d("BiliRoaming version: ${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) from $modulePath${if (isBuiltIn) "(BuiltIn)" else ""}")
                    Log.d("Bilibili version: ${getPackageVersion(app.packageName)} (${if (is64) "64" else "32"}bit)")
                    country = MainScope().future(Dispatchers.IO) {
                        when (fetchJson(Constant.zoneUrl)?.optJSONObject("data")?.optInt("country_code", 0)?.or(0)) {
                            86 -> "cn"
                            852, 853 -> "hk"
                            886 -> "tw"
                            else -> "global"
                        }.also { Log.d("当前地区: $it") }
                    }

                    BiliBiliPackage(loader, app)
                    startHook { TlsDiagnostics(loader) }
                    startHook { KillDelayBootHook(loader) }
                    startHook { HintHook(loader) }
                    startHook { BangumiSeasonHook(loader) }
                    startHook { BangumiPlayUrlHook(loader) }
                    startHook { PegasusHook(loader) }
                    startHook { CustomThemeHook(loader) }
                    startHook { TeenagersModeHook(loader) }
                    startHook { JsonHook(loader) }
                    startHook { GsonHook(loader) }
                    startHook { KotlinxJsonHook(loader) }
                    startHook { ShareHook(loader) }
                    startHook { AutoLikeHook(loader) }
                    startHook { SettingHook(loader) }
                    startHook { SplashHook(loader) }
                    startHook { EnvHook(loader) }
                    startHook { DownloadThreadHook(loader) }
                    startHook { MusicNotificationHook(loader) }
                    startHook { DrawerHook(loader) }
                    startHook { CoverHook(loader) }
                    startHook { SubtitleHook(loader) }
                    startHook { CopyHook(loader) }
                    startHook { CopyCommentHook(loader) }
                    startHook { LiveRoomHook(loader) }
                    startHook { QualityHook(loader) }
                    startHook { DynamicHook(loader) }
                    startHook { ProtoBufHook(loader) }
                    startHook { PlayArcConfHook(loader) }
                    startHook { TryWatchVipQualityHook(loader) }
                    startHook { AllowMiniPlayHook(loader) }
                    startHook { StartActivityHook(loader) }
                    startHook { FullStoryHook(loader) }
                    startHook { DialogBlurBackgroundHook(loader) }
                    startHook { PlayerLongPressHook(loader) }
                    startHook { BlockUpdateHook(loader) }
                    startHook { VipSectionHook(loader) }
                    startHook { CommentImageHook(loader) }
                    startHook { WebViewHook(loader) }
                    startHook { P2pHook(loader) }
                    startHook { DanmakuHook(loader) }
                    startHook { BangumiPageAdHook(loader) }
                    startHook { VideoQualityHook(loader) }
                    // startHook(PublishToFollowingHook(loader))
                    startHook { UposReplaceHook(loader) }
                    startHook { SpeedHook(loader) }
                    startHook { MultiWindowHook(loader) }
                    startHook { LiveQualityHook(loader) }
                    startHook { StoryPlayerAdHook(loader) }
                    startHook { LongPressSpeed(loader) }
                    startHook { SkipVideoAd(loader) }
                }

                process.endsWith(":web") -> {
                    BiliBiliPackage(loader, app)
                    CustomThemeHook(loader).insertColorForWebProcess()
                    startHook { WebViewHook(loader) }
                    startHook { ShareHook(loader) }
                    startHook { DialogBlurBackgroundHook(loader) }
                    startHook { RewardAdHook(loader) }
                }

                process.endsWith(":download") -> {
                    BiliBiliPackage(loader, app)
                    startHook { BangumiPlayUrlHook(loader) }
                }
            }
        }
    }
}
