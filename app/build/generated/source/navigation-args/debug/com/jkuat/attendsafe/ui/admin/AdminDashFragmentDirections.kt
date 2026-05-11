package com.jkuat.attendsafe.ui.admin

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class AdminDashFragmentDirections private constructor() {
  public companion object {
    public fun actionAdminDashToUsers(): NavDirections =
        ActionOnlyNavDirections(R.id.action_adminDash_to_users)

    public fun actionAdminDashToClasses(): NavDirections =
        ActionOnlyNavDirections(R.id.action_adminDash_to_classes)

    public fun actionAdminDashToAttendance(): NavDirections =
        ActionOnlyNavDirections(R.id.action_adminDash_to_attendance)

    public fun actionAdminDashToLogin(): NavDirections =
        ActionOnlyNavDirections(R.id.action_adminDash_to_login)
  }
}
