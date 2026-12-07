package com.elwizzard.pixelbot

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.io.FileOutputStream

class CustomPetActivity : Activity() {

    private var rawPickedBitmap: Bitmap? = null
    private var processedBitmap: Bitmap? = null
    private var removeBg = true
    private var addOutline = true
    private val handler = Handler(Looper.getMainLooper())
    private var animStep = 0

    private lateinit var previewImg: ImageView
    private lateinit var nameInput: EditText

    private val previewBounce = object : Runnable {
        override fun run() {
            val bmp = processedBitmap
            if (bmp != null) {
                animStep = (animStep + 1) % 6
                val dy = when (animStep) {
                    1 -> 6f
                    5 -> -18f
                    else -> 0f
                }
                val sx = if (animStep == 1) 1.05f else 1.0f
                val sy = if (animStep == 1) 0.93f else 1.0f
                previewImg.translationY = dy
                previewImg.scaleX = sx
                previewImg.scaleY = sy
            }
            handler.postDelayed(this, 220L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_pet)

        previewImg = findViewById(R.id.custom_preview_img)
        nameInput = findViewById(R.id.input_custom_pet_name)
        nameInput.setText(WidgetPrefs.getCustomPetName(this))

        if (WidgetPrefs.hasCustomPet(this)) {
            processedBitmap = SpriteComposer.loadCustomPetBitmap(this)
            processedBitmap?.let { previewImg.setImageBitmap(it) }
        }

        findViewById<View>(R.id.btn_custom_back).setOnClickListener { finish() }

        findViewById<View>(R.id.btn_pick_gallery_img).setOnClickListener {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            @Suppress("DEPRECATION")
            startActivityForResult(pick, REQ_PICK_IMAGE)
        }

        findViewById<View>(R.id.btn_toggle_rm_bg).setOnClickListener {
            removeBg = !removeBg
            reprocess()
            refreshButtons()
        }

        findViewById<View>(R.id.btn_toggle_outline).setOnClickListener {
            addOutline = !addOutline
            reprocess()
            refreshButtons()
        }

        findViewById<View>(R.id.btn_save_custom_pet).setOnClickListener {
            val bmp = processedBitmap
            if (bmp == null) {
                Toast.makeText(this, "Primero elige una imagen de tu galería", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            try {
                FileOutputStream(WidgetPrefs.customPetFile(this)).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                WidgetPrefs.setCustomPetName(this, nameInput.text.toString())
                WidgetRenderHelper.updateAllActiveWidgets(this)
                Toast.makeText(this, "¡Mascota guardada! Ahora elige \"🎨 Propia\" en cualquier widget.", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "No se pudo guardar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        refreshButtons()
    }

    override fun onResume() {
        super.onResume()
        handler.post(previewBounce)
    }

    override fun onPause() {
        handler.removeCallbacks(previewBounce)
        super.onPause()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openInputStream(uri)?.use { stream ->
                    rawPickedBitmap = BitmapFactory.decodeStream(stream)
                }
                reprocess()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al abrir imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun reprocess() {
        val raw = rawPickedBitmap ?: return
        processedBitmap = SpriteComposer.processGalleryImage(raw, removeBg, addOutline)
        previewImg.setImageBitmap(processedBitmap)
        findViewById<TextView>(R.id.custom_preview_hint).text =
            "¡Vista previa animada lista! Pulsa Guardar para usarla en tus widgets."
    }

    private fun refreshButtons() {
        findViewById<TextView>(R.id.btn_toggle_rm_bg).text = if (removeBg) "Quitar fondo: SÍ" else "Quitar fondo: NO"
        findViewById<View>(R.id.btn_toggle_rm_bg).setBackgroundResource(if (removeBg) R.drawable.bg_pill_selected else R.drawable.bg_pill_idle)

        findViewById<TextView>(R.id.btn_toggle_outline).text = if (addOutline) "Contorno blanco: SÍ" else "Contorno blanco: NO"
        findViewById<View>(R.id.btn_toggle_outline).setBackgroundResource(if (addOutline) R.drawable.bg_pill_selected else R.drawable.bg_pill_idle)
    }

    companion object {
        private const val REQ_PICK_IMAGE = 1044
    }
}
