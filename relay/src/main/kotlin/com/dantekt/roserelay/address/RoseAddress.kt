package com.dantekt.roserelay.address

import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.Security
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class RoseAddress(val hostName: String, val port: Int)

inline val RoseAddress.inetSocketAddress: InetSocketAddress
    get() = freshSocketAddress()





fun RoseAddress.freshSocketAddress(): InetSocketAddress {
    if (hostName == "0.0.0.0" || hostName == "::" ||
        hostName == "127.0.0.1" || hostName == "::1" ||
        hostName == "localhost"
    ) {
        return InetSocketAddress(hostName, port)
    }
    val resolved = runCatching { resolveFreshAddresses() }.getOrNull().orEmpty().firstOrNull()
        ?: return InetSocketAddress.createUnresolved(hostName, port)
    return InetSocketAddress(resolved, port)
}











fun RoseAddress.resolveFreshAddresses(): List<InetAddress> {
    if (isLiteralIp(hostName)) {
        return runCatching { listOf(InetAddress.getByName(hostName)) }.getOrNull().orEmpty()
    }
    resolveViaAndroidDns(hostName)?.takeIf { it.isNotEmpty() }?.let {
        return preferIpv4Shuffled(it)
    }
    clearJvmDnsCache()
    val all = runCatching { InetAddress.getAllByName(hostName).toList() }.getOrNull().orEmpty()
    return preferIpv4Shuffled(all)
}

private fun isLiteralIp(host: String): Boolean {
    if (host.all { it.isDigit() || it == '.' }) return true
    if (host.contains(':')) return true
    return false
}

private fun preferIpv4Shuffled(addresses: List<InetAddress>): List<InetAddress> {
    val (v4, v6) = addresses.partition { it.address.size == 4 }
    return v4.shuffled() + v6.shuffled()
}






private fun resolveViaAndroidDns(host: String): List<InetAddress>? {
    return try {
        val dnsResolverClass = Class.forName("android.net.DnsResolver")
        val getInstance = dnsResolverClass.getMethod("getInstance")
        val resolver = getInstance.invoke(null) ?: return null

        val flags = runCatching {
            dnsResolverClass.getField("FLAG_EMPTY").getInt(null)
        }.getOrNull() ?: 0

        val cancellationClass = Class.forName("android.os.CancellationSignal")
        val cancellation = cancellationClass.getDeclaredConstructor().newInstance()

        var answer: List<InetAddress>? = null
        val latch = CountDownLatch(1)
        val callbackClass = Class.forName("android.net.DnsResolver\$Callback")
        val proxy = java.lang.reflect.Proxy.newProxyInstance(
            dnsResolverClass.classLoader,
            arrayOf(callbackClass)
        ) { _, method, args ->
            when (method.name) {
                "onAnswer" -> {
                    @Suppress("UNCHECKED_CAST")
                    answer = (args?.get(0) as? List<*>)?.filterIsInstance<InetAddress>()
                    latch.countDown()
                    null
                }
                "onError" -> {
                    latch.countDown()
                    null
                }
                else -> null
            }
        }


        val query = dnsResolverClass.methods.firstOrNull { it.name == "query" && it.parameterTypes.size == 6 }
            ?: return null
        query.invoke(
            resolver,
            null,
            host,
            flags,
            Executor { it.run() },
            cancellation,
            proxy
        )
        if (!latch.await(5, TimeUnit.SECONDS)) {
            runCatching { cancellationClass.getMethod("cancel").invoke(cancellation) }
            return null
        }
        answer
    } catch (_: Exception) {
        null
    }
}

private val dnsCacheDisabled = AtomicBoolean(false)






fun disableJvmDnsCache() {
    if (!dnsCacheDisabled.compareAndSet(false, true)) return
    runCatching { Security.setProperty("networkaddress.cache.ttl", "0") }
    runCatching { Security.setProperty("networkaddress.cache.negative.ttl", "0") }
}






fun clearJvmDnsCache() {
    runCatching {
        for (field in InetAddress::class.java.declaredFields) {
            runCatching {
                if (!java.lang.reflect.Modifier.isStatic(field.modifiers)) return@runCatching
                field.isAccessible = true
                val cacheObj = field.get(null) ?: return@runCatching
                val inner = cacheObj.javaClass.declaredFields.firstOrNull {
                    (it.name == "cache" || it.name == "map") &&
                        MutableMap::class.java.isAssignableFrom(it.type)
                } ?: return@runCatching
                inner.isAccessible = true
                (inner.get(cacheObj) as? MutableMap<*, *>)?.clear()
            }
        }
    }
}
