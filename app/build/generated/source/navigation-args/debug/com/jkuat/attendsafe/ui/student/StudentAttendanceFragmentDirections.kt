package com.jkuat.attendsafe.ui.student

import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R

public class StudentAttendanceFragmentDirections private constructor() {
  public companion object {
    public fun actionStudentAttendanceToReports(): NavDirections =
        ActionOnlyNavDirections(R.id.action_studentAttendance_to_reports)
  }
}
