package com.example.apptoapp

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvContactInfo: TextView
    private lateinit var imgContactPhoto: ImageView

    // --- Permission launcher ---
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                pickContactLauncher.launch(null)
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    // --- Contact picker launcher ---
    private val pickContactLauncher =
        registerForActivityResult(ActivityResultContracts.PickContact()) { contactUri ->
            if (contactUri != null) {
                loadContactDetails(contactUri)
            } else {
                tvContactInfo.text = "No contact selected"
                imgContactPhoto.setImageResource(0)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- Task 2 views ---
        tvContactInfo = findViewById(R.id.tvContactInfo)
        imgContactPhoto = findViewById(R.id.imgContactPhoto)
        val btnPickContact = findViewById<Button>(R.id.btnPickContact)

        btnPickContact.setOnClickListener {
            when {
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    pickContactLauncher.launch(null)
                }
                shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS) -> {
                    Toast.makeText(this, "Contacts permission required", Toast.LENGTH_SHORT).show()
                    requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            }
        }

        // --- Task 1 listeners (same as before) ---
        setupTask1Intents()
    }

    // ------------------- Task 2: Load Contact -------------------
    private fun loadContactDetails(contactUri: Uri) {
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME
        )

        contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val contactId =
                    cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
                val name =
                    cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME))

                val phone = getPhoneNumber(contactId)
                val email = getEmail(contactId)
                val dob = getBirthday(contactId)
                val address = getAddress(contactId)
                val photo = getPhoto(contactId)

                val info = """
                    Name: $name
                    Phone: ${phone ?: "-"}
                    Email: ${email ?: "-"}
                    Birthday: ${dob ?: "-"}
                    Address: ${address ?: "-"}
                """.trimIndent()

                tvContactInfo.text = info

                if (photo != null) {
                    val bitmap = BitmapFactory.decodeByteArray(photo, 0, photo.size)
                    imgContactPhoto.setImageBitmap(bitmap)
                } else {
                    imgContactPhoto.setImageResource(0) // clear if no photo
                }
            }
        }
    }

    private fun getPhoneNumber(contactId: String): String? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )?.use {
            if (it.moveToFirst()) {
                return it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
            }
        }
        return null
    }

    private fun getEmail(contactId: String): String? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS)
        contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            projection,
            "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )?.use {
            if (it.moveToFirst()) {
                return it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.ADDRESS))
            }
        }
        return null
    }

    private fun getBirthday(contactId: String): String? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Event.START_DATE)
        contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?",
            arrayOf(
                contactId,
                ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
            ),
            null
        )?.use {
            if (it.moveToFirst()) {
                return it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Event.START_DATE))
            }
        }
        return null
    }

    private fun getAddress(contactId: String): String? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS)
        contentResolver.query(
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI,
            projection,
            "${ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )?.use {
            if (it.moveToFirst()) {
                return it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS))
            }
        }
        return null
    }

    private fun getPhoto(contactId: String): ByteArray? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Photo.PHOTO)
        contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE),
            null
        )?.use {
            if (it.moveToFirst()) {
                return it.getBlob(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Photo.PHOTO))
            }
        }
        return null
    }

    // ------------------- Task 1: Intents -------------------
    private fun setupTask1Intents() {
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etMap = findViewById<EditText>(R.id.etMap)
        val etSmsTo = findViewById<EditText>(R.id.etSmsTo)
        val etSmsBody = findViewById<EditText>(R.id.etSmsBody)
        val etEmailTo = findViewById<EditText>(R.id.etEmailTo)
        val etEmailSubject = findViewById<EditText>(R.id.etEmailSubject)
        val etEmailBody = findViewById<EditText>(R.id.etEmailBody)
        val etUrl = findViewById<EditText>(R.id.etUrl)

        val btnDial = findViewById<Button>(R.id.btnDial)
        val btnMap = findViewById<Button>(R.id.btnMap)
        val btnSms = findViewById<Button>(R.id.btnSms)
        val btnEmail = findViewById<Button>(R.id.btnEmail)
        val btnBrowser = findViewById<Button>(R.id.btnBrowser)

        btnDial.setOnClickListener {
            val number = etPhone.text.toString().trim().ifEmpty { "0771234567" }
            startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        }

        btnMap.setOnClickListener {
            val query = etMap.text.toString().trim().ifEmpty { "Colombo" }
            val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
            startSafely(Intent(Intent.ACTION_VIEW, uri))
        }

        btnSms.setOnClickListener {
            val to = etSmsTo.text.toString().trim().ifEmpty { "0771234567" }
            val body = etSmsBody.text.toString().trim().ifEmpty { "Hello from our app!" }
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$to"))
            intent.putExtra("sms_body", body)
            startSafely(intent)
        }

        btnEmail.setOnClickListener {
            val to = etEmailTo.text.toString().trim().ifEmpty { "someone@example.com" }
            val subject = etEmailSubject.text.toString().trim().ifEmpty { "Greetings" }
            val body = etEmailBody.text.toString().trim().ifEmpty { "This is a test email." }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            startSafely(Intent.createChooser(intent, "Send email via"))
        }

        btnBrowser.setOnClickListener {
            val urlInput = etUrl.text.toString().trim().ifEmpty { "https://www.google.com" }
            val url = if (urlInput.startsWith("http")) urlInput else "https://$urlInput"
            startSafely(Intent.createChooser(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Open with"))
        }
    }

    private fun startSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (ex: ActivityNotFoundException) {
            Toast.makeText(this, "No app found to handle this action.", Toast.LENGTH_SHORT).show()
        } catch (ex: Exception) {
            Toast.makeText(this, "Couldn't launch: ${ex.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
