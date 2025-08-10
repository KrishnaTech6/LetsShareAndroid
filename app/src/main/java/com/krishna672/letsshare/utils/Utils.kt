package com.krishna672.letsshare.utils

import android.content.Intent
import android.os.Parcel
import android.util.Base64

fun intentToBase64(intent: Intent): String {
    val parcel = Parcel.obtain()
    intent.writeToParcel(parcel, 0)
    val bytes = parcel.marshall()
    parcel.recycle()
    return Base64.encodeToString(bytes, Base64.DEFAULT)
}

fun base64ToIntent(base64: String): Intent {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    val parcel = Parcel.obtain()
    parcel.unmarshall(bytes, 0, bytes.size)
    parcel.setDataPosition(0)
    val intent = Intent.CREATOR.createFromParcel(parcel)
    parcel.recycle()
    return intent
}