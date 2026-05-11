package com.jkuat.attendsafe.ui.login

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class LoginFragmentDirections private constructor() {
  public companion object {
    public fun actionLoginToStudentHome(): NavDirections =
        ActionOnlyNavDirections(R.id.action_login_to_studentHome)

    public fun actionLoginToLecturerDash(): NavDirections =
        ActionOnlyNavDirections(R.id.action_login_to_lecturerDash)

    public fun actionLoginToAdminDash(): NavDirections =
        ActionOnlyNavDirections(R.id.action_login_to_adminDash)

    public fun actionLoginToRegister(): NavDirections =
        ActionOnlyNavDirections(R.id.action_login_to_register)
  }
}
