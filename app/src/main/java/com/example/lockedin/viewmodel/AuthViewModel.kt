package com.example.lockedin.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.lockedin.data.repo.AuthRepository
import com.example.lockedin.data.repo.UserRepository

class AuthViewModel : ViewModel() {

    private val authRepo = AuthRepository()
    private val userRepo = UserRepository()

    var isLoggedIn by mutableStateOf(authRepo.isLoggedIn())
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        errorMessage = null
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        errorMessage = null

        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Email and password are required"
            return
        }

        authRepo.login(
            email = email.trim(),
            password = password,
            onSuccess = {
                isLoggedIn = true
                onSuccess()
            },
            onError = { errorMessage = it }
        )
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        errorMessage = null

        if (name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
            errorMessage = "All fields are required"
            return
        }

        if (password.length < 6) {
            errorMessage = "Password must be at least 6 characters"
            return
        }

        if (password != confirmPassword) {
            errorMessage = "Passwords do not match"
            return
        }

        authRepo.register(
            email = email.trim(),
            password = password,
            onSuccess = { uid ->
                // create user profile doc in Firestore
                userRepo.createUserDoc(
                    uid = uid,
                    name = name.trim(),
                    email = email.trim(),
                    onSuccess = {
                        isLoggedIn = true
                        onSuccess()
                    },
                    onError = { msg ->
                        errorMessage = msg
                    }
                )
            },
            onError = { errorMessage = it }
        )
    }

    fun logout() {
        authRepo.logout()
        isLoggedIn = false
    }
}
