package com.shizuku.aioperator.domain.model

import android.os.Parcel

inline fun <reified T : Enum<T>> Parcel.readEnumOrDefault(defaultValue: T): T {
    val value = readString() ?: return defaultValue
    return runCatching { enumValueOf<T>(value) }.getOrDefault(defaultValue)
}

fun Parcel.writeEnum(value: Enum<*>) {
    writeString(value.name)
}

@Suppress("UNCHECKED_CAST")
fun <K, V> Parcel.readMapOrEmpty(classLoader: ClassLoader?): Map<K, V> {
    return (readHashMap(classLoader) as? Map<K, V>) ?: emptyMap()
}
