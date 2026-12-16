package me.iacn.biliroaming.utils

import android.app.Application
import dalvik.system.BaseDexClassLoader
import java.lang.reflect.*
import java.util.Enumeration
import io.github.libxposed.api.XposedInterface

object Host {
    lateinit var app: Application
    lateinit var api: XposedInterface
}
typealias Unhook = XposedInterface.HookHandle
typealias Hooker = (MethodHookParam) -> Unit
typealias Replacer = (MethodHookParam) -> Any?
fun MethodHookParam.invokeOriginalMethod(): Any? {
    val m = method as Method
    return Host.api.getInvoker(m).setType(XposedInterface.Invoker.Type.ORIGIN)
        .invoke(if (m.isStatic) null else thisObject, *args)
}
private fun bind(m: Executable, before: Hooker?, after: Hooker?): Unhook? = try {
    Host.api.hook(m).intercept { chain ->
        val call = MethodHookParam(m, chain.thisObject, chain.args.toTypedArray())
        before?.invoke(call)
        if (!call.finished) try { call.result = chain.proceed(call.args) } catch (e: Throwable) { call.throwable=e }
        after?.invoke(call)
        call.throwable?.let { throw it }
        call.result
    }
} catch (e: Exception) { Log.e(e); null }
private fun Class<*>.types(args: Array<out Any?>) = args.map { if (it is Class<*>) it else findClass(it as String, classLoader) }.toTypedArray()
private fun Class<*>.resolve(name:String?, args:Array<out Any?>) = runCatchingOrNull { getDeclaredMethod(name ?: return@runCatchingOrNull null,*types(args)) }
fun Member.hookBeforeMethod(hooker: Hooker) = bind(this as Executable, hooker, null)
fun Class<*>.hookBeforeMethod(method: String?, vararg args: Any?, hooker: Hooker) = resolve(method, args)?.hookBeforeMethod(hooker)
fun String.hookBeforeMethod(classLoader: ClassLoader, method: String?, vararg args: Any?, hooker: Hooker) = from(classLoader)?.hookBeforeMethod(method, *args, hooker=hooker)
fun Class<*>.hookBeforeAllMethods(methodName: String?, hooker: Hooker) = declaredMethods.filter { it.name == methodName }.mapNotNull { it.hookBeforeMethod(hooker) }.toSet()
fun Class<*>.hookBeforeConstructor(vararg args: Any?, hooker: Hooker) = runCatchingOrNull { getDeclaredConstructor(*types(args)).hookBeforeMethod(hooker) }
fun Class<*>.hookBeforeAllConstructors(hooker: Hooker) = declaredConstructors.mapNotNull { it.hookBeforeMethod(hooker) }.toSet()
fun Member.hookAfterMethod(hooker: Hooker) = bind(this as Executable, null, hooker)
fun Class<*>.hookAfterMethod(method: String?, vararg args: Any?, hooker: Hooker): Unhook? {
    if (!me.iacn.biliroaming.BuildConfig.DEBUG) return resolve(method, args)?.hookAfterMethod(hooker)
    val target = resolve(method, args)
    if (args.lastOrNull() != "com.alibaba.fastjson.parser.Feature[]") return target?.hookAfterMethod(hooker)
    val handle = target?.hookAfterMethod { call ->
        val result = call.result
        try {
            hooker(call)
        } finally {
            if (result != null && (result.javaClass.simpleName == "TabResponse" || result.javaClass.simpleName == "AccountMine")) {
                android.util.Log.i("BiliRoaming102", "JsonHook: parsed " + result.javaClass.name)
            }
        }
    }
    android.util.Log.i("BiliRoaming102", "JsonHook: $name#$method registered=" + (handle != null))
    return handle
}
fun String.hookAfterMethod(classLoader: ClassLoader, method: String?, vararg args: Any?, hooker: Hooker) = from(classLoader)?.hookAfterMethod(method, *args, hooker=hooker)
fun Class<*>.hookAfterAllMethods(methodName: String?, hooker: Hooker) = declaredMethods.filter { it.name == methodName }.mapNotNull { it.hookAfterMethod(hooker) }.toSet()
fun Class<*>.hookAfterConstructor(vararg args: Any?, hooker: Hooker) = runCatchingOrNull { getDeclaredConstructor(*types(args)).hookAfterMethod(hooker) }
fun Class<*>.hookAfterAllConstructors(hooker: Hooker) = declaredConstructors.mapNotNull { it.hookAfterMethod(hooker) }.toSet()
fun Member.replaceMethod(replacer: Replacer) = hookBeforeMethod { it.result=replacer(it) }
fun Class<*>.replaceMethod(method:String?,vararg args:Any?,replacer:Replacer) = resolve(method,args)?.replaceMethod(replacer)
fun String.replaceMethod(classLoader:ClassLoader,method:String?,vararg args:Any?,replacer:Replacer) = from(classLoader)?.replaceMethod(method,*args,replacer=replacer)
fun Class<*>.replaceAllMethods(methodName:String?,replacer:Replacer) = declaredMethods.filter { it.name==methodName }.mapNotNull { it.replaceMethod(replacer) }.toSet()
@JvmName("bridgefindClass0")
private fun findClass(name: String, cl: ClassLoader?): Class<*> {
    if (name.endsWith("[]")) {
        val component = findClass(name.dropLast(2), cl)
        return java.lang.reflect.Array.newInstance(component, 0).javaClass
    }
    return when (name) {
        "boolean" -> java.lang.Boolean.TYPE
        "byte" -> java.lang.Byte.TYPE
        "char" -> java.lang.Character.TYPE
        "short" -> java.lang.Short.TYPE
        "int" -> java.lang.Integer.TYPE
        "long" -> java.lang.Long.TYPE
        "float" -> java.lang.Float.TYPE
        "double" -> java.lang.Double.TYPE
        else -> Class.forName(name, false, cl)
    }
}
private fun findClassIfExists(name:String,cl:ClassLoader?)=runCatching { findClass(name,cl) }.getOrNull()
private fun parents(c:Class<*>) = generateSequence<Class<*>>(c) { it.superclass }
@JvmName("bridgefindField0")
private fun findField(c:Class<*>,n:String?) = parents(c).firstNotNullOfOrNull { cls -> runCatching { cls.getDeclaredField(n!!) }.getOrNull() }?.apply { isAccessible=true } ?: throw NoSuchFieldException(n)
private fun findFieldIfExists(c:Class<*>,n:String?) = runCatching { findField(c,n) }.getOrNull()
@JvmName("bridgefindFirstFieldByExactType0")
fun findFirstFieldByExactType(c:Class<*>,t:Class<*>?) = parents(c).flatMap { it.declaredFields.asSequence() }.first { it.type==t }.apply { isAccessible=true }
@JvmName("bridgegetObjectField0")
private fun getObjectField(o:Any,n:String?)=findField(o.javaClass,n).get(o)
@JvmName("bridgegetIntField0")
private fun getIntField(o:Any,n:String?)=getObjectField(o,n) as Int
@JvmName("bridgegetLongField0")
private fun getLongField(o:Any,n:String?)=getObjectField(o,n) as Long
private fun getBooleanField(o:Any,n:String?)=getObjectField(o,n) as Boolean
@JvmName("bridgegetStaticObjectField0")
private fun getStaticObjectField(c:Class<*>,n:String?)=findField(c,n).get(null)
@JvmName("bridgesetStaticObjectField0")
private fun setStaticObjectField(c:Class<*>,n:String?,v:Any?)=findField(c,n).set(null,v)
@JvmName("bridgesetObjectField0")
private fun setObjectField(o:Any,n:String?,v:Any?)=findField(o.javaClass,n).set(o,v)
@JvmName("bridgesetIntField0")
private fun setIntField(o:Any,n:String?,v:Any?)=findField(o.javaClass,n).set(o,v)
@JvmName("bridgesetLongField0")
private fun setLongField(o:Any,n:String?,v:Any?)=findField(o.javaClass,n).set(o,v)
@JvmName("bridgesetBooleanField0")
private fun setBooleanField(o:Any,n:String?,v:Any?)=findField(o.javaClass,n).set(o,v)
@JvmName("bridgesetFloatField0")
private fun setFloatField(o:Any,n:String?,v:Any?)=findField(o.javaClass,n).set(o,v)
private val boxes = listOf(Int::class, Long::class, Boolean::class, Float::class, Double::class, Char::class, Byte::class, Short::class).associate { it.javaPrimitiveType to it.javaObjectType }
private fun <T:Executable> Sequence<T>.best(a:Array<out Any?>):T = filter { it.parameterCount==a.size }.mapNotNull { m ->
    var cost=0
    for ((i,t) in m.parameterTypes.withIndex()) {
        val v=a[i]
        if(v==null) { if(t.isPrimitive) return@mapNotNull null; continue }
        val boxed=boxes[t] ?: t
        if(!boxed.isInstance(v)) return@mapNotNull null
        if(boxed!=v.javaClass) cost++
    }
    m to cost
}.minByOrNull { it.second }?.first?.apply { isAccessible=true } ?: throw NoSuchMethodException()
@JvmName("bridgecallMethod0")
private fun callMethod(o:Any,n:String?,vararg a:Any?)=parents(o.javaClass).flatMap { it.declaredMethods.asSequence() }.filter { it.name==n && !it.isStatic }.best(a).invoke(o,*a)
@JvmName("bridgecallStaticMethod0")
private fun callStaticMethod(c:Class<*>,n:String?,vararg a:Any?)=parents(c).flatMap { it.declaredMethods.asSequence() }.filter { it.name==n && it.isStatic }.best(a).invoke(null,*a)
private fun newInstance(c:Class<*>,vararg a:Any?)=c.declaredConstructors.asSequence().best(a).newInstance(*a)
private fun newInstance(c:Class<*>,t:Array<Class<*>>,vararg a:Any?)=c.getDeclaredConstructor(*t).apply { isAccessible=true }.newInstance(*a)
@JvmName("bridgecallMethod1")
private fun callMethod(o:Any,n:String?,t:Array<Class<*>>,vararg a:Any?)=o.javaClass.getDeclaredMethod(n!!,*t).apply { isAccessible=true }.invoke(o,*a)
@JvmName("bridgecallStaticMethod1")
private fun callStaticMethod(c:Class<*>,n:String?,t:Array<Class<*>>,vararg a:Any?)=c.getDeclaredMethod(n!!,*t).apply { isAccessible=true }.invoke(null,*a)
inline fun <T, R> T.runCatchingOrNull(func: T.() -> R?) = try {
    func()
} catch (e: Throwable) {
    null
}

fun Any.getObjectField(field: String?): Any? = getObjectField(this, field)

fun Any.getObjectFieldOrNull(field: String?): Any? = runCatchingOrNull {
    getObjectField(this, field)
}

@Suppress("UNCHECKED_CAST")
fun <T> Any.getObjectFieldAs(field: String?) = getObjectField(this, field) as T

@Suppress("UNCHECKED_CAST")
fun <T> Any.getObjectFieldOrNullAs(field: String?) = runCatchingOrNull {
    getObjectField(this, field) as T
}

fun Any.getIntField(field: String?) = getIntField(this, field)

fun Any.getIntFieldOrNull(field: String?) = runCatchingOrNull {
    getIntField(this, field)
}

fun Any.getLongField(field: String?) = getLongField(this, field)

fun Any.getLongFieldOrNull(field: String?) = runCatchingOrNull {
    getLongField(this, field)
}

fun Any.getBooleanFieldOrNull(field: String?) = runCatchingOrNull {
    getBooleanField(this, field)
}

fun Any.callMethod(methodName: String?, vararg args: Any?): Any? =
    callMethod(this, methodName, *args)

fun Any.callMethodOrNull(methodName: String?, vararg args: Any?): Any? = runCatchingOrNull {
    callMethod(this, methodName, *args)
}

fun Class<*>.callStaticMethod(methodName: String?, vararg args: Any?): Any? =
    callStaticMethod(this, methodName, *args)

fun Class<*>.callStaticMethodOrNull(methodName: String?, vararg args: Any?): Any? =
    runCatchingOrNull {
        callStaticMethod(this, methodName, *args)
    }

@Suppress("UNCHECKED_CAST")
fun <T> Class<*>.callStaticMethodAs(methodName: String?, vararg args: Any?) =
    callStaticMethod(this, methodName, *args) as T

@Suppress("UNCHECKED_CAST")
fun <T> Class<*>.callStaticMethodOrNullAs(methodName: String?, vararg args: Any?) =
    runCatchingOrNull {
        callStaticMethod(this, methodName, *args) as T
    }

@Suppress("UNCHECKED_CAST")
fun <T> Class<*>.getStaticObjectFieldAs(field: String?) = getStaticObjectField(this, field) as T

@Suppress("UNCHECKED_CAST")
fun <T> Class<*>.getStaticObjectFieldOrNullAs(field: String?) = runCatchingOrNull {
    getStaticObjectField(this, field) as T
}

fun Class<*>.getStaticObjectField(field: String?): Any? = getStaticObjectField(this, field)

fun Class<*>.getStaticObjectFieldOrNull(field: String?): Any? = runCatchingOrNull {
    getStaticObjectField(this, field)
}

fun Class<*>.setStaticObjectField(field: String?, obj: Any?) = apply {
    setStaticObjectField(this, field, obj)
}

fun Class<*>.setStaticObjectFieldIfExist(field: String?, obj: Any?) = apply {
    try {
        setStaticObjectField(this, field, obj)
    } catch (ignored: Throwable) {
    }
}

inline fun <reified T> Class<*>.findFieldByExactType(): Field? =
    findFirstFieldByExactType(this, T::class.java)

fun Class<*>.findFieldByExactType(type: Class<*>): Field? =
    findFirstFieldByExactType(this, type)

@Suppress("UNCHECKED_CAST")
fun <T> Any.callMethodAs(methodName: String?, vararg args: Any?) =
    callMethod(this, methodName, *args) as T

@Suppress("UNCHECKED_CAST")
fun <T> Any.callMethodOrNullAs(methodName: String?, vararg args: Any?) = runCatchingOrNull {
    callMethod(this, methodName, *args) as T
}

fun Any.callMethod(methodName: String?, parameterTypes: Array<Class<*>>, vararg args: Any?): Any? =
    callMethod(this, methodName, parameterTypes, *args)

fun Any.callMethodOrNull(
    methodName: String?,
    parameterTypes: Array<Class<*>>,
    vararg args: Any?
): Any? = runCatchingOrNull {
    callMethod(this, methodName, parameterTypes, *args)
}

fun Class<*>.callStaticMethod(
    methodName: String?,
    parameterTypes: Array<Class<*>>,
    vararg args: Any?
): Any? = callStaticMethod(this, methodName, parameterTypes, *args)

fun Class<*>.callStaticMethodOrNull(
    methodName: String?,
    parameterTypes: Array<Class<*>>,
    vararg args: Any?
): Any? = runCatchingOrNull {
    callStaticMethod(this, methodName, parameterTypes, *args)
}

fun String.findClass(classLoader: ClassLoader?): Class<*> = findClass(this, classLoader)

infix fun String.on(classLoader: ClassLoader?): Class<*> = findClass(this, classLoader)

fun String.findClassOrNull(classLoader: ClassLoader?): Class<*>? =
    findClassIfExists(this, classLoader)

infix fun String.from(classLoader: ClassLoader?): Class<*>? =
    findClassIfExists(this, classLoader)

fun Class<*>.new(vararg args: Any?): Any = newInstance(this, *args)

fun Class<*>.new(parameterTypes: Array<Class<*>>, vararg args: Any?): Any =
    newInstance(this, parameterTypes, *args)

fun Class<*>.findField(field: String?): Field = findField(this, field)

fun Class<*>.findFieldOrNull(field: String?): Field? = findFieldIfExists(this, field)

fun <T : Any> T.setIntField(field: String?, value: Int) = apply {
    setIntField(this, field, value)
}

fun <T : Any> T.setLongField(field: String?, value: Long) = apply {
    setLongField(this, field, value)
}

fun <T : Any> T.setObjectField(field: String?, value: Any?) = apply {
    setObjectField(this, field, value)
}

fun <T : Any> T.setBooleanField(field: String?, value: Boolean) = apply {
    setBooleanField(this, field, value)
}

fun <T : Any> T.setFloatField(field: String?, value: Float) = apply {
    setFloatField(this, field, value)
}

fun Class<*>.findFirstFieldByExactType(type: Class<*>): Field =
    findFirstFieldByExactType(this, type)

fun Class<*>.findFirstFieldByExactTypeOrNull(type: Class<*>?): Field? = runCatchingOrNull {
    findFirstFieldByExactType(this, type)
}

fun Any.getFirstFieldByExactType(type: Class<*>): Any? =
    javaClass.findFirstFieldByExactType(type).get(this)

@Suppress("UNCHECKED_CAST")
fun <T> Any.getFirstFieldByExactTypeAs(type: Class<*>) =
    javaClass.findFirstFieldByExactType(type).get(this) as? T

inline fun <reified T : Any> Any.getFirstFieldByExactType() =
    javaClass.findFirstFieldByExactType(T::class.java).get(this) as? T

fun Any.getFirstFieldByExactTypeOrNull(type: Class<*>?): Any? = runCatchingOrNull {
    javaClass.findFirstFieldByExactTypeOrNull(type)?.get(this)
}

@Suppress("UNCHECKED_CAST")
fun <T> Any.getFirstFieldByExactTypeOrNullAs(type: Class<*>?) =
    getFirstFieldByExactTypeOrNull(type) as? T

inline fun <reified T> Any.getFirstFieldByExactTypeOrNull() =
    getFirstFieldByExactTypeOrNull(T::class.java) as? T

inline fun ClassLoader.findDexClassLoader(crossinline delegator: (BaseDexClassLoader) -> BaseDexClassLoader = { x -> x }): BaseDexClassLoader? {
    var classLoader = this
    while (classLoader !is BaseDexClassLoader) {
        if (classLoader.parent != null) classLoader = classLoader.parent
        else return null
    }
    return delegator(classLoader)
}

inline fun ClassLoader.allClassesList(crossinline delegator: (BaseDexClassLoader) -> BaseDexClassLoader = { x -> x }): List<String> {
    return findDexClassLoader(delegator)?.getObjectField("pathList")
        ?.getObjectFieldAs<Array<Any>>("dexElements")
        ?.flatMap {
            it.getObjectField("dexFile")?.callMethodAs<Enumeration<String>>("entries")?.toList()
                .orEmpty()
        }.orEmpty()
}

val Member.isStatic: Boolean
    inline get() = Modifier.isStatic(modifiers)
val Member.isFinal: Boolean
    inline get() = Modifier.isFinal(modifiers)
val Member.isPublic: Boolean
    inline get() = Modifier.isPublic(modifiers)
val Member.isNotStatic: Boolean
    inline get() = !isStatic
val Member.isAbstract: Boolean
    inline get() = Modifier.isAbstract(modifiers)
val Member.isPrivate: Boolean
    inline get() = Modifier.isPrivate(modifiers)
val Class<*>.isAbstract: Boolean
    inline get() = !isPrimitive && Modifier.isAbstract(modifiers)
val Class<*>.isFinal: Boolean
    inline get() = !isPrimitive && Modifier.isFinal(modifiers)
