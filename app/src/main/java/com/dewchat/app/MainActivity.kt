package com.dewchat.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {

    private val BASE_URL = "https://dewchat-11d51-default-rtdb.asia-southeast1.firebasedatabase.app"

    private var username = "Anonim"
    private var phone = "-"
    private var bio = "Hai, saya pakai DewChat!"
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var contentContainer: FrameLayout
    private lateinit var tabChat: TextView
    private lateinit var tabStatus: TextView
    private lateinit var tabCall: TextView
    private lateinit var tabProfile: TextView

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var chatAdapter: ChatAdapter
    private var chatStarted = false

    data class ChatMessage(val text: String, val sender: String, val isMine: Boolean, val time: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFFECE5DD.toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF075E54.toInt())
            setPadding(24, 28, 24, 28)
        }
        header.addView(TextView(this).apply {
            text = "DewChat"
            textSize = 20f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(TextView(this).apply {
            text = "⋮"
            textSize = 26f
            setTextColor(Color.WHITE)
        })
        root.addView(header)

        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        root.addView(contentContainer)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(0, 12, 0, 12)
        }

        tabChat = makeTab("💬", "Chat")
        tabStatus = makeTab("🟢", "Status")
        tabCall = makeTab("📞", "Panggilan")
        tabProfile = makeTab("👤", "Profil")

        bottomBar.addView(tabChat)
        bottomBar.addView(tabStatus)
        bottomBar.addView(tabCall)
        bottomBar.addView(tabProfile)
        root.addView(bottomBar)

        setContentView(root)

        tabChat.setOnClickListener { showChatTab() }
        tabStatus.setOnClickListener { showStatusTab() }
        tabCall.setOnClickListener { showCallTab() }
        tabProfile.setOnClickListener { showProfileTab() }

        askUsernameAndPhone()
    }

    private fun makeTab(icon: String, label: String): TextView {
        return TextView(this).apply {
            text = "$icon\n$label"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF075E54.toInt())
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
    }

    private fun askUsernameAndPhone() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 0)
        }
        val editName = EditText(this).apply { hint = "Nama kamu" }
        val editPhone = EditText(this).apply {
            hint = "Nomor HP (08xxx)"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        container.addView(editName)
        container.addView(editPhone)

        AlertDialog.Builder(this)
            .setTitle("Masuk DewChat")
            .setMessage("Masukkan nama dan nomor HP:")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("Masuk") { _, _ ->
                username = editName.text.toString().trim().ifEmpty { "Anonim" }
                phone = editPhone.text.toString().trim().ifEmpty { "-" }
                showChatTab()
            }
            .show()
    }

    // ================= TAB CHAT =================
    private fun showChatTab() {
        contentContainer.removeAllViews()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val listView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setPadding(16, 16, 16, 16)
            transcriptMode = ListView.TRANSCRIPT_MODE_NORMAL
            setBackgroundColor(0xFFECE5DD.toInt())
            divider = null
        }
        layout.addView(listView)

        chatAdapter = ChatAdapter()
        listView.adapter = chatAdapter

        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16, 12, 16, 12)
        }

        val input = EditText(this).apply {
            hint = "Ketik pesan"
            textSize = 16f
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            background = GradientDrawable().apply {
                cornerRadius = 45f
                setColor(0xFFFFFFFF.toInt())
                setStroke(1, 0xFFD0D0D0.toInt())
            }
            setPadding(24, 16, 24, 16)
        }
        inputBar.addView(input)

        val btnSend = Button(this).apply {
            text = "➤"
            textSize = 18f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(108, 108).apply { marginStart = 12 }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF075E54.toInt())
            }
        }
        btnSend.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isNotEmpty()) {
                input.setText("")
                sendChatMessage(text)
            }
        }
        inputBar.addView(btnSend)

        layout.addView(inputBar)
        contentContainer.addView(layout)

        if (!chatStarted) {
            chatStarted = true
            loadMessages()
        }
    }

    private fun now() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun nowDate() = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())

    private fun sendChatMessage(text: String) {
        val time = now()
        Thread {
            try {
                val url = URL("$BASE_URL/messages.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val json = JSONObject().apply {
                    put("sender", "$username ($phone)")
                    put("text", text)
                    put("time", time)
                }
                conn.outputStream.use { it.write(json.toString().toByteArray()) }
                conn.inputStream.close()
            } catch (e: Exception) {
                mainHandler.post {
                    Toast.makeText(this, "Gagal kirim: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun loadMessages() {
        Thread {
            while (true) {
                try {
                    val url = URL("$BASE_URL/messages.json")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    val reader = conn.inputStream.bufferedReader()
                    val body = reader.readText()
                    reader.close()

                    val parsed = mutableListOf<ChatMessage>()
                    if (body != "null" && body.isNotBlank()) {
                        val obj = JSONObject(body)
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val item = obj.getJSONObject(key)
                            val senderField = item.optString("sender")
                            val mine = senderField.startsWith(username)
                            parsed.add(
                                ChatMessage(
                                    text = item.optString("text"),
                                    sender = senderField,
                                    isMine = mine,
                                    time = item.optString("time")
                                )
                            )
                        }
                    }

                    mainHandler.post {
                        messages.clear()
                        messages.addAll(parsed)
                        chatAdapter.notifyDataSetChanged()
                    }
                } catch (_: Exception) { }
                Thread.sleep(2000)
            }
        }.start()
    }

    // ================= TAB STATUS / SW =================
    private fun showStatusTab() {
        contentContainer.removeAllViews()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            padding = 16
        }

        val btnAdd = Button(this).apply {
            text = "＋ Buat Status Baru"
            setBackgroundColor(0xFF075E54.toInt())
            setTextColor(Color.WHITE)
        }
        btnAdd.setOnClickListener { askStatusText() }
        layout.addView(btnAdd)

        val listView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setPadding(0, 16, 0, 0)
        }
        layout.addView(listView)

        contentContainer.addView(layout)
        loadStatuses(listView)
    }

    private fun askStatusText() {
        val edit = EditText(this).apply { hint = "Tulis status kamu..." }
        AlertDialog.Builder(this)
            .setTitle("Status / SW")
            .setView(edit)
            .setPositiveButton("Unggah") { _, _ ->
                val text = edit.text.toString().trim()
                if (text.isNotEmpty()) uploadStatus(text)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun uploadStatus(text: String) {
        Thread {
            try {
                val url = URL("$BASE_URL/status.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val json = JSONObject().apply {
                    put("sender", "$username ($phone)")
                    put("text", text)
                    put("time", nowDate())
                }
                conn.outputStream.use { it.write(json.toString().toByteArray()) }
                conn.inputStream.close()
                mainHandler.post {
                    Toast.makeText(this, "Status diunggah!", Toast.LENGTH_SHORT).show()
                    showStatusTab()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    Toast.makeText(this, "Gagal unggah: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun loadStatuses(listView: ListView) {
        Thread {
            try {
                val url = URL("$BASE_URL/status.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                val reader = conn.inputStream.bufferedReader()
                val body = reader.readText()
                reader.close()

                val items = mutableListOf<String>()
                if (body != "null" && body.isNotBlank()) {
                    val obj = JSONObject(body)
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = obj.getJSONObject(key)
                        items.add("${item.optString("sender")}\n${item.optString("text")}\n${item.optString("time")}")
                    }
                }

                mainHandler.post {
                    val adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_list_item_1,
                        items.ifEmpty { listOf("Belum ada status") }
                    )
                    listView.adapter = adapter
                }
            } catch (e: Exception) {
                mainHandler.post {
                    Toast.makeText(this, "Gagal memuat status", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    // ================= TAB PANGGILAN =================
    private fun showCallTab() {
        contentContainer.removeAllViews()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            padding = 32
        }

        layout.addView(TextView(this).apply {
            text = "📞"
            textSize = 60f
            gravity = Gravity.CENTER
        })

        layout.addView(TextView(this).apply {
            text = "Panggilan DewChat"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 8)
        })

        layout.addView(TextView(this).apply {
            text = "Hubungi pengguna lain lewat panggilan suara atau video."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
            setPadding(0, 0, 0, 24)
        })

        val btnVoice = Button(this).apply {
            text = "📞 Panggilan Suara"
            setBackgroundColor(0xFF075E54.toInt())
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 16 }
        }
        btnVoice.setOnClickListener { simulateCall("Panggilan Suara") }
        layout.addView(btnVoice)

        val btnVideo = Button(this).apply {
            text = "📹 Panggilan Video"
            setBackgroundColor(0xFF25D366.toInt())
            setTextColor(Color.WHITE)
        }
        btnVideo.setOnClickListener { simulateCall("Panggilan Video") }
        layout.addView(btnVideo)

        contentContainer.addView(layout)
    }

    private fun simulateCall(type: String) {
        val edit = EditText(this).apply { hint = "Nama yang dipanggil" }
        AlertDialog.Builder(this)
            .setTitle(type)
            .setMessage("Masukkan nama pengguna:")
            .setView(edit)
            .setPositiveButton("Panggil") { _, _ ->
                val target = edit.text.toString().trim().ifEmpty { "Pengguna" }
                showCallingScreen(type, target)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showCallingScreen(type: String, target: String) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF075E54.toInt())
            padding = 32
        }

        layout.addView(TextView(this).apply {
            text = target
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        })

        layout.addView(TextView(this).apply {
            text = "$type - Memanggil..."
            textSize = 16f
            setTextColor(0xFFB2DFDB.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 40)
        })

        val btnEnd = Button(this).apply {
            text = "Tolak / Akhiri"
            setBackgroundColor(Color.RED)
            setTextColor(Color.WHITE)
        }
        btnEnd.setOnClickListener { showCallTab() }
        layout.addView(btnEnd)

        contentContainer.removeAllViews()
        contentContainer.addView(layout)
    }

    // ================= TAB PROFIL =================
    private fun showProfileTab() {
        contentContainer.removeAllViews()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            padding = 32
        }

        val avatar = TextView(this).apply {
            text = username.substring(0, 1).uppercase()
            textSize = 40f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(140, 140)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF25D366.toInt())
            }
        }
        layout.addView(avatar)

        layout.addView(TextView(this).apply {
            text = username
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 16, 0, 4)
        })

        layout.addView(TextView(this).apply {
            text = "📱 $phone"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            setPadding(0, 0, 0, 8)
        })

        layout.addView(TextView(this).apply {
            text = bio
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, 0, 0, 24)
        })

        val btnEditName = Button(this).apply {
            text = "Ubah Nama"
            setBackgroundColor(0xFF075E54.toInt())
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
        }
        btnEditName.setOnClickListener { editUsername() }
        layout.addView(btnEditName)

        val btnEditPhone = Button(this).apply {
            text = "Ubah Nomor HP"
            setBackgroundColor(0xFF128C7E.toInt())
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
        }
        btnEditPhone.setOnClickListener { editPhone() }
        layout.addView(btnEditPhone)

        val btnEditBio = Button(this).apply {
            text = "Ubah Bio"
            setBackgroundColor(0xFF25D366.toInt())
            setTextColor(Color.WHITE)
        }
        btnEditBio.setOnClickListener { editBio() }
        layout.addView(btnEditBio)

        contentContainer.addView(layout)
    }

    private fun editUsername() {
        val edit = EditText(this).apply { setText(username) }
        AlertDialog.Builder(this)
            .setTitle("Ubah Nama")
            .setView(edit)
            .setPositiveButton("Simpan") { _, _ ->
                username = edit.text.toString().trim().ifEmpty { "Anonim" }
                showProfileTab()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun editPhone() {
        val edit = EditText(this).apply {
            setText(phone)
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        AlertDialog.Builder(this)
            .setTitle("Ubah Nomor HP")
            .setView(edit)
            .setPositiveButton("Simpan") { _, _ ->
                phone = edit.text.toString().trim().ifEmpty { "-" }
                showProfileTab()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun editBio() {
        val edit = EditText(this).apply { setText(bio) }
        AlertDialog.Builder(this)
            .setTitle("Ubah Bio")
            .setView(edit)
            .setPositiveButton("Simpan") { _, _ ->
                bio = edit.text.toString().trim().ifEmpty { "-" }
                showProfileTab()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    inner class ChatAdapter : BaseAdapter() {
        override fun getCount() = messages.size
        override fun getItem(position: Int) = messages[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val msg = messages[position]
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = if (msg.isMine) Gravity.END else Gravity.START
                setPadding(8, 4, 8, 4)
            }

            val bubble = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 14, 24, 10)
                background = GradientDrawable().apply {
                    cornerRadius = 28f
                    if (msg.isMine) setColor(0xFFDCF8C6.toInt())
                    else setColor(Color.WHITE)
                }
            }

            if (!msg.isMine) {
                bubble.addView(TextView(this@MainActivity).apply {
                    text = msg.sender
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(0xFF075E54.toInt())
                })
            }

            bubble.addView(TextView(this@MainActivity).apply {
                text = msg.text
                textSize = 16f
                setTextColor(Color.BLACK)
            })

            bubble.addView(TextView(this@MainActivity).apply {
                text = msg.time + if (msg.isMine) " ✓✓" else ""
                textSize = 11f
                gravity = Gravity.END
                setTextColor(if (msg.isMine) 0xFF667781.toInt() else Color.GRAY)
            })

            row.addView(bubble)
            return row
        }
    }
}
