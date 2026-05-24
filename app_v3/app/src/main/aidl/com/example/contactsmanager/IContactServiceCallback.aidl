package com.example.contactsmanager;

interface IContactServiceCallback {
    void onSuccess(int deletedCount);
    void onError(String errorMessage);
    void onNoDuplicatesFound();
}
