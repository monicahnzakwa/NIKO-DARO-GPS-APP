package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import androidx.navigation.NavDirections
import com.jkuat.attendsafe.R
import kotlin.Int
import kotlin.String

public class AddClassFragmentDirections private constructor() {
  private data class ActionAddClassToSetGeofence(
    public val classId: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_addClass_to_setGeofence

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("classId", this.classId)
        return result
      }
  }

  public companion object {
    public fun actionAddClassToSetGeofence(classId: String): NavDirections =
        ActionAddClassToSetGeofence(classId)
  }
}
