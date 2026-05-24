package com.example.contactsmanager

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val repository by lazy { ContactsRepository(this) }

    private var contactService: IContactService? = null
    private var isBound = false
    private var refreshTrigger = mutableStateOf(0)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            contactService = IContactService.Stub.asInterface(service)
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            contactService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val intent = Intent(this, ContactService::class.java)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ContactsScreen(
                        repository = repository,
                        refreshTrigger = refreshTrigger.value,
                        onDeleteDuplicatesClick = {
                            onDeleteDuplicatesRequested {
                                refreshTrigger.value++
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val hasReadGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val hasWriteGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

        if (hasReadGranted && hasWriteGranted) {
            refreshTrigger.value++
        }
    }

    private fun onDeleteDuplicatesRequested(onRefresh: () -> Unit) {
        if (!isBound || contactService == null) {
            Toast.makeText(this, "Сервис удаления еще не готов", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            contactService?.deleteDuplicates(object : IContactServiceCallback.Stub() {
                override fun onSuccess(deletedCount: Int) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Успешно удалено дубликатов: $deletedCount", Toast.LENGTH_LONG).show()
                        onRefresh()
                    }
                }

                override fun onError(errorMessage: String?) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Ошибка: $errorMessage", Toast.LENGTH_LONG).show()
                    }
                }

                override fun onNoDuplicatesFound() {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Дубликаты не найдены", Toast.LENGTH_SHORT).show()
                    }
                }
            })
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка связи с сервисом", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    repository: ContactsRepository,
    refreshTrigger: Int,
    onDeleteDuplicatesClick: () -> Unit
) {
    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    var hasContactsPermission by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[Manifest.permission.READ_CONTACTS] == true
        val writeGranted = permissions[Manifest.permission.WRITE_CONTACTS] == true
        hasContactsPermission = readGranted && writeGranted
        if (hasContactsPermission) {
            contacts = repository.fetchContacts()
        } else {
            Toast.makeText(context, "Необходимы разрешения", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(refreshTrigger) {
        val hasReadGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val hasWriteGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

        if (hasReadGranted && hasWriteGranted) {
            hasContactsPermission = true
            contacts = repository.fetchContacts()
        } else if (refreshTrigger == 0) {
            permissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
        }
    }

    val groupedContacts = remember(contacts) {
        contacts.sortedBy { it.name }.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Контакты устройства") })
        }
    ) { paddingValues ->
        if (hasContactsPermission) {
            if (contacts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Text("Контакты не найдены")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        groupedContacts.forEach { (initial, contactsInGroup) ->
                            stickyHeader {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = initial.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            items(contactsInGroup) { contact ->
                                ContactItem(contact = contact)
                            }
                        }
                    }

                    Button(
                        onClick = onDeleteDuplicatesClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2F55A4)
                        )
                    ) {
                        Text(
                            text = "Delete duplicate contacts",
                            fontSize = 16.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Button(onClick = {
                    permissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                }) {
                    Text("Предоставить разрешения")
                }
            }
        }
    }
}

@Composable
fun ContactItem(contact: Contact) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF2F55A4), shape = CircleShape)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(text = contact.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = contact.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
