package com.sylvie.app.data.models

data class LoginResponse(
    val id: Long,
    val token: String,
    val email: String,
    val nombre: String
)