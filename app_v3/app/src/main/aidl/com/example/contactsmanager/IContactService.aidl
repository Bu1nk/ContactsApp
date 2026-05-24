package com.example.contactsmanager;

import com.example.contactsmanager.IContactServiceCallback;

interface IContactService {
    void deleteDuplicates(IContactServiceCallback callback);
}
