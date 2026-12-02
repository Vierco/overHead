package com.alvarez.overhead.data

import com.alvarez.overhead.data.remote.networkJson

object Fixtures {
    fun read(path: String): String {
        val resource = Fixtures::class.java.classLoader?.getResource("fixtures/$path")
        return requireNotNull(resource) { "No existe la fixture $path" }.readText()
    }

    inline fun <reified T> decode(path: String): T = networkJson.decodeFromString<T>(read(path))
}
