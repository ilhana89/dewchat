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

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var listView: ListView
    private lateinit var input: EditText
    private lateinit var adapter: ChatAdapter
    private var username = "Anonim"
    private val mainHandler = Handler(Looper.getMainLooper())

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
            setPadding(24, 24, 24, 24)
        }

        val avatar = TextView(this).apply {
            text = "D"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(96, 96).apply { marginEnd = 20 }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF25D366.toInt())
            }
        }
        header.addView(avatar)

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleBox.addView(TextView(this).apply {
            text = "DewChat"
            textSize = 18f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        })
        titleBox.addView(TextView(this).apply {
            text = "online"
            textSize = 12f
            setTextColor(0xFFB2DFDB.toInt())
        })
        header.addView(titleBox)

        header.addView(TextView(this).apply {
            text = "⋮"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        root.addView(header)

        listView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setPadding(16, 16, 16, 16)
            transcriptMode = ListView.TRANSCRIPT_MODE_NORMAL
            setBackgroundColor(0xFFECE5DD.toInt())
            divider = null
        }
        root.addView(listView)

        adapter = ChatAdapter()
        listView.adapter = adapter

        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16, 12, 16, 12)
        }

        inputBar.addView(TextView(this).apply {
            text = "😊"
            textSize = 22f
            setPadding(0, 0, 12, 0)
        })

        input = EditText(this).apply {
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
        btnSend.setOnClickListener { sendMessage() }
        inputBar.addView(btnSend)

        root.addView(inputBar)
        setContentView(root)

        askUsername()
    }

    private fun askUsername() {
        val edit = EditText(this).apply { hint = "Nama kamu" }
        AlertDialog.Builder(this)
            .setTitle("Masuk DewChat")
            .setMessage("Masukkan nama kamu:")
            .setView(edit)
            .setCancelable(false)
            .setPositiveButton("Masuk") { _, _ ->
                username = edit.text.toString().trim().ifEmpty { "Anonim" }
                loadMessages()
            }
            .show()
    }

    private fun now() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun sendMessage() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")

        val time = now()
        Thread {
            try {
                val url = URL("$BASE_URL/messages.json")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val json = JSONObject().apply {
                    put("sender", username)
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
                            parsed.add(
                                ChatMessage(
                                    text = item.optString("text"),
                                    sender = item.optString("sender"),
                                    isMine = item.optString("sender") == username,
                                    time = item.optString("time")
                                )
                            )
                        }
                    }

                    mainHandler.post {
                        messages.clear()
                        messages.addAll(parsed)
                        adapter.notifyDataSetChanged()
                        if (messages.isNotEmpty()) {
                            listView.setSelection(adapter.count - 1)
                        }
                    }
                } catch (e: Exception) {
                    mainHandler.post {
                        Toast.makeText(this, "Gagal memuat: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                Thread.sleep(2000)
            }
        }.start()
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
                    if (msg.isMine) {
                        setColor(0xFFDCF8C6.toInt())
                    } else {
                        setColor(Color.WHITE)
                    }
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

            val tvMsg = TextView(this@MainActivity).apply {
                text = msg.text
                textSize = 16f
                setTextColor(Color.BLACK)
            }
            bubble.addView(tvMsg)

            val tvTime = TextView(this@MainActivity).apply {
                text = msg.time + if (msg.isMine) " ✓✓" else ""
                textSize = 11f
                gravity = Gravity.END
                setTextColor(if (msg.isMine) 0xFF667781.toInt() else Color.GRAY)
            }
            bubble.addView(tvTime)

            row.addView(bubble)
            return row
        }
    }
}
