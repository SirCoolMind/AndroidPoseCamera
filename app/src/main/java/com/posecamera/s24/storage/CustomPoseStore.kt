package com.posecamera.s24.storage

import android.content.Context
import com.posecamera.s24.model.NormalizedPoint
import org.json.JSONArray
import java.io.File

object CustomPoseStore {
    private const val FILE_NAME = "custom_pose_strokes.json"

    fun saveStrokes(context: Context, strokes: List<List<NormalizedPoint>>) {
        val root = JSONArray()
        strokes.forEach { stroke ->
            if (stroke.size >= 2) {
                val strokeArray = JSONArray()
                stroke.forEach { pt ->
                    val pair = JSONArray()
                    pair.put(pt.x.toDouble())
                    pair.put(pt.y.toDouble())
                    strokeArray.put(pair)
                }
                root.put(strokeArray)
            }
        }
        runCatching {
            File(context.filesDir, FILE_NAME).writeText(root.toString())
        }
    }

    fun loadStrokes(context: Context): List<List<NormalizedPoint>> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()

        return runCatching {
            val root = JSONArray(file.readText())
            buildList {
                for (i in 0 until root.length()) {
                    val strokeArr = root.getJSONArray(i)
                    val pts = buildList {
                        for (j in 0 until strokeArr.length()) {
                            val pair = strokeArr.getJSONArray(j)
                            add(
                                NormalizedPoint(
                                    x = pair.getDouble(0).toFloat(),
                                    y = pair.getDouble(1).toFloat()
                                )
                            )
                        }
                    }
                    if (pts.size >= 2) add(pts)
                }
            }
        }.getOrDefault(emptyList())
    }
}
