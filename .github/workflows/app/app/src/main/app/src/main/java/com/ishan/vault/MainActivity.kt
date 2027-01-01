package com.ishan.vault

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private val defaultToken = "9129973113:AAFqT8zZ_t7x5XhM29VkN8KIWh33X-8mbnI"
    private val defaultChannel = "-1005893681949"
    private val pickRequestCode = 1001

    private var tokenInput: EditText? = null
    private var channelInput: EditText? = null
    private var statusText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            val scroll = ScrollView(this).apply {
                setBackgroundColor(Color.parseColor("#0D0D0D"))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(44, 72, 44, 44)
            }

            val title = TextView(this).apply {
                text = "QIZ STORAGE FIX"
                textSize = 23f
                setTextColor(Color.parseColor("#FF2A2A"))
            }

            val sub = TextView(this).apply {
                text = "Powered By Ishan sandeepa"
                textSize = 12f
                setTextColor(Color.parseColor("#999999"))
                setPadding(0, 6, 0, 24)
            }

            val tokenBox = EditText(this).apply {
                hint = "Bot Token"
                setText(defaultToken)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
            }
            tokenInput = tokenBox

            val channelBox = EditText(this).apply {
                hint = "Channel ID"
                setText(defaultChannel)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
            }
            channelInput = channelBox

            val pickBtn = Button(this).apply {
                text = "Pick & Upload File"
                setBackgroundColor(Color.parseColor("#B71C1C"))
                setTextColor(Color.WHITE)
                setOnClickListener { openPicker() }
            }

            val status = TextView(this).apply {
                text = "Ready (Zero-Setup)"
                textSize = 15f
                setTextColor(Color.LTGRAY)
                setPadding(0, 28, 0, 0)
            }
            statusText = status

            root.addView(title)
            root.addView(sub)
            root.addView(tokenBox)
            root.addView(channelBox)
            root.addView(pickBtn)
            root.addView(status)

            scroll.addView(root)
            setContentView(scroll)
        } catch (t: Throwable) {
            showFallback(t)
        }
    }

    private fun openPicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(intent, "Select File"), pickRequestCode)
        } catch (t: Throwable) {
            statusText?.text = "Picker error: ${t.message}"
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickRequestCode && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data ?: return
            uploadUri(uri)
        }
    }

    private fun uploadUri(uri: Uri) {
        val token = tokenInput?.text?.toString()?.trim().orEmpty()
        val chatId = channelInput?.text?.toString()?.trim().orEmpty()
        if (token.isEmpty() || chatId.isEmpty()) {
            statusText?.text = "Token / Channel ID missing"
            return
        }

        statusText?.text = "Uploading..."
        Thread {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null) {
                    runOnUiThread { statusText?.text = "Cannot read file" }
                    return@Thread
                }

                val fileName = "qiz_${System.currentTimeMillis()}.bin"
                val boundary = "----QizBoundary${System.currentTimeMillis()}"
                val url = URL("https://api.telegram.org/bot$token/sendDocument")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }

                DataOutputStream(conn.outputStream).use { out ->
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n$chatId\r\n")
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"document\"; filename=\"$fileName\"\r\n")
                    out.writeBytes("Content-Type: application/octet-stream\r\n\r\n")
                    out.write(bytes)
                    out.writeBytes("\r\n--$boundary--\r\n")
                    out.flush()
                }

                val code = conn.responseCode
                conn.disconnect()

                runOnUiThread {
                    statusText?.text = if (code in 200..299) "Uploaded: $fileName" else "Failed (HTTP $code)"
                }
            } catch (t: Throwable) {
                runOnUiThread { statusText?.text = "Error: ${t.message}" }
            }
        }.start()
    }

    private fun showFallback(t: Throwable) {
        val tv = TextView(this).apply {
            text = "Startup error:\n${t.javaClass.simpleName}: ${t.message}"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.BLACK)
            setPadding(36, 60, 36, 36)
        }
        setContentView(tv)
    }
}
