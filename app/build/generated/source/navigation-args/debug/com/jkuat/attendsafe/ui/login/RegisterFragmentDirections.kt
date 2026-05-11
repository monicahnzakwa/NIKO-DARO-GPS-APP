package com.jkuat.attendsafe.ui.login

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class RegisterFragmentDirections private constructor() {
  public companion object {
    public fun actionRegisterToLogin(): NavDirections =
        ActionOnlyNavDirections(R.id.action_register_to_login)
  }
}
