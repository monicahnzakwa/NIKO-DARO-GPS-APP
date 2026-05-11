package com.jkuat.attendsafe.ui.student

import android.os.Bundle
import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R
import kotlin.Int
import kotlin.String

public class StudentHomeFragmentDirections private constructor() {
  private data class ActionStudentHomeToAttendance(
    public val classId: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_studentHome_to_attendance

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("classId", this.classId)
        return result
      }
  }

  public companion object {
    public fun actionStudentHomeToAttendance(classId: String): NavDirections =
        ActionStudentHomeToAttendance(classId)

    public fun actionStudentHomeToReports(): NavDirections =
        ActionOnlyNavDirections(R.id.action_studentHome_to_reports)

    public fun actionStudentHomeToLogin(): NavDirections =
        ActionOnlyNavDirections(R.id.action_studentHome_to_login)
  }
}
