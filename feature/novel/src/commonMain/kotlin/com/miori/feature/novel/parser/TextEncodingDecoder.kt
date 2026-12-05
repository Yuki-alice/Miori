package com.miori.feature.novel.parser

/**
 * Decodes raw text bytes handling UTF-8 BOM, UTF-16 LE/BE BOM, strict UTF-8,
 * and regional GB18030/GBK fallback on JVM and Android.
 */
expect fun decodeTextBytesWithFallback(bytes: ByteArray): String
