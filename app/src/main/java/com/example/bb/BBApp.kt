package com.example.bb

import android.app.Application
import com.example.bb.data.BBRepository
import com.example.bb.data.SessionManager

class BBApp : Application() {
    val repository: BBRepository by lazy { BBRepository(applicationContext) }
    val session: SessionManager by lazy { SessionManager(applicationContext) }
}
