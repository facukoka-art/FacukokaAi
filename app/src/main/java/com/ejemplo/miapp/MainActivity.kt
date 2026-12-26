package com.ejemplo.miapp

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
  private lateinit var chat: LinearLayout
  private lateinit var scroll: ScrollView
  private lateinit var caja: EditText
  private val prefs by lazy { getSharedPreferences("chats", 0) }
  private var msgs = JSONArray()
  private var clave = ""

  private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
  private fun color(c: String) = Color.parseColor(c)
  private fun fondo(c: String, radio: Int = 24) = GradientDrawable().apply {
    setColor(color(c)); cornerRadius = dp(radio).toFloat()
  }
  private fun texto(t: String, tam: Float, c: String = "#FFFFFF") = TextView(this).apply {
    text = t; textSize = tam; setTextColor(color(c))
  }
  private fun redondo(t: String, c: String, accion: () -> Unit) = texto(t, 20f).apply {
    gravity = Gravity.CENTER; background = fondo(c)
    layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
    setOnClickListener { accion() }
    setOnTouchListener { boton, e ->
      val escala = if (e.action == android.view.MotionEvent.ACTION_DOWN ||
        e.action == android.view.MotionEvent.ACTION_MOVE) 0.9f else 1f
      boton.animate().scaleX(escala).scaleY(escala).setDuration(90).start()
      false
    }
  }

  private fun saludo(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val hora = when (h) {
      in 6..11 -> "Buen día ☀️"
      in 12..19 -> "Buenas tardes"
      else -> "¿Charla nocturna? 🌙"
    }
    return listOf(hora, "¿Qué hacemos hoy?", "¿Prendemos algo? 🔦",
      "Acá estoy, Facu", "¿En qué te ayudo?").random()
  }

  private fun bienvenida() {
    chat.alpha = 0f
    chat.animate().alpha(1f).setDuration(350).start()
    chat.gravity = Gravity.CENTER
    chat.addView(texto("🌵", 56f).apply { gravity = Gravity.CENTER })
    chat.addView(texto(saludo(), 26f).apply {
      gravity = Gravity.CENTER; typeface = Typeface.SERIF
      setPadding(0, dp(12), 0, dp(28))
    })
    listOf("🔦 Prendé la linterna", "🌑 Apagá la linterna").forEach { s ->
      chat.addView(texto(s, 16f).apply {
        background = fondo("#0A1A3F"); setPadding(dp(20), dp(14), dp(20), dp(14))
        setOnClickListener { enviar(s.drop(3)) }
      }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(10) })
    }
  }

  private fun pintar(t: String, mia: Boolean) {
    val v = texto(t, 17f).apply {
      background = fondo(if (mia) "#0B2A6B" else "#111318")
      setPadding(dp(16), dp(12), dp(16), dp(12))
    }
    chat.addView(v, LinearLayout.LayoutParams(-2, -2).apply {
      gravity = if (mia) Gravity.END else Gravity.START
      topMargin = dp(10)
    })
    if (!mia) {
      val fila = LinearLayout(this)
      fun chico(icono: String, accion: () -> Unit) = texto(icono, 13f).apply {
        setPadding(dp(10), dp(6), dp(10), dp(6))
        setOnClickListener { accion() }
        fila.addView(this)
      }
      chico("🔊") {
        if (voz?.isSpeaking == true) voz?.stop()
        else voz?.speak(t, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "r")
      }
      chico("📋") {
        getSystemService(android.content.ClipboardManager::class.java)
          .setPrimaryClip(android.content.ClipData.newPlainText("mensaje", t))
        Toast.makeText(this, "Copiado", Toast.LENGTH_SHORT).show()
      }
      chat.addView(fila, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.START })
    }
    v.alpha = 0f
    v.translationY = dp(16).toFloat()
    v.animate().alpha(1f).translationY(0f).setDuration(220).start()
    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
  }

  private fun guardar(t: String, mia: Boolean) {
    pintar(t, mia)
    msgs.put(JSONObject().put("t", t).put("mia", mia))
    prefs.edit().putString(clave, msgs.toString()).apply()
  }

  private fun nuevo() {
    chat.removeAllViews()
    msgs = JSONArray()
    clave = "c_" + System.currentTimeMillis()
    bienvenida()
  }

  private fun abrir(c: String) {
    chat.removeAllViews(); chat.gravity = Gravity.TOP
    clave = c
    msgs = JSONArray(prefs.getString(c, "[]"))
    for (i in 0 until msgs.length()) {
      val m = msgs.getJSONObject(i)
      pintar(m.getString("t"), m.getBoolean("mia"))
    }
  }

  private fun panelLateral(titulo: String, llenar: (LinearLayout, android.app.Dialog) -> Unit) {
    val d = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
    val lista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val panel = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; background = fondo("#07101F").apply { val r = dp(28).toFloat(); cornerRadii = floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f) }; isClickable = true
      setPadding(dp(16), dp(48), dp(16), dp(16))
      addView(texto(titulo, 22f, "#5B8CFF").apply { setPadding(dp(8), 0, 0, dp(16)) })
      addView(ScrollView(context).apply { addView(lista) })
    }
    llenar(lista, d)
    val ancho = (resources.displayMetrics.widthPixels * 0.8).toInt()
    d.setContentView(FrameLayout(this).apply {
      setBackgroundColor(color("#B3000000"))
      setOnClickListener { d.dismiss() }
      addView(panel, FrameLayout.LayoutParams(ancho, -1))
    })
    panel.translationX = -ancho.toFloat()
    d.show()
    panel.animate().translationX(0f).setDuration(220).start()
  }

  private fun item(t: String) = texto(t, 16f).apply {
    background = fondo("#0F1B36", 16); maxLines = 1
    ellipsize = android.text.TextUtils.TruncateAt.END
    setPadding(dp(16), dp(14), dp(16), dp(14))
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
  }

  private fun historial() = panelLateral("🌵 FacukokaAi") { lista, d ->
    lista.addView(item("＋  Nuevo chat").apply {
      background = fondo("#2563EB", 16); gravity = Gravity.CENTER
      setOnClickListener { d.dismiss(); nuevo() }
    })
    lista.addView(texto("Tus chats", 13f, "#7C8496").apply { setPadding(dp(8), dp(12), 0, dp(10)) })
    val claves = prefs.all.keys.filter { it.startsWith("c_") }.sortedDescending()
    if (claves.isEmpty()) lista.addView(item("Sin chats todavía"))
    claves.forEach { c ->
      val t = JSONArray(prefs.getString(c, "[]")).optJSONObject(0)?.optString("t") ?: "Chat"
      val fecha = java.text.SimpleDateFormat("dd/MM  HH:mm")
        .format(java.util.Date(c.removePrefix("c_").toLong()))
      lista.addView(item("").apply {
        val titulo = if (t.length > 24) t.take(24) + "…" else t
        val s = android.text.SpannableString("💬  $titulo\n$fecha")
        val desde = s.length - fecha.length
        s.setSpan(android.text.style.RelativeSizeSpan(0.75f), desde, s.length, 0)
        s.setSpan(android.text.style.ForegroundColorSpan(color("#7C8496")), desde, s.length, 0)
        maxLines = 2; text = s
        if (c == clave) background = fondo("#1B2F5E", 16)
        setOnClickListener { d.dismiss(); abrir(c) }
        setOnLongClickListener {
          prefs.edit().remove(c).apply()
          visibility = View.GONE
          if (c == clave) nuevo()
          true
        }
      })
    }
  }

  private fun acciones() = panelLateral("Acciones") { lista, d ->
    lista.addView(item("🧠 Importar Gemma").apply { setOnClickListener {
      d.dismiss()
      startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2)
    } })
    listOf("Prendé la linterna", "Apagá la linterna", "Qué hora es", "Cuánta batería tengo").forEach { a ->
      lista.addView(item(a).apply { setOnClickListener { d.dismiss(); enviar(a) } })
    }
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

  private fun comando(w: List<String>, limpio: String): String? {
    val cuenta = Regex("(\\d+(?:[.,]\\d+)?)\\s*(\\+|-|\\*|x|/|por|mas|menos|dividido por|dividido entre|dividido|entre)\\s*(\\d+(?:[.,]\\d+)?)").find(limpio)
    if (cuenta != null) {
      val (x, op, y) = cuenta.destructured
      val a = x.replace(",", ".").toDouble()
      val b = y.replace(",", ".").toDouble()
      val res = when (op) {
        "+", "mas" -> a + b
        "-", "menos" -> a - b
        "*", "x", "por" -> a * b
        else -> if (b == 0.0) return "No se puede dividir por cero 🤯" else a / b
      }
      val lindo = java.text.DecimalFormat("#.####").format(res)
      return "Da $lindo 🧮"
    }
    if (parecido(w, "alarma despertame despiertame despertador")) {
      val m = Regex("(\\d{1,2})(?:[:. h](\\d{2}))?").find(limpio)
        ?: return "Decime la hora con números, por ejemplo: despertame a las 7"
      var h = m.groupValues[1].toInt()
      val min = m.groupValues[2].toIntOrNull() ?: 0
      if (h < 12 && Regex("tarde|noche|pm").containsMatchIn(limpio)) h += 12
      if (h > 23 || min > 59) return "Esa hora no existe 🤔"
      return try {
        startActivity(Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
          .putExtra(android.provider.AlarmClock.EXTRA_HOUR, h)
          .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, min)
          .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true))
        "Pedí la alarma para las %d:%02d ⏰ Revisala en tu reloj".format(h, min)
      } catch (e: Exception) { "No pude crear la alarma" }
    }
    if (parecido(w, "bateria pila")) {
      val b = getSystemService(android.os.BatteryManager::class.java)
      return "Tenés ${b.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)}% de batería 🔋"
    }
    if ("hora" in w || "ora" in w) {
      return "Son las " + java.text.SimpleDateFormat("HH:mm").format(java.util.Date()) + " 🕒"
    }
    val i = w.indexOfFirst { parecido(listOf(it), "abri abre abrir abrime") }
    if (i >= 0) {
      val pedido = w.drop(i + 1).filter { it !in listOf("la", "el", "app", "de") }.joinToString("")
      if (pedido.isEmpty()) return "¿Qué app abro?"
      val apps = packageManager.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
      fun nombre(a: android.content.pm.ResolveInfo) =
        a.loadLabel(packageManager).toString().lowercase().replace(Regex("[^a-z]"), "")
      val mejor = apps.minByOrNull { distancia(pedido, nombre(it)) } ?: return "No encontré apps"
      if (distancia(pedido, nombre(mejor)) > if (pedido.length >= 6) 2 else 1) return "No encontré esa app"
      val abrirApp = packageManager.getLaunchIntentForPackage(mejor.activityInfo.packageName)
        ?: return "No pude abrirla"
      startActivity(abrirApp)
      return "Abriendo ${mejor.loadLabel(packageManager)} 🚀"
    }
    return null
  }

  private fun responder(t: String): String {
    val limpio = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD)
      .replace(Regex("\\p{Mn}+"), "")
    val w = limpio.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    comando(w, limpio)?.let { return it }
    val tema = parecido(w, "linterna luz flashlight foco") || limpio.trim() in listOf("apaga", "apagar", "prende", "prender")
    return when {
      tema && parecido(w, "off apaga apagar apagame") -> { linterna(false); "Linterna apagada" }
      tema && parecido(w, "on prende prender prendeme encende enciende encender") -> {
        linterna(true); "Linterna prendida 🔦"
      }
      parecido(w, "hola buenas") -> listOf("¡Hola! 🌵", "¡Buenas! ¿Qué hacemos?", "¡Holaa!").random()
      else -> "__cactus__"
    }
  }

  private var voz: android.speech.tts.TextToSpeech? = null
  private val atajos by lazy { getSharedPreferences("atajos", 0) }

  private fun procesar(t: String): String {
    if ("=" in t) {
      val a = t.substringBefore("=").trim().lowercase()
      val b = t.substringAfter("=").trim()
      if (a.isEmpty() || b.isEmpty()) return "Usá: atajo = pedido"
      atajos.edit().putString(a, b).apply()
      return "Aprendido: $a significa $b 🧠"
    }
    return responder(atajos.getString(t.trim().lowercase(), null) ?: t)
  }

  override fun onDestroy() {
    voz?.shutdown()
    super.onDestroy()
  }

  external fun preguntar(modelo: ByteArray, texto: String): ByteArray

  private val modeloCactus by lazy {
    System.loadLibrary("puente")
    assets.open("needle3.cact").readBytes()
  }

  private fun contestar(m: String) {
    guardar(m, false)
    if (false) voz?.speak(m, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "r")
  }

  private fun confirmar(encender: Boolean) {
    val d = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
    fun opcion(t: String, c: String, accion: () -> Unit) = texto(t, 16f).apply {
      gravity = Gravity.CENTER; background = fondo(c)
      setPadding(0, dp(14), 0, dp(14))
      setOnClickListener { d.dismiss(); accion() }
    }
    val tarjeta = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; background = fondo("#0A1330", 30); isClickable = true
      setPadding(dp(20), dp(24), dp(20), dp(20))
      addView(texto("🔦", 36f).apply { gravity = Gravity.CENTER })
      addView(texto(if (encender) "¿Prendo la linterna?" else "¿Apago la linterna?", 20f).apply {
        gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(20))
      })
      addView(LinearLayout(context).apply {
        addView(opcion("No", "#1A1D24") { contestar("Dale, no hago nada") },
          LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(10) })
        addView(opcion("Sí", "#2563EB") {
          linterna(encender)
          contestar(if (encender) "Linterna prendida 🔦" else "Linterna apagada")
        }, LinearLayout.LayoutParams(0, -2, 1f))
      })
    }
    d.setContentView(FrameLayout(this).apply {
      setBackgroundColor(color("#B3000000"))
      setPadding(dp(14), dp(14), dp(14), dp(24))
      addView(tarjeta, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
    })
    tarjeta.translationY = dp(300).toFloat()
    d.show()
    tarjeta.animate().translationY(0f).setDuration(220).start()
  }

  private var motor: com.google.ai.edge.litertlm.Engine? = null
  private val candado = Any()
  private val archivoGemma by lazy { java.io.File(filesDir, "gemma.litertlm") }

  private fun importar(uri: android.net.Uri) {
    val carga = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
    carga.setCancelable(false)
    val tarjeta = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; background = fondo("#0A1330", 30)
      setPadding(dp(24), dp(24), dp(24), dp(24))
      addView(texto("🧠", 40f).apply { gravity = Gravity.CENTER })
      addView(texto("Importando Gemma…", 20f).apply {
        gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(16))
      })
      addView(ProgressBar(context))
      addView(texto("No cierres la app", 13f, "#7C8496").apply {
        gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0)
      })
    }
    carga.setContentView(FrameLayout(this).apply {
      setBackgroundColor(color("#CC000000")); setPadding(dp(32), 0, dp(32), 0)
      addView(tarjeta, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
    })
    carga.show()
    Thread {
      val m = try {
        val temp = java.io.File(filesDir, "gemma.tmp")
        contentResolver.openInputStream(uri)!!.use { entra ->
          temp.outputStream().use { entra.copyTo(it) }
        }
        check(temp.length() > 100_000_000) { "ese archivo no parece el modelo" }
        check(temp.renameTo(archivoGemma)) { "no pude guardarlo" }
        "¡Gemma lista! 🧠 Ya podés charlar"
      } catch (e: Throwable) { "No pude importar: ${e.message}" }
      runOnUiThread { carga.dismiss(); contestar(m) }
    }.start()
  }

  private fun conversarGemma(t: String) {
    if (!archivoGemma.exists()) {
      contestar("Para charlar, tocá + y después Importar Gemma 🧠")
      return
    }
    val datos = getSharedPreferences("datos", 0)
    val guardados = datos.getStringSet("lista", emptySet())!!.toMutableSet()
    val bajo = t.lowercase().trim()
    if (bajo.startsWith("mi ") || bajo.startsWith("record")) {
      guardados.add(t.trim())
      datos.edit().putStringSet("lista", guardados).apply()
    }
    val previos = (maxOf(0, msgs.length() - 7) until msgs.length() - 1).joinToString("\n") {
      val m = msgs.getJSONObject(it)
      (if (m.getBoolean("mia")) "Usuario: " else "Vos: ") + m.getString("t").take(200)
    }
    val contexto = "Sos FacukokaAi, un asistente amable. Respondé en español, corto y claro.\n" +
      "Datos que te contó el usuario (usalos si preguntan):\n" + guardados.joinToString("\n") +
      "\nConversación reciente:\n" + previos
    val chatActual = clave
    val espera = texto("● ● ●", 14f, "#5B8CFF").apply {
      background = fondo("#111318"); setPadding(dp(18), dp(12), dp(18), dp(12))
      layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(10) }
    }
    chat.addView(espera)
    espera.startAnimation(android.view.animation.AlphaAnimation(1f, 0.25f).apply {
      duration = 600; repeatCount = -1; repeatMode = android.view.animation.Animation.REVERSE
    })
    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    Thread {
      val r = try {
        synchronized(candado) {
          val e = motor ?: com.google.ai.edge.litertlm.Engine(
            com.google.ai.edge.litertlm.EngineConfig(
              modelPath = archivoGemma.path,
              backend = com.google.ai.edge.litertlm.Backend.CPU(),
              cacheDir = cacheDir.path)
          ).also { it.initialize(); motor = it }
          e.createConversation(com.google.ai.edge.litertlm.ConversationConfig(
            systemInstruction = com.google.ai.edge.litertlm.Contents.of(contexto))
          ).use { it.sendMessage(t).toString().trim() }
        }
      } catch (e: Throwable) { "Gemma falló: ${e.message}" }
      runOnUiThread {
        chat.removeView(espera)
        if (clave == chatActual && !isFinishing) contestar(r)
      }
    }.start()
  }

  private fun consultarCactus(t: String) {
    val chatActual = clave
    Thread {
      val accion = try {
        val json = synchronized(this) { JSONObject(String(preguntar(modeloCactus, t))) }
        if (json.optDouble("confidence", 0.0) < 0.6) null
        else json.optJSONArray("function_calls")?.optJSONObject(0)?.optString("name")
      } catch (e: Throwable) { null }
      runOnUiThread {
        if (clave != chatActual || isFinishing) return@runOnUiThread
        if (accion == null || !accion.contains("flashlight")) {
          conversarGemma(t)
        } else {
          val encender = !accion.contains("off")
          confirmar(encender)
        }
      }
    }.start()
  }

  private fun enviar(t: String) {
    if (t.isBlank()) return
    if (msgs.length() == 0) { chat.removeAllViews(); chat.gravity = Gravity.TOP }
    guardar(t, true)
    caja.setText("")
    val r = procesar(t)
    if (r == "__cactus__") { consultarCactus(t); return }
    guardar(r, false)
    if (false) voz?.speak(r, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "r")
  }

  private fun dictar() {
    try {
      startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
      }, 1)
    } catch (e: Exception) { Toast.makeText(this, "Sin dictado disponible", Toast.LENGTH_SHORT).show() }
  }

  override fun onActivityResult(req: Int, res: Int, data: Intent?) {
    super.onActivityResult(req, res, data)
    if (req == 2 && res == RESULT_OK) { data?.data?.let { importar(it) }; return }
    if (req == 1 && res == RESULT_OK) {
      enviar(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: "")
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    setTheme(android.R.style.Theme_Material_NoActionBar)
    super.onCreate(savedInstanceState)
    voz = android.speech.tts.TextToSpeech(this) { s ->
      if (s == android.speech.tts.TextToSpeech.SUCCESS) voz?.language = java.util.Locale("es", "ES")
    }
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    window.statusBarColor = Color.BLACK
    window.navigationBarColor = Color.BLACK

    chat = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    scroll = ScrollView(this).apply { isFillViewport = true; addView(chat) }
    caja = EditText(this).apply {
      hint = "Preguntá a FacukokaAi"; background = null; maxLines = 4
      setTextColor(Color.WHITE); setHintTextColor(color("#8B95AD"))
    }

    val arriba = LinearLayout(this).apply {
      gravity = Gravity.CENTER_VERTICAL
      addView(redondo("☰", "#111318") { historial() })
      addView(texto("FacukokaAi", 20f, "#5B8CFF").apply { gravity = Gravity.CENTER },
        LinearLayout.LayoutParams(0, -2, 1f))
      addView(redondo("✎", "#111318") { nuevo() })
    }
    val botones = LinearLayout(this).apply {
      gravity = Gravity.CENTER_VERTICAL
      addView(redondo("+", "#14264F") { acciones() })
      addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
      addView(redondo("🎤", "#14264F") { dictar() })
      addView(View(context), LinearLayout.LayoutParams(dp(10), 1))
      addView(redondo("➤", "#2563EB") { enviar(caja.text.toString()) })
    }
    val capsula = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; background = fondo("#0A1330", 30)
      setPadding(dp(12), dp(8), dp(12), dp(12))
      addView(caja, LinearLayout.LayoutParams(-1, -2))
      addView(botones)
    }

    setContentView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.BLACK); fitsSystemWindows = true
      setPadding(dp(14), dp(14), dp(14), dp(14))
      addView(arriba)
      addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
      addView(capsula, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    })
    nuevo()
  }
}
