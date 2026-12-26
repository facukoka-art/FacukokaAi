package com.ejemplo.miapp

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(TextView(this).apply {
      text = "Hola, esta es mi app 🌵"
      textSize = 24f
      gravity = Gravity.CENTER
    })
  }
}
