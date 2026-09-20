package com.apols.services

import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin

class CertificateVerificationService {

    fun getClientIp(call: ApplicationCall): String? {
        return try {
            call.request.origin.remoteHost
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getUserAgent(call: ApplicationCall): String? {
        return call.request.headers["User-Agent"]
    }

    fun maskIp(ip: String?): String? {
        return if (ip.isNullOrEmpty()) {
            null
        } else {
            try {
                val parts = ip.split(".")
                if (parts.size == 4) {
                    "${parts[0]}.${parts[1]}.***.***"
                } else {
                    // Handle IPv6 or other formats
                    ip.takeWhile { it != ':' } + ":***:***"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                "***.***.***.***"
            }
        }
    }

    fun validateCertificateId(certificateId: String): Boolean {
        return certificateId.matches(Regex("^KLC-[A-Z0-9]{8}-[0-9]{4}$"))
    }
}
