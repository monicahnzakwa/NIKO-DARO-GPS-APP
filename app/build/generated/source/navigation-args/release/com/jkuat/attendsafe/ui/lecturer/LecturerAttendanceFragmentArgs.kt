package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavArgs
import java.lang.IllegalArgumentException
import kotlin.String
import kotlin.jvm.JvmStatic

public data class LecturerAttendanceFragmentArgs(
  public val classId: String,
) : NavArgs {
  public fun toBundle(): Bundle {
    val result = Bundle()
    result.putString("classId", this.classId)
    return result
  }

  public fun toSavedStateHandle(): SavedStateHandle {
    val result = SavedStateHandle()
    result.set("classId", this.classId)
    return result
  }

  public companion object {
    @JvmStatic
    public fun fromBundle(bundle: Bundle): LecturerAttendanceFragmentArgs {
      bundle.setClassLoader(LecturerAttendanceFragmentArgs::class.java.classLoader)
      val __classId : String?
      if (bundle.containsKey("classId")) {
        __classId = bundle.getString("classId")
        if (__classId == null) {
          throw IllegalArgumentException("Argument \"classId\" is marked as non-null but was passed a null value.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"classId\" is missing and does not have an android:defaultValue")
      }
      return LecturerAttendanceFragmentArgs(__classId)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle):
        LecturerAttendanceFragmentArgs {
      val __classId : String?
      if (savedStateHandle.contains("classId")) {
        __classId = savedStateHandle["classId"]
        if (__classId == null) {
          throw IllegalArgumentException("Argument \"classId\" is marked as non-null but was passed a null value")
        }
      } else {
        throw IllegalArgumentException("Required argument \"classId\" is missing and does not have an android:defaultValue")
      }
      return LecturerAttendanceFragmentArgs(__classId)
    }
  }
}
