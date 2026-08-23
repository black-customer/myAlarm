package com.uplock.alarm.challenge

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.nio.charset.StandardCharsets

object NfcChallenge {
    const val MIME_TYPE = "application/vnd.uplock.challenge"

    fun write(tag: Tag, token: String): Result<Unit> = runCatching {
        val record = NdefRecord.createMime(MIME_TYPE, token.toByteArray(StandardCharsets.UTF_8))
        val message = NdefMessage(arrayOf(record))
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.connect()
            try {
                check(ndef.isWritable) { "这个 NFC 标签不可写" }
                check(ndef.maxSize >= message.toByteArray().size) { "这个 NFC 标签容量不足" }
                ndef.writeNdefMessage(message)
            } finally {
                ndef.close()
            }
        } else {
            val formatable = NdefFormatable.get(tag) ?: error("这个标签不支持 NDEF")
            formatable.connect()
            try {
                formatable.format(message)
            } finally {
                formatable.close()
            }
        }
    }

    fun read(tag: Tag): String? = runCatching {
        val ndef = Ndef.get(tag) ?: return@runCatching null
        ndef.connect()
        try {
            ndef.ndefMessage?.records
                ?.firstOrNull { String(it.type, StandardCharsets.US_ASCII) == MIME_TYPE }
                ?.payload
                ?.toString(StandardCharsets.UTF_8)
        } finally {
            ndef.close()
        }
    }.getOrNull()
}
