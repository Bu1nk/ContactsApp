package com.example.contactsmanager

import android.app.Service
import android.content.ContentProviderOperation
import android.content.Intent
import android.os.IBinder
import android.provider.ContactsContract
import android.util.Log
import java.util.concurrent.Executors

class ContactService : Service() {

    private val executor = Executors.newSingleThreadExecutor()

    private val binder = object : IContactService.Stub() {
        override fun deleteDuplicates(callback: IContactServiceCallback?) {
            executor.execute {
                try {
                    performDeleteDuplicates(callback)
                } catch (e: Exception) {
                    Log.e("ContactService", "Ошибка при удалении", e)
                    callback?.onError(e.localizedMessage ?: "Unknown error")
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    private fun performDeleteDuplicates(callback: IContactServiceCallback?) {
        val resolver = contentResolver
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection, null, null, null
        )

        val contactsMap = HashMap<String, MutableList<String>>()

        cursor?.use { c ->
            val idIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (c.moveToNext()) {
                val id = if (idIndex != -1) c.getString(idIndex) else continue
                val name = if (nameIndex != -1) c.getString(nameIndex) else ""
                val number = if (numberIndex != -1) c.getString(numberIndex) else ""

                val cleanNumber = number.replace(Regex("[\\s\\-\\(\\)]"), "")
                val key = "$name|$cleanNumber"

                if (!contactsMap.containsKey(key)) {
                    contactsMap[key] = mutableListOf()
                }
                contactsMap[key]?.add(id)
            }
        }

        val operations = ArrayList<ContentProviderOperation>()
        var duplicatesCount = 0

        for ((_, ids) in contactsMap) {
            if (ids.size > 1) {
                for (i in 1 until ids.size) {
                    val duplicateId = ids[i]
                    val op = ContentProviderOperation.newDelete(ContactsContract.RawContacts.CONTENT_URI)
                        .withSelection("${ContactsContract.RawContacts.CONTACT_ID} = ?", arrayOf(duplicateId))
                        .build()
                    operations.add(op)
                    duplicatesCount++
                }
            }
        }

        if (operations.isEmpty()) {
            callback?.onNoDuplicatesFound()
        } else {
            resolver.applyBatch(ContactsContract.AUTHORITY, operations)
            // Вызываем метод строго через интерфейс AIDL, исключая конфликты с Kotlin Result
            callback?.onSuccess(duplicatesCount)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
