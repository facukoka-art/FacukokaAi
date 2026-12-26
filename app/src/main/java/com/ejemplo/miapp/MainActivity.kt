package com.ejemplo.miapp

import android.app.Activity
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.widget.*
import org.json.JSONObject

class MainActivity : Activity() {
  external fun preguntar(modelo: ByteArray, texto: String): ByteArray

  private fun linterna(encender: Boolean) {
    val cm = getSystemService(CameraManager::class.java)
    val id = cm.cameraIdList.first {
      cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }
    cm.setTorchMode(id, encender)
  }

  private fun actuar(r: String, t: String): String = try {
    val json = JSONObject(r)
    val conf = json.optDouble("confidence", 0.0)
    val accion = json.optJSONArray("function_calls")?.optJSONObject(0)?.optString("name")
    when {
      conf < 0.6 -> "No entendí 🤔 (confianza $conf)"
      accion != null && Regex("\\bon\\b|prend|encend").containsMatchIn(t.lowercase()) -> { linterna(true); "Linterna prendida 🔦 (confianza $conf)" }
      accion != null && Regex("\\boff\\b|apag").containsMatchIn(t.lowercase()) -> { linterna(false); "Linterna apagada (confianza $conf)" }
      else -> "No entendí 🤔"
    }
  } catch (e: Exception) { r }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    System.loadLibrary("puente")
    val caja = EditText(this).apply { hint = "turn on the flashlight" }
    val boton = Button(this).apply { text = "Enviar" }
    val salida = TextView(this).apply { textSize = 18f }
    setContentView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      fitsSystemWindows = true
      addView(caja); addView(boton); addView(salida)
    })
    boton.setOnClickListener {
      boton.isEnabled = false
      salida.text = "Pensando..."
      val texto = caja.text.toString()
      Thread {
        val r = String(preguntar(assets.open("needle3.cact").readBytes(), texto))
        runOnUiThread { salida.text = actuar(r, texto); boton.isEnabled = true }
      }.start()
    }
  }
}
