package com.example.smartattendance

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.smartattendance.data.network.DayDto
import com.google.gson.Gson
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object OfflineStore {
    private const val alias="attendance.snapshot.v1"
    private lateinit var file:File
    private var generation=0L
    @Synchronized fun init(context:Context) { file=File(context.noBackupFilesDir,"attendance.snapshot") }
    @Synchronized fun version()=generation
    private fun store()=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    @Synchronized fun exists()=::file.isInitialized && file.exists()
    @Synchronized fun clear() {
        generation++
        if(::file.isInitialized) {
            file.delete()
            runCatching { store().deleteEntry(alias) }
        }
    }

    @Suppress("DEPRECATION")
    private fun newKey():SecretKey {
        val generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setUserAuthenticationRequired(true).setUserAuthenticationValidityDurationSeconds(60).build())
        return generator.generateKey()
    }

    @Synchronized fun save(rows:List<DayDto>,stamp:Long,expected:Long) {
        check(expected==generation && rows.isNotEmpty())
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,newKey())
        check(cipher.iv.size==12)
        val safe=rows.map { it.copy(medical=false) }
        val encrypted=cipher.doFinal((stamp.toString()+"\n"+Gson().toJson(safe)).toByteArray())
        val temp=File(file.parentFile,"snapshot.tmp")
        try {
            temp.writeBytes(cipher.iv+encrypted)
            check(temp.renameTo(file))
        } finally { temp.delete() }
    }

    @Synchronized fun read():Pair<Long,List<DayDto>> {
        val bytes=file.readBytes()
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,store().getKey(alias,null) as SecretKey,GCMParameterSpec(128,bytes,0,12))
        val payload=String(cipher.doFinal(bytes,12,bytes.size-12),Charsets.UTF_8)
        val stamp=payload.substringBefore('\n').toLong()
        if(System.currentTimeMillis()-stamp !in 0L until 86400000L) {
            clear()
            error("Expired")
        }
        return stamp to Gson().fromJson(payload.substringAfter('\n'),Array<DayDto>::class.java).toList()
    }
}
