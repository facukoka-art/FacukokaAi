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

  private fun distancia(a: String, b: String): Int {
    var fila = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
      val nueva = IntArray(b.length + 1)
      nueva[0] = i
      for (j in 1..b.length) {
        val costo = if (a[i - 1] == b[j - 1]) 0 else 1
        nueva[j] = minOf(nueva[j - 1] + 1, fila[j] + 1, fila[j - 1] + costo)
      }
      fila = nueva
    }
    return fila[b.length]
  }

  private fun parecido(palabras: List<String>, lista: String) = palabras.any { p ->
    lista.split(" ").any { c ->
      val margen = if (c.length >= 7) 2 else if (c.length >= 4) 1 else 0
      distancia(p, c) <= margen
    }
  }

  private fun actuar(r: String, t: String): String {
    val limpio = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD)
      .replace(Regex("\\p{Mn}+"), "")
    val w = limpio.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    val tema = parecido(w, "linterna luz flashlight foco")
    val off = parecido(w, "off apaga apagar apagame quita")
    val on = parecido(w, "on prende prender prendeme encende enciende encender activa")
    return when {
      tema && off -> { linterna(false); "Linterna apagada" }
      tema && on -> { linterna(true); "Linterna prendida 🔦" }
      else -> "No entendí 🤔"
    }
  }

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
