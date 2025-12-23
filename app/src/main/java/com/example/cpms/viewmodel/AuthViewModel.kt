// viewmodel/AuthViewModel.kt
package com.example.cpms.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cpms.data.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {
    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState = _loginState.asStateFlow()

    fun login(email: String, password: String) {
        _loginState.value = LoginState.Loading

        AuthRepository.login(email, password) { success, message ->
            if (success) {
                viewModelScope.launch {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid != null) {
                        try {
                            val doc = FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(uid)
                                .get()
                                .await()

                            val role = doc.getString("role") ?: "staff"
                            _loginState.value = LoginState.Success(role)
                        } catch (e: Exception) {
                            _loginState.value = LoginState.Error("Failed to load user role")
                        }
                    } else {
                        _loginState.value = LoginState.Error("Login failed")
                    }
                }
            } else {
                _loginState.value = LoginState.Error(message ?: "Login failed")
            }
        }
    }

    fun logout() = AuthRepository.logout()

    sealed class LoginState {
        data object Idle : LoginState()
        data object Loading : LoginState()
        data class Success(val role: String) : LoginState()  // ← Now includes role
        data class Error(val message: String) : LoginState()
    }
}