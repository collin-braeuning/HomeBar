package com.homebar.reporting

import android.content.Context
import com.google.firebase.FirebaseApp

/** Starts Firebase, and says whether it started: without its options there is nothing to start (SHL-064). */
fun startFirebase(context: Context): Boolean = FirebaseApp.initializeApp(context) != null
