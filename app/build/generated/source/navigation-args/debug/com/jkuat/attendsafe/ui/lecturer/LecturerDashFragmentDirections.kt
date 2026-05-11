package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R
import kotlin.Int
import kotlin.String

public class LecturerDashFragmentDirections private constructor() {
  private data class ActionLecturerDashToSetGeofence(
    public val classId: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_lecturerDash_to_setGeofence

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("classId", this.classId)
        return result
      }
  }

  private data class ActionLecturerDashToAttendanceView(
    public val classId: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_lecturerDash_to_attendanceView

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("classId", this.classId)
        return result
      }
  }

  public companion object {
    public fun actionLecturerDashToSetGeofence(classId: String): NavDirections =
        ActionLecturerDashToSetGeofence(classId)

    public fun actionLecturerDashToAttendanceView(classId: String): NavDirections =
        ActionLecturerDashToAttendanceView(classId)

    public fun actionLecturerDashToAddClass(): NavDirections =
        ActionOnlyNavDirections(R.id.action_lecturerDash_to_addClass)

    public fun actionLecturerDashToProfile(): NavDirections =
        ActionOnlyNavDirections(R.id.action_lecturerDash_to_profile)

    public fun actionLecturerDashToLogin(): NavDirections =
        ActionOnlyNavDirections(R.id.action_lecturerDash_to_login)
  }
}
