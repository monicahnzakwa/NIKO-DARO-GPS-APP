package com.jkuat.attendsafe.util

import android.content.Context
import com.google.gson.Gson
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.data.model.UserRole

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("attendsafe_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveUser(user: User) {
        prefs.edit().putString("current_user", gson.toJson(user)).apply()
    }

    fun getUser(): User? {
        val json = prefs.getString("current_user", null) ?: return null
        return gson.fromJson(json, User::class.java)
    }

    fun logout() {
        prefs.edit().remove("current_user").apply()
    }

    fun isLoggedIn(): Boolean = getUser() != null

    fun getUserRole(): UserRole? = getUser()?.role
}
