package com.jkuat.attendsafe.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.data.model.UserRole
import com.jkuat.attendsafe.databinding.FragmentLoginBinding
import com.jkuat.attendsafe.util.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        binding.toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
        
        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.tvRegister.setOnClickListener { findNavController().navigate(R.id.action_login_to_register) }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            showError("Please fill all fields")
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                val app = requireActivity().application as AttendSafeApp
                
                // 1. Sign in with Firebase Auth
                val authResult = FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).await()
                val uid = authResult.user?.uid ?: throw Exception("Auth failed")

                // 2. Fetch User Details from Firestore
                var user = app.database.userDao().getUserById(uid)
                if (user == null) {
                    user = app.syncManager.fetchUserById(uid)
                }

                if (user != null) {
                    // All users (Student, Lecturer) must be approved by Admin. 
                    // Admin roles might be pre-approved or managed via console.
                    if (user.approved || user.role == UserRole.ADMIN) {
                        sessionManager.saveUser(user)
                        navigateByRole(user.role)
                    } else {
                        setLoading(false)
                        showError("Account awaiting authorization by Admin")
                    }
                } else {
                    setLoading(false)
                    showError("User profile not found in database")
                }
            } catch (e: Exception) {
                setLoading(false)
                android.util.Log.e("Login", "Login error", e)
                showError("Login error: ${e.message}")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "" else "Sign In"
        binding.loginProgress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.tvError.visibility = if (loading) View.GONE else binding.tvError.visibility
    }

    private fun navigateByRole(role: UserRole) {
        val actionId = when (role) {
            UserRole.ADMIN -> R.id.action_login_to_adminDash
            UserRole.LECTURER -> R.id.action_login_to_lecturerDash
            UserRole.STUDENT -> R.id.action_login_to_studentHome
        }
        findNavController().navigate(actionId)
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
