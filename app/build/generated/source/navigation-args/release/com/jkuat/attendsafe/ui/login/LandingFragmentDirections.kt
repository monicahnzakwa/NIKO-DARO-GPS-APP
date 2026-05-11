package com.jkuat.attendsafe.ui.login

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class LandingFragmentDirections private constructor() {
  public companion object {
    public fun actionLandingToLogin(): NavDirections =
        ActionOnlyNavDirections(R.id.action_landing_to_login)

    public fun actionLandingToRegister(): NavDirections =
        ActionOnlyNavDirections(R.id.action_landing_to_register)
  }
}
