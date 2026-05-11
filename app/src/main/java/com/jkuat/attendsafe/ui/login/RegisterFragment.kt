package com.jkuat.attendsafe.ui.login

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.data.model.UserRole
import com.jkuat.attendsafe.databinding.FragmentRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import java.util.UUID

class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        binding.toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
        
        // Setup Role Dropdown
        val roles = UserRole.values().map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, roles)
        binding.spinnerRole.setAdapter(adapter)

        binding.btnRegister.setOnClickListener { attemptRegister() }
    }

    private fun attemptRegister() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val roleStr = binding.spinnerRole.text.toString()
        val regNo = binding.etRegNo.text.toString().trim()
        val course = binding.etCourse.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || roleStr.isEmpty() || password.length < 6) {
            Toast.makeText(requireContext(), "Fill all fields (Pass min 6 chars)", Toast.LENGTH_SHORT).show()
            return
        }

        val role = UserRole.valueOf(roleStr)
        binding.btnRegister.isEnabled = false
        binding.btnRegister.text = "Creating Account..."

        lifecycleScope.launch {
            try {
                val app = requireActivity().application as AttendSafeApp
                val authResult = FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password).await()
                val uid = authResult.user?.uid ?: throw Exception("Failed to get User ID")

                val user = User(
                    id = uid,
                    name = name,
                    email = email,
                    role = role,
                    regNo = regNo,
                    course = course,
                    approved = false // Strictly false; Admin must authorize via Dashboard
                )
                
                app.syncManager.pushUser(user)
                
                Toast.makeText(requireContext(), "Registration submitted! ✅ Awaiting Admin approval.", Toast.LENGTH_LONG).show()
                
                Handler(Looper.getMainLooper()).postDelayed({
                    findNavController().popBackStack()
                }, 1500)
            } catch (e: Exception) {
                binding.btnRegister.isEnabled = true
                binding.btnRegister.text = "Register"
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
