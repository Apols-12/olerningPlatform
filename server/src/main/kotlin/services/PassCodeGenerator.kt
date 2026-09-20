package com.apols.services

import java.util.UUID

object PassCodeGenerator {
    fun generate(): String {
        val chars = ('A'..'Z') + ('0'..'9')
        val randomString = UUID.randomUUID().toString().takeLast(3)
        return (1..5).map { chars.random() }.joinToString("") + randomString
    }
}
