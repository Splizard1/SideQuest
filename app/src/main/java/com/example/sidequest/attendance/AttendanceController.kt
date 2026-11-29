package com.example.sidequest.attendance

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.sidequest.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import androidx.core.net.toUri

/** Permission UI stays with the Activity whilst the one-shot operation lives in its ViewModel. */
class AttendanceController(private val activity: AppCompatActivity, private val model: AttendanceViewModel) {
    private val permission = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasPreciseLocation()) model.checkIn() else {
            model.permissionDenied()
            Snackbar.make(activity.findViewById(R.id.attendanceButton), R.string.attendance_permission,
                Snackbar.LENGTH_LONG).setAction(R.string.attendance_settings) {
                activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${activity.packageName}".toUri()))
            }.show()
        }
    }
    init {
        activity.findViewById<MaterialButton>(R.id.attendanceButton).setOnClickListener {
            if (model.validateAttempt()) {
                if (hasPreciseLocation()) model.checkIn()
                else MaterialAlertDialogBuilder(activity).setTitle(R.string.attendance_heading)
                    .setMessage(R.string.attendance_permission_explanation)
                    .setPositiveButton(R.string.attendance_continue) { _, _ ->
                        permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION))
                    }.setNegativeButton(android.R.string.cancel, null).show()
            }
        }
    }
    private fun hasPreciseLocation() = ContextCompat.checkSelfPermission(activity,
        Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
}
