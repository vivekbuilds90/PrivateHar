package com.example.privateharapp.data

enum class ActivityType(
    val id: Int,
    val label: String,
    val description: String
) {
    WALKING(0, "Walking", "Continuous forward walking cadence"),
    WALKING_UPSTAIRS(1, "Walking Upstairs", "Vertical incline and climbing cadence"),
    WALKING_DOWNSTAIRS(2, "Walking Downstairs", "Vertical descent and stepping cadence"),
    SITTING(3, "Sitting", "Stationary seated resting posture"),
    STANDING(4, "Standing", "Upright stationary posture"),
    LYING_DOWN(5, "Lying Down", "Horizontal resting posture"),
    RUNNING(6, "Running", "High-cadence rhythmic running motion");

    companion object {
        fun fromId(id: Int): ActivityType {
            return entries.firstOrNull { it.id == id } ?: STANDING
        }
    }
}
