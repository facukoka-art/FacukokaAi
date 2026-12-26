package com.ejemplo.miapp

import android.app.Activity
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
  external fun preguntar(modelo: ByteArray, texto: String): ByteArray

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
        runOnUiThread { salida.text = r; boton.isEnabled = true }
      }.start()
    }
  }
}
