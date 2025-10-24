package com.example.readcontactesy

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import pub.devrel.easypermissions.AfterPermissionGranted
import pub.devrel.easypermissions.EasyPermissions

class MainActivity : AppCompatActivity(), EasyPermissions.PermissionCallbacks {

    companion object {
        const val RC_CONTACTS_PERM = 123
        const val RC_CALL_PHONE_PERM = 124
    }

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ContactsAdapter
    private val contactsList = mutableListOf<Contact>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerViewContacts)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ContactsAdapter(contactsList) { phoneNumber ->
            callPhoneNumber(phoneNumber)
        }
        recyclerView.adapter = adapter

        requestContactsPermission()
    }

    @AfterPermissionGranted(RC_CONTACTS_PERM)
    private fun requestContactsPermission() {
        val perms = arrayOf(Manifest.permission.READ_CONTACTS)
        if (EasyPermissions.hasPermissions(this, *perms)) {
            loadContacts()
        } else {
            EasyPermissions.requestPermissions(
                this,
                "Cette application a besoin d'accéder à vos contacts pour les afficher.",
                RC_CONTACTS_PERM,
                *perms
            )
        }
    }

    private fun loadContacts() {
        contactsList.clear()
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            null, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )
        cursor?.use {
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = it.getString(nameIndex)
                val number = it.getString(numberIndex)
                contactsList.add(Contact(name, number))
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun callPhoneNumber(phoneNumber: String) {
        val perms = arrayOf(Manifest.permission.CALL_PHONE)
        if (EasyPermissions.hasPermissions(this, *perms)) {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:$phoneNumber")
            startActivity(intent)
        } else {
            EasyPermissions.requestPermissions(
                this,
                "Cette application a besoin de la permission d'appeler pour passer un appel.",
                RC_CALL_PHONE_PERM,
                *perms
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: MutableList<String>) {
        if (requestCode == RC_CONTACTS_PERM) {
            loadContacts()
        } else if (requestCode == RC_CALL_PHONE_PERM) {
            Toast.makeText(this, "Permission d'appel accordée, réessayez d'appeler.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPermissionsDenied(requestCode: Int, perms: MutableList<String>) {
        Toast.makeText(this, "Permission refusée.", Toast.LENGTH_SHORT).show()
    }
}

data class Contact(val name: String, val phoneNumber: String)

class ContactsAdapter(
    private val contacts: List<Contact>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<ContactsAdapter.ContactViewHolder>() {

    inner class ContactViewHolder(val view: android.view.View) : RecyclerView.ViewHolder(view) {
        val nameTextView = view.findViewById<android.widget.TextView>(android.R.id.text1)
        val numberTextView = view.findViewById<android.widget.TextView>(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ContactViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ContactViewHolder(view)
    }

    override fun getItemCount(): Int = contacts.size

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contacts[position]
        holder.nameTextView.text = contact.name
        holder.numberTextView.text = contact.phoneNumber
        holder.view.setOnClickListener {
            onItemClick(contact.phoneNumber)
        }
    }
}
