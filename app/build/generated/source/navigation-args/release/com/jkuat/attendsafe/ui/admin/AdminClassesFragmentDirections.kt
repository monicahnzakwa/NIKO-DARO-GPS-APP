package com.jkuat.attendsafe.ui.admin

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class AdminClassesFragmentDirections private constructor() {
  public companion object {
    public fun actionAdminClassesToAddClass(): NavDirections =
        ActionOnlyNavDirections(R.id.action_adminClasses_to_addClass)
  }
}
