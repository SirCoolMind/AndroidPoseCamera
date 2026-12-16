package com.posecamera.s24.storage

import android.content.Context
import android.graphics.Bitmap
import com.posecamera.s24.model.PosePack
import com.posecamera.s24.model.PoseTemplate
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object MyPosesStore {
    private const val DIR_NAME = "my_poses"
    private const val INDEX_FILE = "my_poses_index.json"

    fun loadMyPoses(context: Context): List<PoseTemplate> {
        val indexFile = File(context.filesDir, INDEX_FILE)
        if (!indexFile.exists()) return emptyList()

        return runCatching {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val path = obj.optString("filePath")
                    if (id.isNotBlank() && path.isNotBlank() && File(path).exists()) {
                        add(
                            PoseTemplate(
                                id = id,
                                name = name.ifBlank { "My Pose" },
                                tip = "Custom extracted pose",
                                pack = PosePack.MY_POSES,
                                drawableRes = null,
                                filePath = path
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveExtractedPose(context: Context, name: String, lineArt: Bitmap): PoseTemplate {
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val id = "custom_${System.currentTimeMillis()}"
        val pngFile = File(dir, "$id.png")
        FileOutputStream(pngFile).use { fos ->
            lineArt.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val template = PoseTemplate(
            id = id,
            name = name.trim().ifBlank { "My Pose" },
            tip = "Custom extracted pose",
            pack = PosePack.MY_POSES,
            drawableRes = null,
            filePath = pngFile.absolutePath
        )

        val current = loadMyPoses(context)
        writeIndex(context, listOf(template) + current)
        return template
    }

    fun deletePose(context: Context, id: String): List<PoseTemplate> {
        val current = loadMyPoses(context)
        val target = current.find { it.id == id }
        target?.filePath?.let { path ->
            runCatching { File(path).delete() }
        }
        val remaining = current.filterNot { it.id == id }
        writeIndex(context, remaining)
        return remaining
    }

    private fun writeIndex(context: Context, poses: List<PoseTemplate>) {
        val arr = JSONArray()
        poses.forEach { pose ->
            val obj = JSONObject()
                .put("id", pose.id)
                .put("name", pose.name)
                .put("filePath", pose.filePath ?: "")
            arr.put(obj)
        }
        runCatching {
            File(context.filesDir, INDEX_FILE).writeText(arr.toString())
        }
    }
}
