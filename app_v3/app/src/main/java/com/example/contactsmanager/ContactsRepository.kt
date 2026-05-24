package com.example.contactsmanager

import android.content.Context
import android.provider.ContactsContract
import android.util.Log

class ContactsRepository(private val context: Context) {

    fun fetchContacts(): List<Contact> {
        val contactsList = mutableListOf<Contact>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )

        cursor?.use { c ->
            val idIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (c.moveToNext()) {
                val id = if (idIndex != -1) c.getString(idIndex) else ""
                val name = if (nameIndex != -1) c.getString(nameIndex) else "Unknown"
                val number = if (numberIndex != -1) c.getString(numberIndex) else ""

                if (number.isNotEmpty()) {
                    contactsList.add(Contact(id, name, number))
                }
            }
        } ?: Log.e("ContactsRepository", "Курсор вернул null. Возможно, нет разрешений.")

        return contactsList
    }
}
