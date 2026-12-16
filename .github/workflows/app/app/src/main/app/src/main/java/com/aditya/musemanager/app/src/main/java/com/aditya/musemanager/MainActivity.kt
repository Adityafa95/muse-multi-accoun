package com.aditya.musemanager

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MainActivity : AppCompatActivity() {

    data class AccountSession(val id: String, val name: String, val url: String)

    private val accountList = mutableListOf<AccountSession>()
    private lateinit var adapter: ArrayAdapter<String>
    private val displayNames = mutableListOf<String>()

    private val defaultMuseUrl = "https://muse.ai"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val btnAdd = Button(this).apply {
            text = "+ Tambah Akun Muse"
        }

        val listView = ListView(this)

        rootLayout.addView(btnAdd)
        rootLayout.addView(listView)
        setContentView(rootLayout)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayNames)
        listView.adapter = adapter

        loadAccounts()

        btnAdd.setOnClickListener {
            showAddAccountDialog()
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val selected = accountList[position]
            val intent = Intent(this, SessionActivity::class.java).apply {
                putExtra("PROFILE_ID", selected.id)
                putExtra("PROFILE_NAME", selected.name)
                putExtra("TARGET_URL", selected.url)
            }
            startActivity(intent)
        }

        listView.setOnItemLongClickListener { _, _, position, _ ->
            val selected = accountList[position]
            AlertDialog.Builder(this)
                .setTitle("Hapus Sesi ${selected.name}?")
                .setMessage("Semua cookie dan data login akun ini akan dihapus permanen.")
                .setPositiveButton("Hapus") { _, _ ->
                    deleteAccount(position)
                }
                .setNegativeButton("Batal", null)
                .show()
            true
        }
    }

    private fun showAddAccountDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
        }

        val inputName = EditText(this).apply {
            hint = "Nama Akun (misal: Muse Akun 1)"
        }
        val inputUrl = EditText(this).apply {
            hint = "URL Website"
            setText(defaultMuseUrl)
        }

        layout.addView(inputName)
        layout.addView(inputUrl)

        AlertDialog.Builder(this)
            .setTitle("Buat Sesi Akun Baru")
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val name = inputName.text.toString().trim()
                var url = inputUrl.text.toString().trim()
                if (name.isNotEmpty()) {
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "https://$url"
                    }
                    val uniqueProfileId = "profile_${UUID.randomUUID()}"
                    accountList.add(AccountSession(uniqueProfileId, name, url))
                    saveAccounts()
                    refreshList()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteAccount(position: Int) {
        val target = accountList[position]
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            ProfileStore.getInstance().deleteProfile(target.id)
        }
        accountList.removeAt(position)
        saveAccounts()
        refreshList()
        Toast.makeText(this, "Sesi & Cookie ${target.name} dihapus", Toast.LENGTH_SHORT).show()
    }

    private fun saveAccounts() {
        val prefs = getSharedPreferences("muse_accounts_db", Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (acc in accountList) {
            val obj = JSONObject().apply {
                put("id", acc.id)
                put("name", acc.name)
                put("url", acc.url)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("accounts", jsonArray.toString()).apply()
    }

    private fun loadAccounts() {
        val prefs = getSharedPreferences("muse_accounts_db", Context.MODE_PRIVATE)
        val raw = prefs.getString("accounts", "[]") ?: "[]"
        val jsonArray = JSONArray(raw)
        accountList.clear()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            accountList.add(
                AccountSession(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    url = obj.getString("url")
                )
            )
        }
        refreshList()
    }

    private fun refreshList() {
        displayNames.clear()
        for (acc in accountList) {
            displayNames.add("👤 ${acc.name}\n     ${acc.url}")
        }
        adapter.notifyDataSetChanged()
    }
}
