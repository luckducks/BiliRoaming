package me.iacn.biliroaming.hook

import android.app.AlertDialog
import android.content.ClipboardManager
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import me.iacn.biliroaming.utils.Log
import me.iacn.biliroaming.utils.findClassOrNull
import me.iacn.biliroaming.utils.getResId
import me.iacn.biliroaming.utils.hookAfterMethod
import me.iacn.biliroaming.utils.sPrefs
import java.lang.reflect.Method
import java.lang.reflect.Modifier

class CopyCommentHook(classLoader: ClassLoader) : BaseHook(classLoader) {
    override fun startHook() {
        if (!sPrefs.getBoolean("copy_comment", false)) return
        val click = findMenuClick()
        if (click == null) {
            Log.w("CopyComment: no compatible comment menu found")
            return
        }
        click.hookAfterMethod { param ->
            if (param.hasThrowable() || !param.args[1].toString().contains("COPY")) return@hookAfterMethod
            val view = param.args[2] as? View ?: return@hookAfterMethod
            val context = view.context
            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return@hookAfterMethod
            val clip = clipboard.primaryClip ?: return@hookAfterMethod
            if (clip.itemCount == 0) return@hookAfterMethod
            val text = clip.getItemAt(0).text ?: return@hookAfterMethod
            AlertDialog.Builder(context, getResId("AppTheme.Dialog.Alert", "style"))
                .setTitle("自由复制内容")
                .setMessage(text)
                .setPositiveButton("完成", null)
                .setNegativeButton("复制全部") { _, _ -> clipboard.setPrimaryClip(clip) }
                .show()
                .findViewById<TextView>(android.R.id.message)?.setTextIsSelectable(true)
        }
    }

    private fun findMenuClick(): Method? {
        val menuPackage = "com.bilibili.app.comment3.ui.widget.menu"
        val legacy = "$menuPackage.CommentMoreMenuItemHolder".findClassOrNull(mClassLoader)
        legacy?.menuClick()?.let { return it }

        // 8.76 obfuscates the holder. Follow the dialog's adapters to their typed
        // onCreateViewHolder(ViewGroup, int) return type, ignoring bridge methods.
        val dialog = "$menuPackage.CommentMoreMenuDialog".findClassOrNull(mClassLoader) ?: return null
        val adapter = "androidx.recyclerview.widget.RecyclerView\$Adapter".findClassOrNull(mClassLoader)
            ?: return null
        val factoryArgs = arrayOf(ViewGroup::class.java, Integer.TYPE)
        return dialog.declaredFields.asSequence()
            .map { it.type }.distinct()
            .filter { adapter.isAssignableFrom(it) }
            .flatMap { it.declaredMethods.asSequence() }
            .filter { !it.isBridge && it.parameterTypes.contentEquals(factoryArgs) }
            .map { it.returnType }.distinct()
            .firstNotNullOfOrNull { it.menuClick() }
    }

    private fun Class<*>.menuClick(): Method? {
        val candidates = declaredMethods.filter { method ->
            val args = method.parameterTypes
            args.size == 3 && args[0].name == "kotlin.jvm.functions.Function1" &&
                args[1].name == "com.bilibili.app.comment3.data.model.CommentItem\$MenuItem" &&
                args[2] == View::class.java
        }
        // Keep the legacy entry point. Never hook both a synthetic wrapper and its target.
        return candidates.firstOrNull { it.name == "y3" }
            ?: candidates.singleOrNull { !it.isSynthetic && Modifier.isStatic(it.modifiers) }
            ?: candidates.singleOrNull()
    }
}
