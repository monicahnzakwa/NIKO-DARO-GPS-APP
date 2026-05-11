package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R
import kotlin.Int
import kotlin.String

public class LecturerAttendanceFragmentDirections private constructor() {
  private data class ActionAttendanceToReportPreview(
    public val classId: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_attendance_to_reportPreview

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("classId", this.classId)
        return result
      }
  }

  public companion object {
    public fun actionAttendanceToReportPreview(classId: String): NavDirections =
        ActionAttendanceToReportPreview(classId)
  }
}
