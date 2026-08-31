package com.uplock.alarm.challenge

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag

internal const val NFC_READER_FLAGS =
    NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
        NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V or
        NfcAdapter.FLAG_READER_NFC_BARCODE

internal fun NfcAdapter.startReaderMode(activity: Activity, onTag: (Tag) -> Unit): Boolean {
    if (!isEnabled) return false
    enableReaderMode(activity, onTag, NFC_READER_FLAGS, null)
    return true
}
