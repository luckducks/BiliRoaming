package me.iacn.biliroaming.hook

class TlsDiagnostics(loader: ClassLoader) : BaseHook(loader) {
    override fun startHook() {
        val provider = javax.net.ssl.SSLContext.getDefault().provider.name
        android.util.Log.i("BiliRoaming102", "TLS provider=$provider")
    }
}
