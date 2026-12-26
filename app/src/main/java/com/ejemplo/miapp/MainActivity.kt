package com.ejemplo.miapp

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
  private lateinit var chat: LinearLayout
  private lateinit var scroll: ScrollView
  private lateinit var caja: EditText

  private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
  private fun color(c: String) = Color.parseColor(c)
  private fun fondo(c: String) = GradientDrawable().apply {
    setColor(color(c)); cornerRadius = dp(22).toFloat()
  }

  private fun boton(t: String, c: String, accion: () -> Unit) = TextView(this).apply {
    text = t; textSize = 16f; gravity = Gravity.CENTER
    setTextColor(Color.WHITE); background = fondo(c)
    setPadding(dp(16), dp(12), dp(16), dp(12))
    setOnClickListener { accion() }
  }

  private fun burbuja(t: String, mia: Boolean) {
    val v = TextView(this).apply {
      text = t; textSize = 17f; setTextColor(Color.WHITE)
      background = fondo(if (mia) "#0B2A6B" else "#111318")
      setPadding(dp(16), dp(12), dp(16), dp(12))
    }
    chat.addView(v, LinearLayout.LayoutParams(-2, -2).apply {
      gravity = if (mia) Gravity.END else Gravity.START
      topMargin = dp(10)
    })
    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
  }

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

  private fun parecido(w: List<String>, lista: String) = w.any { p ->
    lista.split(" ").any { c ->
      distancia(p, c) <= if (c.length >= 7) 2 else if (c.length >= 4) 1 else 0
    }
  }

  private fun responder(t: String): String {
    val limpio = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD)
      .replace(Regex("\\p{Mn}+"), "")
    val w = limpio.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    val tema = parecido(w, "linterna luz flashlight foco")
    return when {
      tema && parecido(w, "off apaga apagar apagame") -> { linterna(false); "Linterna apagada" }
      tema && parecido(w, "on prende prender prendeme encende enciende encender") -> {
        linterna(true); "Linterna prendida 🔦"
      }
      parecido(w, "hola buenas") -> "¡Hola! Puedo prender o apagar la linterna."
      else -> "Todavía no sé hacer eso 🤔"
    }
  }

  private fun enviar(t: String) {
    if (t.isBlank()) return
    burbuja(t, true)
    caja.setText("")
    burbuja(responder(t), false)
  }

  private fun dictar() {
    try {
      startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
      }, 1)
    } catch (e: Exception) { burbuja("Tu celu no tiene dictado disponible", false) }
  }

  override fun onActivityResult(req: Int, res: Int, data: Intent?) {
    super.onActivityResult(req, res, data)
    if (req == 1 && res == RESULT_OK) {
      enviar(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: "")
    }
  }

  private fun saludo() = burbuja("¿En qué te ayudo? 🌵", false)

  override fun onCreate(savedInstanceState: Bundle?) {
    setTheme(android.R.style.Theme_Material_NoActionBar)
    super.onCreate(savedInstanceState)
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    window.statusBarColor = Color.BLACK
    window.navigationBarColor = Color.BLACK

    chat = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    scroll = ScrollView(this).apply { addView(chat) }
    caja = EditText(this).apply {
      hint = "Escribí un mensaje"; background = fondo("#111318")
      setTextColor(Color.WHITE); setHintTextColor(color("#7C8496"))
      setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    val arriba = LinearLayout(this).apply {
      gravity = Gravity.CENTER_VERTICAL
      addView(TextView(context).apply {
        text = "FacukokaAi"; textSize = 22f; setTextColor(color("#5B8CFF"))
      }, LinearLayout.LayoutParams(0, -2, 1f))
      addView(boton("Nuevo chat", "#111318") { chat.removeAllViews(); saludo() })
    }
    val rapidos = LinearLayout(this).apply {
      addView(boton("🔦 Prender", "#0B2A6B") { enviar("prende la linterna") })
      addView(boton("Apagar", "#111318") { enviar("apaga la linterna") },
        LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
    }
    val abajo = LinearLayout(this).apply {
      gravity = Gravity.CENTER_VERTICAL
      addView(boton("🎤", "#111318") { dictar() })
      addView(caja, LinearLayout.LayoutParams(0, -2, 1f).apply {
        marginStart = dp(8); marginEnd = dp(8)
      })
      addView(boton("➤", "#1E4FD8") { enviar(caja.text.toString()) })
    }

    setContentView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.BLACK); fitsSystemWindows = true
      setPadding(dp(14), dp(14), dp(14), dp(14))
      addView(arriba)
      addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
      addView(rapidos, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
      addView(abajo)
    })
    saludo()
  }
}
